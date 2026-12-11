package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.domain.model.Category
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovementType
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.AdjustStockByCountUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveInventoryIsUpToDateUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveInventoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveStockMovementsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterStockEntryUseCase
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
        observeIsUpToDate = ObserveInventoryIsUpToDateUseCase(products),
        registerEntry = RegisterStockEntryUseCase(auth, movements),
        adjustByCount = AdjustStockByCountUseCase(auth, movements),
    )

    @Test
    fun showsTheStockAndTheLastMovements() {
        movements.record("beer", StockMovementType.INITIAL_COUNT, 50)
        movements.record("beer", StockMovementType.SALE, -3, orderId = "o1")

        val state = viewModel().state.value

        assertEquals(47, state.product?.stockQuantity)
        assertEquals(listOf(-3, 50), state.history?.entries?.map { it.movement.quantity })
        assertEquals("Laura Méndez", state.history?.entries?.first()?.employeeName)
        assertEquals(ProductStockState.MOVEMENTS_PAGE + 1, movements.lastLimit)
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

    @Test
    fun seeMoreListensToTwentyMoreMovements() {
        val viewModel = viewModel()

        viewModel.onIntent(ProductStockIntent.ShowMoreMovements)

        assertEquals(2 * ProductStockState.MOVEMENTS_PAGE, viewModel.state.value.movementLimit)
        assertEquals(2 * ProductStockState.MOVEMENTS_PAGE + 1, movements.lastLimit)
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
