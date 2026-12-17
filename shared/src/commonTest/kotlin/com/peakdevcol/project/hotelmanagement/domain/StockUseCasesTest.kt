package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.Inventory
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovementType
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.AdjustStockByCountUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadOlderStockMovementsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveLowStockUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveStockMovementsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterStockEntryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.STOCK_MOVEMENTS_PAGE
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeProductRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeStockMovementRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.employee
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StockUseCasesTest {
    private val beer = InventoryProduct(id = "beer", name = "Cerveza", unitPrice = 6_000, categoryId = "drinks", tracksStock = true, stockQuantity = 47, lowStockThreshold = 10)
    private val paisa = InventoryProduct(id = "paisa", name = "Bandeja paisa", unitPrice = 32_000, categoryId = "kitchen")
    private val products = FakeProductRepository(beer, paisa)
    private val movements = FakeStockMovementRepository(products)
    private val admin = FakeAuthRepository(userId = "admin")
    private val users = FakeUserRepository(employee("admin", "Laura Méndez", UserType.ADMIN), employee("ana", "Ana Rojas"))

    private fun stockOf(productId: String) = products.products.value.single { it.id == productId }.stockQuantity

    // ---- RF-INV-09: entries

    @Test
    fun anEntryRaisesTheStockAndRecordsWhoAndTheNote() = runTest {
        val result = RegisterStockEntryUseCase(admin, movements)("beer", 24, note = "  Factura 1234 ")

        assertTrue(result.isSuccess)
        assertEquals(71, stockOf("beer"))
        val movement = movements.movements.value.single()
        assertEquals(listOf(StockMovementType.ENTRY, 24, "Factura 1234", "admin"), listOf(movement.type, movement.quantity, movement.note, movement.createdBy))
    }

    @Test
    fun aBlankNoteIsLeftEmpty() = runTest {
        RegisterStockEntryUseCase(admin, movements)("beer", 1, note = "   ")

        assertEquals(null, movements.movements.value.single().note)
    }

    @Test
    fun anEntryIsOneUnitOrMore() = runTest {
        val register = RegisterStockEntryUseCase(admin, movements)

        assertEquals(InventoryError.InvalidStockQuantity, register("beer", 0).exceptionOrNull())
        assertEquals(InventoryError.InvalidStockQuantity, register("beer", null).exceptionOrNull())
        assertEquals(47, stockOf("beer"))
    }

    @Test
    fun anEntryNeedsSomeoneLoggedIn() = runTest {
        assertEquals(InventoryError.NotAllowed, RegisterStockEntryUseCase(FakeAuthRepository(userId = null), movements)("beer", 5).exceptionOrNull())
    }

    @Test
    fun anEntryNeedsConnection() = runTest {
        products.isUpToDate.value = false

        assertEquals(InventoryError.NoConnection, RegisterStockEntryUseCase(admin, movements)("beer", 5).exceptionOrNull())
    }

    @Test
    fun aProductThatStoppedKeepingStockTakesNoEntry() = runTest {
        assertEquals(InventoryError.NotTrackingStock, RegisterStockEntryUseCase(admin, movements)("paisa", 5).exceptionOrNull())
    }

    // ---- RF-INV-09: adjustments by count

    @Test
    fun anAdjustmentLeavesWhatWasCountedAndRecordsTheDifference() = runTest {
        val result = AdjustStockByCountUseCase(admin, movements)("beer", 40, reason = " Botellas rotas ")

        assertTrue(result.isSuccess)
        assertEquals(40, stockOf("beer"))
        val movement = movements.movements.value.single()
        assertEquals(listOf(StockMovementType.ADJUSTMENT, -7, "Botellas rotas"), listOf(movement.type, movement.quantity, movement.note))
    }

    // Decision 4A of 2026-12-11: the history shows that the product was counted.
    @Test
    fun aCountWithoutDifferenceIsRecordedToo() = runTest {
        AdjustStockByCountUseCase(admin, movements)("beer", 47, reason = "Conteo del mes")

        assertEquals(0, movements.movements.value.single().quantity)
    }

    @Test
    fun anAdjustmentNeedsACountOfZeroOrMoreAndAReason() = runTest {
        val adjust = AdjustStockByCountUseCase(admin, movements)

        assertEquals(InventoryError.InvalidStockQuantity, adjust("beer", null, "Rotas").exceptionOrNull())
        assertEquals(InventoryError.InvalidStockQuantity, adjust("beer", -1, "Rotas").exceptionOrNull())
        assertEquals(InventoryError.MissingStockReason, adjust("beer", 40, "  ").exceptionOrNull())
        assertTrue(movements.movements.value.isEmpty())
    }

    @Test
    fun countingZeroLeavesTheStockAtZero() = runTest {
        AdjustStockByCountUseCase(admin, movements)("beer", 0, reason = "Se acabó")

        assertEquals(0, stockOf("beer"))
    }

    // ---- RF-INV-09: the history

    @Test
    fun theHistoryIsTheMostRecentFirstWithWhoMadeEachMovement() = runTest {
        movements.record("beer", StockMovementType.INITIAL_COUNT, 50, employeeId = "admin")
        repeat(STOCK_MOVEMENTS_PAGE - 2) { movements.record("beer", StockMovementType.ENTRY, 1) }
        movements.record("beer", StockMovementType.SALE, -3, employeeId = "ana", orderId = "o1")
        movements.record("beer", StockMovementType.ENTRY, 24, employeeId = "gone")
        movements.record("water", StockMovementType.ENTRY, 6)

        val history = ObserveStockMovementsUseCase(movements, users)("beer").first()

        assertEquals(STOCK_MOVEMENTS_PAGE, history.entries.size)
        assertEquals(listOf(24, -3), history.entries.take(2).map { it.movement.quantity })
        assertEquals(listOf(null, "Ana Rojas"), history.entries.take(2).map { it.employeeName })
        assertTrue(history.hasMore)
    }

    @Test
    fun theHistoryTellsWhenThereIsNothingOlder() = runTest {
        movements.record("beer", StockMovementType.INITIAL_COUNT, 50)

        val history = ObserveStockMovementsUseCase(movements, users)("beer").first()

        assertEquals(1, history.entries.size)
        assertEquals(false, history.hasMore)
    }

    @Test
    fun anOlderPageStartsAfterTheMovementGivenWithWhoMadeEachOne() = runTest {
        movements.record("beer", StockMovementType.INITIAL_COUNT, 50, employeeId = "ana")
        repeat(STOCK_MOVEMENTS_PAGE + 1) { movements.record("beer", StockMovementType.ENTRY, 1) }
        val newest = ObserveStockMovementsUseCase(movements, users)("beer").first()

        val older = LoadOlderStockMovementsUseCase(movements, users)("beer", before = newest.entries.last().movement).getOrThrow()

        assertEquals(listOf(1, 50), older.entries.map { it.movement.quantity })
        assertEquals("Ana Rojas", older.entries.last().employeeName)
        assertEquals(false, older.hasMore)
    }

    @Test
    fun anOlderPageThatCouldNotBeReadFails() = runTest {
        movements.record("beer", StockMovementType.INITIAL_COUNT, 50)
        movements.readFailure = InventoryError.NoConnection

        val result = LoadOlderStockMovementsUseCase(movements, users)("beer", before = movements.movements.value.last())

        assertEquals(InventoryError.NoConnection, result.exceptionOrNull())
    }

    // ---- RF-INV-10: low stock

    @Test
    fun anAdministratorSeesTheActiveProductsAtTheirMinimumTheEmptiestFirst() = runTest {
        products.products.value = listOf(
            beer.copy(stockQuantity = 10),
            beer.copy(id = "soda", name = "Gaseosa", stockQuantity = -2, lowStockThreshold = 5),
            beer.copy(id = "water", name = "Agua", stockQuantity = 11),
            beer.copy(id = "wine", name = "Vino", stockQuantity = 0, active = false),
            beer.copy(id = "chips", name = "Papas", stockQuantity = 0, lowStockThreshold = null),
            paisa,
        )

        val low = ObserveLowStockUseCase(admin, users, products)().first()

        assertEquals(listOf("soda", "beer"), low.map { it.id })
    }

    // Decisions 4 and 8A of 2026-12-11: an employee who is not an administrator sees nothing and listens to nothing.
    @Test
    fun anEmployeeWhoIsNotAnAdministratorSeesNoLowStock() = runTest {
        products.products.value = listOf(beer.copy(stockQuantity = 1))

        val low = ObserveLowStockUseCase(FakeAuthRepository(userId = "ana"), users, products)().first()

        assertTrue(low.isEmpty())
        assertEquals(0, products.trackedProductListens)
    }

    @Test
    fun theLowStockGoesAwayWhenAnEntryLeavesTheProductAboveItsMinimum() = runTest(UnconfinedTestDispatcher()) {
        products.products.value = listOf(beer.copy(stockQuantity = 8))
        val seen = mutableListOf<List<String>>()
        val listening = ObserveLowStockUseCase(admin, users, products)().onEach { low -> seen += low.map { it.id } }.launchIn(this)

        RegisterStockEntryUseCase(admin, movements)("beer", 24)

        assertEquals(listOf(listOf("beer"), emptyList()), seen)
        listening.cancel()
    }

    @Test
    fun theInventoryListsItsLowStock() {
        val inventory = Inventory(categories = emptyList(), products = listOf(beer.copy(stockQuantity = 3), paisa, beer.copy(id = "soda", stockQuantity = 30)))

        assertEquals(listOf("beer"), inventory.lowStockProducts.map { it.id })
    }
}
