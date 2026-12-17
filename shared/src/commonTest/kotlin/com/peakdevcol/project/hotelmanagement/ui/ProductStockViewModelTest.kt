package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.domain.model.Category
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovementType
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.AdjustStockByCountUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadOlderStockMovementsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveInventoryIsUpToDateUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveInventoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveStockMovementsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterStockEntryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.STOCK_MOVEMENTS_PAGE
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCategoryRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeProductRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeStockMovementRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTaxRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.ui.inventory.ProductStockEffect
import com.peakdevcol.project.hotelmanagement.ui.inventory.ProductStockIntent
import com.peakdevcol.project.hotelmanagement.ui.inventory.ProductStockState
import com.peakdevcol.project.hotelmanagement.ui.inventory.ProductStockViewModel
import com.peakdevcol.project.hotelmanagement.ui.inventory.StockSheetKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** RF-INV-09 with decisions 3A and 4A of 2026-12-11. */
class ProductStockViewModelTest : MainDispatcherTest() {
    private val beer = InventoryProduct(id = "beer", name = "Cerveza", unitPrice = 6_000, categoryId = "drinks", tracksStock = true, stockQuantity = 47, lowStockThreshold = 10)
    private val products = FakeProductRepository(beer)
    private val movements = FakeStockMovementRepository(products)
    private val auth = FakeAuthRepository(userId = "admin")
    private val users = FakeUserRepository(employee("admin", "Laura Méndez", UserType.ADMIN))

    private fun viewModel() = ProductStockViewModel(
        productId = "beer",
        observeInventory = ObserveInventoryUseCase(products, FakeCategoryRepository(Category("drinks", "Bebidas", 0)), FakeTaxRepository()),
        observeMovements = ObserveStockMovementsUseCase(movements, users),
        loadOlderMovements = LoadOlderStockMovementsUseCase(movements, users),
        observeIsUpToDate = ObserveInventoryIsUpToDateUseCase(products),
        registerEntry = RegisterStockEntryUseCase(auth, movements),
        adjustByCount = AdjustStockByCountUseCase(auth, movements),
    ).also { it.state.shown() }

    @Test
    fun showsTheStockAndTheLastMovements() {
        movements.record("beer", StockMovementType.INITIAL_COUNT, 50)
        movements.record("beer", StockMovementType.SALE, -3, orderId = "o1")

        val state = viewModel().state.value

        assertEquals(47, state.product?.stockQuantity)
        assertEquals(listOf(-3, 50), state.history?.entries?.map { it.movement.quantity })
        assertEquals("Laura Méndez", state.history?.entries?.first()?.employeeName)
        assertEquals(STOCK_MOVEMENTS_PAGE + 1, movements.lastLimit)
    }

    @Test
    fun anEntryIsSavedAtOnceAndTheSheetCloses() = runTest {
        val viewModel = viewModel()

        viewModel.onIntent(ProductStockIntent.OpenEntry)
        viewModel.onIntent(ProductStockIntent.QuantityChange("24"))
        assertEquals(71, viewModel.state.value.stockAfterSheet)
        viewModel.onIntent(ProductStockIntent.NoteChange("Factura 1234"))
        viewModel.onIntent(ProductStockIntent.SaveSheet)

        assertEquals(ProductStockEffect.Saved(StockSheetKind.Entry), viewModel.effects.first())
        assertNull(viewModel.state.value.sheet)
        assertEquals(71, viewModel.state.value.product?.stockQuantity)
        assertEquals(24, viewModel.state.value.history?.entries?.first()?.movement?.quantity)
    }

    @Test
    fun anAdjustmentShowsTheDifferenceAndAsksForTheReason() {
        val viewModel = viewModel()
        viewModel.onIntent(ProductStockIntent.OpenAdjustment)
        viewModel.onIntent(ProductStockIntent.QuantityChange("40"))

        viewModel.onIntent(ProductStockIntent.SaveSheet)

        assertEquals(40, viewModel.state.value.stockAfterSheet)
        assertEquals(InventoryError.MissingStockReason, viewModel.state.value.sheet?.fieldError)
        assertEquals(47, products.products.value.single().stockQuantity)

        viewModel.onIntent(ProductStockIntent.NoteChange("Botellas rotas"))
        assertNull(viewModel.state.value.sheet?.fieldError)
        viewModel.onIntent(ProductStockIntent.SaveSheet)

        assertEquals(40, products.products.value.single().stockQuantity)
        assertEquals(-7, movements.movements.value.single().quantity)
    }

    // RF-INV-09: without connection the buttons are disabled, as the changes of state of the orders.
    @Test
    fun withoutConnectionNoEntryNorAdjustmentCanBeMade() {
        val viewModel = viewModel()
        products.isUpToDate.value = false

        assertFalse(viewModel.state.value.canChangeStock)
        viewModel.onIntent(ProductStockIntent.OpenEntry)
        assertNull(viewModel.state.value.sheet)
    }

    @Test
    fun losingTheConnectionWithTheSheetOpenKeepsWhatWasTypedButDoesNotSave() {
        val viewModel = viewModel()
        viewModel.onIntent(ProductStockIntent.OpenEntry)
        viewModel.onIntent(ProductStockIntent.QuantityChange("6"))
        products.isUpToDate.value = false

        viewModel.onIntent(ProductStockIntent.SaveSheet)

        assertFalse(viewModel.state.value.canSaveSheet)
        assertEquals("6", viewModel.state.value.sheet?.quantityText)
        assertTrue(movements.movements.value.isEmpty())
    }

    @Test
    fun aFailureKeepsTheSheetAndSaysWhy() = runTest {
        movements.writeFailure = InventoryError.NotTrackingStock
        val viewModel = viewModel()
        viewModel.onIntent(ProductStockIntent.OpenEntry)
        viewModel.onIntent(ProductStockIntent.QuantityChange("6"))

        viewModel.onIntent(ProductStockIntent.SaveSheet)

        assertEquals(ProductStockEffect.SaveFailed(InventoryError.NotTrackingStock), viewModel.effects.first())
        assertEquals(false, viewModel.state.value.sheet?.isSaving)
    }

    @Test
    fun unitsAreWholeNumbers() {
        val viewModel = viewModel()
        viewModel.onIntent(ProductStockIntent.OpenEntry)

        viewModel.onIntent(ProductStockIntent.QuantityChange("1,5 und"))

        assertEquals("15", viewModel.state.value.sheet?.quantityText)
    }

    // ---- Decision 6A of the reads plan: only the first page is live

    private fun recordEntries(count: Int) = repeat(count) { movements.record("beer", StockMovementType.ENTRY, it + 1) }

    @Test
    fun seeMoreReadsTwentyOlderMovementsOnceAfterTheOldestShown() {
        recordEntries(2 * STOCK_MOVEMENTS_PAGE + 1)
        val viewModel = viewModel()
        assertEquals(STOCK_MOVEMENTS_PAGE, viewModel.state.value.history?.entries?.size)

        viewModel.onIntent(ProductStockIntent.ShowMoreMovements)

        val history = viewModel.state.value.history
        assertEquals(2 * STOCK_MOVEMENTS_PAGE, history?.entries?.size)
        assertEquals(true, history?.hasMore)
        assertEquals(listOf("m22"), movements.olderPageReads)
        assertEquals(STOCK_MOVEMENTS_PAGE + 1, movements.lastLimit, "the live page does not grow")

        viewModel.onIntent(ProductStockIntent.ShowMoreMovements)
        assertEquals((2 * STOCK_MOVEMENTS_PAGE + 1 downTo 1).toList(), viewModel.state.value.history?.entries?.map { it.movement.quantity })
        assertEquals(false, viewModel.state.value.history?.hasMore)
    }

    @Test
    fun aMovementThatLeavesTheLivePageStaysShown() {
        recordEntries(STOCK_MOVEMENTS_PAGE + 5)
        val viewModel = viewModel()
        viewModel.onIntent(ProductStockIntent.ShowMoreMovements)
        assertEquals(STOCK_MOVEMENTS_PAGE + 5, viewModel.state.value.history?.entries?.size)

        movements.record("beer", StockMovementType.SALE, -2, orderId = "o9")

        val history = viewModel.state.value.history
        assertEquals(STOCK_MOVEMENTS_PAGE + 6, history?.entries?.size)
        assertEquals(-2, history?.entries?.first()?.movement?.quantity)
        assertEquals(history?.entries?.map { it.movement.id }?.distinct(), history?.entries?.map { it.movement.id })
        assertEquals(false, history?.hasMore, "the older pages already reached the first movement")
    }

    @Test
    fun anOlderPageThatCouldNotBeReadIsAskedForAgain() {
        recordEntries(STOCK_MOVEMENTS_PAGE + 1)
        val viewModel = viewModel()
        movements.readFailure = InventoryError.NoConnection

        viewModel.onIntent(ProductStockIntent.ShowMoreMovements)
        assertTrue(viewModel.state.value.olderFailed)
        assertEquals(STOCK_MOVEMENTS_PAGE, viewModel.state.value.history?.entries?.size, "what was shown stays")

        movements.readFailure = null
        viewModel.onIntent(ProductStockIntent.ShowMoreMovements)
        assertFalse(viewModel.state.value.olderFailed)
        assertEquals(STOCK_MOVEMENTS_PAGE + 1, viewModel.state.value.history?.entries?.size)
    }

    @Test
    fun aSaleOpensItsOrder() = runTest {
        val viewModel = viewModel()

        viewModel.onIntent(ProductStockIntent.OpenOrder("o1"))

        assertEquals(ProductStockEffect.OpenOrder("o1"), viewModel.effects.first())
    }

    @Test
    fun dismissingTheSheetDiscardsWhatWasTyped() {
        val viewModel = viewModel()
        viewModel.onIntent(ProductStockIntent.OpenAdjustment)
        viewModel.onIntent(ProductStockIntent.QuantityChange("40"))

        viewModel.onIntent(ProductStockIntent.DismissSheet)

        assertNull(viewModel.state.value.sheet)
        assertEquals(47, products.products.value.single().stockQuantity)
    }
}
