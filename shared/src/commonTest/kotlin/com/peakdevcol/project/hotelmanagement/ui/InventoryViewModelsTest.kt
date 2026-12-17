package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.domain.model.Category
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.Tax
import com.peakdevcol.project.hotelmanagement.domain.usecase.DeleteCategoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.MoveCategoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.MoveDirection
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveInventoryIsUpToDateUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveInventoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveCategoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveProductUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveTaxUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCategoryRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeProductRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTaxRepository
import com.peakdevcol.project.hotelmanagement.ui.inventory.CategoriesEffect
import com.peakdevcol.project.hotelmanagement.ui.inventory.CategoriesIntent
import com.peakdevcol.project.hotelmanagement.ui.inventory.CategoriesViewModel
import com.peakdevcol.project.hotelmanagement.ui.inventory.CategoryDialog
import com.peakdevcol.project.hotelmanagement.ui.inventory.InventoryEffect
import com.peakdevcol.project.hotelmanagement.ui.inventory.InventoryIntent
import com.peakdevcol.project.hotelmanagement.ui.inventory.InventoryViewModel
import com.peakdevcol.project.hotelmanagement.ui.inventory.OpenProduct
import com.peakdevcol.project.hotelmanagement.ui.inventory.ProductFormEffect
import com.peakdevcol.project.hotelmanagement.ui.inventory.ProductFormIntent
import com.peakdevcol.project.hotelmanagement.ui.inventory.ProductFormViewModel
import com.peakdevcol.project.hotelmanagement.ui.inventory.TaxForm
import com.peakdevcol.project.hotelmanagement.ui.inventory.TaxesEffect
import com.peakdevcol.project.hotelmanagement.ui.inventory.TaxesIntent
import com.peakdevcol.project.hotelmanagement.ui.inventory.TaxesViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InventoryViewModelsTest : MainDispatcherTest() {
    private val drinks = Category(id = "drinks", name = "Bebidas", position = 0)
    private val snacks = Category(id = "snacks", name = "Snacks", position = 1)
    private val beer = InventoryProduct(id = "beer", name = "Cerveza Aguila", unitPrice = 3_500, categoryId = "drinks", taxId = "iva")

    private val categories = FakeCategoryRepository(drinks, snacks)
    private val products = FakeProductRepository(beer)
    private val iva = Tax(id = "iva", name = "IVA", rate = 19_00)
    private val oldTax = Tax(id = "old", name = "Impoconsumo", rate = 8_00, active = false)
    private val taxes = FakeTaxRepository(iva, oldTax)
    private val observeInventory = ObserveInventoryUseCase(products, categories, taxes)

    // ---- inventory list

    private fun inventory(lowStockOnly: Boolean = false) = InventoryViewModel(lowStockOnly, observeInventory).also { it.state.shown() }

    // ---- RF-INV-10: the filter "Stock bajo"

    @Test
    fun theStockFilterAppearsOnceAProductKeepsStock() {
        val viewModel = inventory()
        assertFalse(viewModel.state.value.showsStockFilter)

        products.products.value = listOf(beer.copy(tracksStock = true, stockQuantity = 3, lowStockThreshold = 10))

        assertTrue(viewModel.state.value.showsStockFilter)
        assertEquals(1, viewModel.state.value.lowStockCount)
    }

    @Test
    fun theFilterShowsOnlyTheProductsWithLowStock() {
        val low = beer.copy(tracksStock = true, stockQuantity = 3, lowStockThreshold = 10)
        products.products.value = listOf(low, beer.copy(id = "water", name = "Agua", tracksStock = true, stockQuantity = 30, lowStockThreshold = 10))
        val viewModel = inventory()

        viewModel.onIntent(InventoryIntent.LowStockFilter(lowStockOnly = true))

        assertEquals(listOf(low), viewModel.state.value.shownInventory.products)
        viewModel.onIntent(InventoryIntent.LowStockFilter(lowStockOnly = false))
        assertEquals(2, viewModel.state.value.shownInventory.products.size)
    }

    @Test
    fun theWarningOfInicioOpensTheInventoryFiltered() {
        val viewModel = inventory(lowStockOnly = true)

        assertTrue(viewModel.state.value.lowStockOnly)
        assertTrue(viewModel.state.value.showsStockFilter)
        assertTrue(viewModel.state.value.shownInventory.products.isEmpty())
    }

    @Test
    fun showsTheInventoryAndFollowsItsChanges() {
        val viewModel = inventory()
        assertFalse(viewModel.state.value.isLoading)
        assertEquals(listOf(beer), viewModel.state.value.inventory.products)

        products.products.value += beer.copy(id = "water", name = "Agua")

        assertEquals(2, viewModel.state.value.inventory.products.size)
    }

    @Test
    fun anEmptyInventoryAsksForACategoryFirst() = runTest {
        categories.categories.value = emptyList()
        products.products.value = emptyList()
        val viewModel = inventory()

        viewModel.onIntent(InventoryIntent.NewProduct(besideList = false))
        viewModel.onIntent(InventoryIntent.ManageCategories)

        assertTrue(viewModel.state.value.needsCategories)
        assertFalse(viewModel.state.value.canCreateProducts)
        assertEquals(InventoryEffect.NavigateToCategories, viewModel.effects.first())
    }

    @Test
    fun opensTheFormToCreateOrEditAProduct() = runTest {
        val viewModel = inventory()

        viewModel.onIntent(InventoryIntent.NewProduct(besideList = false))
        assertEquals(InventoryEffect.NavigateToProduct(productId = null), viewModel.effects.first())

        viewModel.onIntent(InventoryIntent.SelectProduct("beer", besideList = false))
        assertEquals(InventoryEffect.NavigateToProduct("beer"), viewModel.effects.first())
    }

    @Test
    fun onWideWindowsTheProductOpensBesideTheListAndCloses() {
        val viewModel = inventory()

        viewModel.onIntent(InventoryIntent.SelectProduct("beer", besideList = true))
        assertEquals(OpenProduct("beer"), viewModel.state.value.openProduct)

        viewModel.onIntent(InventoryIntent.NewProduct(besideList = true))
        assertEquals(OpenProduct(productId = null), viewModel.state.value.openProduct)

        viewModel.onIntent(InventoryIntent.CloseProduct)
        assertNull(viewModel.state.value.openProduct)
    }

    @Test
    fun showsAnErrorAndRetries() {
        products.readFailure = IllegalStateException("permission denied")
        val viewModel = inventory()
        assertTrue(viewModel.state.value.loadFailed)

        products.readFailure = null
        viewModel.onIntent(InventoryIntent.Retry)

        assertFalse(viewModel.state.value.loadFailed)
        assertEquals(listOf(beer), viewModel.state.value.inventory.products)
    }

    // ---- product form

    private fun form(productId: String?) = ProductFormViewModel(
        productId = productId,
        observeInventory = observeInventory,
        saveProduct = SaveProductUseCase(products, FakeAuthRepository(userId = "admin")),
        observeIsUpToDate = ObserveInventoryIsUpToDateUseCase(products),
    ).also { it.state.shown() }

    // ---- RF-INV-05: the stock control in the form

    @Test
    fun turningTheStockControlOnAsksForTheCountAndRecordsIt() = runTest {
        val viewModel = form("beer")
        viewModel.onIntent(ProductFormIntent.StockControlChange(true))
        assertTrue(viewModel.state.value.startsTrackingStock)

        viewModel.onIntent(ProductFormIntent.Save)
        assertEquals(InventoryError.MissingStockCount, viewModel.state.value.fieldError)

        viewModel.onIntent(ProductFormIntent.CountChange("50"))
        viewModel.onIntent(ProductFormIntent.ThresholdChange("10"))
        viewModel.onIntent(ProductFormIntent.Save)

        val saved = products.products.value.single()
        assertEquals(Triple(true, 50, 10), Triple(saved.tracksStock, saved.stockQuantity, saved.lowStockThreshold))
        assertEquals(listOf(Triple("beer", 50, "admin")), products.initialCounts)
        assertEquals(ProductFormEffect.Saved, viewModel.effects.first())
    }

    @Test
    fun withoutConnectionTheStockControlCannotBeTurnedOn() {
        products.isUpToDate.value = false
        val viewModel = form("beer")

        viewModel.onIntent(ProductFormIntent.StockControlChange(true))

        assertFalse(viewModel.state.value.tracksStock)
        assertFalse(viewModel.state.value.canChangeStockControl)
        assertTrue(viewModel.state.value.showsNoConnectionForStock)
    }

    @Test
    fun losingTheConnectionAfterTurningItOnStopsTheSave() {
        val viewModel = form("beer")
        viewModel.onIntent(ProductFormIntent.StockControlChange(true))
        viewModel.onIntent(ProductFormIntent.CountChange("50"))

        products.isUpToDate.value = false

        assertFalse(viewModel.state.value.canSave)
        viewModel.onIntent(ProductFormIntent.Save)
        assertEquals(beer, products.products.value.single())
    }

    @Test
    fun aProductThatKeepsStockShowsItAndEditingItLeavesTheStock() = runTest {
        products.products.value = listOf(beer.copy(tracksStock = true, stockQuantity = 47, lowStockThreshold = 10))
        val viewModel = form("beer")
        assertTrue(viewModel.state.value.savedTracksStock)
        assertEquals("10", viewModel.state.value.thresholdText)
        assertFalse(viewModel.state.value.startsTrackingStock)

        viewModel.onIntent(ProductFormIntent.PriceChange("4000"))
        viewModel.onIntent(ProductFormIntent.Save)

        assertEquals(beer.copy(unitPrice = 4_000, tracksStock = true, stockQuantity = 47, lowStockThreshold = 10), products.products.value.single())
        assertTrue(products.initialCounts.isEmpty())
        assertEquals(ProductFormEffect.Saved, viewModel.effects.first())
    }

    @Test
    fun theStockControlIsTurnedOffAlsoWithoutConnectionAndTheStockStays() {
        products.products.value = listOf(beer.copy(tracksStock = true, stockQuantity = -2))
        products.isUpToDate.value = false
        val viewModel = form("beer")

        viewModel.onIntent(ProductFormIntent.StockControlChange(false))
        viewModel.onIntent(ProductFormIntent.Save)

        assertEquals(false to -2, products.products.value.single().let { it.tracksStock to it.stockQuantity })
    }

    @Test
    fun countsAreWholeUnits() {
        val viewModel = form("beer")

        viewModel.onIntent(ProductFormIntent.CountChange("12,5 und."))
        viewModel.onIntent(ProductFormIntent.ThresholdChange("-3"))

        assertEquals("125" to "3", viewModel.state.value.countText to viewModel.state.value.thresholdText)
    }

    @Test
    fun aNewProductStartsEmptyAndActive() {
        val state = form(productId = null).state.value

        assertTrue(state.isNew)
        assertEquals("", state.name)
        assertTrue(state.active)
        assertEquals(listOf(drinks, snacks), state.categories)
    }

    @Test
    fun creatingAProductSavesItAndClosesTheForm() = runTest {
        val viewModel = form(productId = null)
        viewModel.onIntent(ProductFormIntent.NameChange("Papas BBQ"))
        viewModel.onIntent(ProductFormIntent.PriceChange("2.000 pesos"))
        viewModel.onIntent(ProductFormIntent.CategorySelect("snacks"))

        viewModel.onIntent(ProductFormIntent.Save)

        val created = products.products.value.single { it.name == "Papas BBQ" }
        assertEquals(2_000L to "snacks", created.unitPrice to created.categoryId)
        assertEquals(ProductFormEffect.Saved, viewModel.effects.first())
    }

    @Test
    fun editingShowsTheProductAndKeepsWhatTheFormDoesNotEdit() = runTest {
        val viewModel = form(productId = "beer")
        assertEquals("Cerveza Aguila" to "3500", viewModel.state.value.name to viewModel.state.value.priceText)
        assertFalse(viewModel.state.value.isNew)

        viewModel.onIntent(ProductFormIntent.PriceChange("4000"))
        viewModel.onIntent(ProductFormIntent.ActiveChange(false))
        viewModel.onIntent(ProductFormIntent.Save)

        assertEquals(beer.copy(unitPrice = 4_000, active = false), products.products.value.single())
    }

    @Test
    fun aWrongFieldIsMarkedAndNothingIsSaved() {
        val viewModel = form(productId = null)
        viewModel.onIntent(ProductFormIntent.NameChange("Papas"))

        viewModel.onIntent(ProductFormIntent.Save)
        assertEquals(InventoryError.InvalidPrice, viewModel.state.value.fieldError)

        viewModel.onIntent(ProductFormIntent.PriceChange("2000"))
        assertNull(viewModel.state.value.fieldError)

        viewModel.onIntent(ProductFormIntent.Save)
        assertEquals(InventoryError.MissingCategory, viewModel.state.value.fieldError)
        assertEquals(listOf(beer), products.products.value)
    }

    @Test
    fun aRejectedSaveKeepsTheFormOpenAndWarns() = runTest {
        products.saveFailure = InventoryError.NotAllowed
        val viewModel = form(productId = "beer")

        viewModel.onIntent(ProductFormIntent.Save)

        assertEquals(ProductFormEffect.SaveFailed(InventoryError.NotAllowed), viewModel.effects.first())
        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun tellsWhenTheProductToEditDoesNotExist() {
        assertTrue(form(productId = "gone").state.value.notFound)
    }

    // ---- categories

    private fun categoriesScreen() = CategoriesViewModel(
        observeInventory,
        SaveCategoryUseCase(categories),
        MoveCategoryUseCase(categories),
        DeleteCategoryUseCase(categories, products),
    ).also { it.state.shown() }

    private fun CategoriesViewModel.names() = state.value.categories.map { it.name }

    @Test
    fun createsACategory() {
        val viewModel = categoriesScreen()
        viewModel.onIntent(CategoriesIntent.AddClick)
        viewModel.onIntent(CategoriesIntent.NameChange("Bar"))

        viewModel.onIntent(CategoriesIntent.ConfirmDialog)

        assertEquals(listOf("Bebidas", "Snacks", "Bar"), viewModel.names())
        assertNull(viewModel.state.value.dialog)
    }

    @Test
    fun renamesACategory() {
        val viewModel = categoriesScreen()
        viewModel.onIntent(CategoriesIntent.RenameClick(snacks))
        assertEquals("Snacks", assertIs<CategoryDialog.Name>(viewModel.state.value.dialog).text)

        viewModel.onIntent(CategoriesIntent.NameChange("Pasabocas"))
        viewModel.onIntent(CategoriesIntent.ConfirmDialog)

        assertEquals(listOf("Bebidas", "Pasabocas"), viewModel.names())
    }

    @Test
    fun aRepeatedNameKeepsTheDialogOpenWithItsError() {
        val viewModel = categoriesScreen()
        viewModel.onIntent(CategoriesIntent.AddClick)
        viewModel.onIntent(CategoriesIntent.NameChange("bebidas"))

        viewModel.onIntent(CategoriesIntent.ConfirmDialog)

        val dialog = assertIs<CategoryDialog.Name>(viewModel.state.value.dialog)
        assertEquals(InventoryError.DuplicateCategory, dialog.error)
        assertEquals(2, viewModel.names().size)

        viewModel.onIntent(CategoriesIntent.NameChange("Bar"))
        assertNull(assertIs<CategoryDialog.Name>(viewModel.state.value.dialog).error)
    }

    @Test
    fun movesACategory() {
        val viewModel = categoriesScreen()

        viewModel.onIntent(CategoriesIntent.Move("snacks", MoveDirection.UP))

        assertEquals(listOf("Snacks", "Bebidas"), viewModel.names())
    }

    @Test
    fun deletesAnEmptyCategoryAfterConfirming() {
        val viewModel = categoriesScreen()
        viewModel.onIntent(CategoriesIntent.DeleteClick(snacks))
        assertEquals(CategoryDialog.Delete(snacks), viewModel.state.value.dialog)

        viewModel.onIntent(CategoriesIntent.ConfirmDialog)

        assertEquals(listOf("Bebidas"), viewModel.names())
    }

    @Test
    fun aCategoryWithProductsIsNotDeletedAndTheReasonIsShown() = runTest {
        val viewModel = categoriesScreen()
        viewModel.onIntent(CategoriesIntent.DeleteClick(drinks))

        viewModel.onIntent(CategoriesIntent.ConfirmDialog)

        assertEquals(CategoriesEffect.Failed(InventoryError.CategoryInUse), viewModel.effects.first())
        assertEquals(listOf("Bebidas", "Snacks"), viewModel.names())
    }

    @Test
    fun dismissingADialogChangesNothing() {
        val viewModel = categoriesScreen()
        viewModel.onIntent(CategoriesIntent.DeleteClick(snacks))

        viewModel.onIntent(CategoriesIntent.DismissDialog)

        assertNull(viewModel.state.value.dialog)
        assertEquals(2, viewModel.names().size)
    }

    // ---- RF-INV-07: tax of a product

    @Test
    fun theFormOffersTheActiveTaxesAndShowsTheOneOfTheProduct() {
        val state = form(productId = "beer").state.value

        assertEquals("iva", state.taxId)
        assertEquals(listOf(iva), state.taxes)
        assertEquals(listOf(iva), form(productId = null).state.value.taxes)
    }

    @Test
    fun anInactiveTaxIsOfferedOnlyToTheProductThatHasIt() {
        products.products.value = listOf(beer.copy(taxId = "old"))

        val state = form(productId = "beer").state.value

        assertEquals("old", state.taxId)
        assertEquals(listOf(oldTax, iva), state.taxes)
    }

    @Test
    fun theTaxOfAProductCanBeChangedOrRemoved() = runTest {
        val viewModel = form(productId = "beer")

        viewModel.onIntent(ProductFormIntent.TaxSelect(null))
        viewModel.onIntent(ProductFormIntent.Save)

        assertNull(products.products.value.single().taxId)
        assertEquals(ProductFormEffect.Saved, viewModel.effects.first())
    }

    @Test
    fun theInventoryOpensTheTaxes() = runTest {
        val viewModel = inventory()

        viewModel.onIntent(InventoryIntent.ManageTaxes)

        assertEquals(InventoryEffect.NavigateToTaxes, viewModel.effects.first())
        assertEquals(iva, viewModel.state.value.inventory.taxOf(beer))
    }

    // ---- taxes screen

    private fun taxesScreen() = TaxesViewModel(observeInventory, SaveTaxUseCase(taxes)).also { it.state.shown() }

    @Test
    fun createsATax() {
        val viewModel = taxesScreen()
        viewModel.onIntent(TaxesIntent.AddClick)
        viewModel.onIntent(TaxesIntent.NameChange("Reducido"))
        viewModel.onIntent(TaxesIntent.RateChange("8,5 %"))

        viewModel.onIntent(TaxesIntent.Save)

        assertNull(viewModel.state.value.form)
        assertEquals(8_50, viewModel.state.value.taxes.single { it.name == "Reducido" }.rate)
    }

    @Test
    fun editingShowsTheTaxAsItIsTypedAndCanDeactivateIt() {
        val viewModel = taxesScreen()

        viewModel.onIntent(TaxesIntent.EditClick(iva))
        assertEquals(TaxForm(taxId = "iva", name = "IVA", rateText = "19", active = true), viewModel.state.value.form)

        viewModel.onIntent(TaxesIntent.ActiveChange(false))
        viewModel.onIntent(TaxesIntent.Save)

        assertEquals(iva.copy(active = false), taxes.taxes.value.single { it.id == "iva" })
    }

    @Test
    fun aWrongPercentageKeepsTheFormOpenWithItsError() {
        val viewModel = taxesScreen()
        viewModel.onIntent(TaxesIntent.AddClick)
        viewModel.onIntent(TaxesIntent.NameChange("IVA nuevo"))
        viewModel.onIntent(TaxesIntent.RateChange("150"))

        viewModel.onIntent(TaxesIntent.Save)

        assertEquals(InventoryError.InvalidTaxRate, viewModel.state.value.form?.error)
        assertEquals(2, taxes.taxes.value.size)

        viewModel.onIntent(TaxesIntent.RateChange("15"))
        assertNull(viewModel.state.value.form?.error)
    }

    @Test
    fun aRejectedTaxClosesTheFormAndWarns() = runTest {
        taxes.saveFailure = InventoryError.NotAllowed
        val viewModel = taxesScreen()
        viewModel.onIntent(TaxesIntent.EditClick(iva))

        viewModel.onIntent(TaxesIntent.Save)

        assertEquals(TaxesEffect.Failed(InventoryError.NotAllowed), viewModel.effects.first())
        assertNull(viewModel.state.value.form)
    }

    @Test
    fun dismissingTheFormSavesNothing() {
        val viewModel = taxesScreen()
        viewModel.onIntent(TaxesIntent.EditClick(iva))
        viewModel.onIntent(TaxesIntent.RateChange("5"))

        viewModel.onIntent(TaxesIntent.DismissForm)

        assertNull(viewModel.state.value.form)
        assertEquals(19_00, taxes.taxes.value.single { it.id == "iva" }.rate)
    }
}
