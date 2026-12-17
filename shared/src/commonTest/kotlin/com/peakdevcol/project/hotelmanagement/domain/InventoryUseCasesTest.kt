package com.peakdevcol.project.hotelmanagement.domain

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.launch
import com.peakdevcol.project.hotelmanagement.domain.model.CatalogGroup
import com.peakdevcol.project.hotelmanagement.domain.model.Category
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.Product
import com.peakdevcol.project.hotelmanagement.domain.model.Tax
import com.peakdevcol.project.hotelmanagement.domain.usecase.DeleteCategoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveOrderCatalogUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeCatalogRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.MoveCategoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.MoveDirection
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveInventoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveCategoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveProductUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveTaxUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.StockControl
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCategoryRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeProductRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTaxRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryUseCasesTest {
    private val snacks = Category(id = "snacks", name = "Snacks", position = 1)
    private val drinks = Category(id = "drinks", name = "Bebidas", position = 0)
    private val empty = Category(id = "pool", name = "Piscina", position = 2)
    private val beer = InventoryProduct(id = "beer", name = "cerveza Aguila", unitPrice = 3_500, categoryId = "drinks")
    private val water = InventoryProduct(id = "water", name = "Agua", unitPrice = 2_000, categoryId = "drinks")
    private val chips = InventoryProduct(id = "chips", name = "Papas", unitPrice = 2_500, categoryId = "snacks")
    private val oldJuice = InventoryProduct(id = "juice", name = "Jugo", unitPrice = 4_000, categoryId = "drinks", active = false)

    private val categories = FakeCategoryRepository(snacks, drinks, empty)
    private val products = FakeProductRepository(beer, water, chips, oldJuice)
    private val iva = Tax(id = "iva", name = "IVA", rate = 19_00)
    private val consumption = Tax(id = "consumption", name = "Impoconsumo", rate = 8_00, active = false)
    private val taxes = FakeTaxRepository(iva, consumption)
    private val auth = FakeAuthRepository(userId = "admin")

    private suspend fun orderCatalog() = ObserveOrderCatalogUseCase(FakeCatalogRepository(products, categories, taxes), products)().first()

    private fun categoryNames() = categories.categories.value.sortedBy { it.position }.map { it.name }

    // ---- RF-ORD-07: what can be ordered

    @Test
    fun theCatalogIsGroupedByCategoryInTheOrderOfTheAdministrator() = runTest {
        val catalog = orderCatalog()

        assertEquals(listOf("Bebidas", "Snacks"), catalog.map { it.categoryName })
        assertEquals(listOf("Agua", "cerveza Aguila"), catalog.first().products.map { it.name })
    }

    @Test
    fun inactiveProductsAndEmptyCategoriesAreNotOffered() = runTest {
        val catalog = orderCatalog()

        assertTrue(catalog.none { group -> group.products.any { it.id == "juice" } })
        assertTrue(catalog.none { it.categoryName == "Piscina" })
    }

    @Test
    fun aCatalogProductIsReadyToBeAddedToAnOrder() = runTest {
        val offered = orderCatalog().last().products.single()

        assertEquals(Product(id = "chips", name = "Papas", unitPrice = 2_500, quantity = 1), offered)
    }

    @Test
    fun aProductWhoseCategoryIsGoneIsStillOffered() = runTest {
        categories.categories.value = listOf(drinks)

        val catalog = orderCatalog()

        assertEquals(CatalogGroup(null, listOf(Product(id = "chips", name = "Papas", unitPrice = 2_500))), catalog.last())
    }

    @Test
    fun anInventoryThatCannotBeReadIsAFailure() = runTest {
        products.readFailure = IllegalStateException("permission denied")

        assertTrue(runCatching { orderCatalog() }.isFailure)
    }

    // ---- RF-INV-01

    @Test
    fun theInventoryShowsEveryProductAlsoTheInactiveOnes() = runTest {
        val inventory = ObserveInventoryUseCase(products, categories, taxes)().first()

        assertEquals(listOf(drinks, snacks, empty), inventory.categories)
        assertEquals(listOf("Agua", "cerveza Aguila", "Jugo"), inventory.productsOf(drinks).map { it.name })
        assertTrue(inventory.productsOf(empty).isEmpty())
    }

    // ---- RF-INV-02 and RF-INV-03

    @Test
    fun createsAProductWithANewId() = runTest {
        val result = SaveProductUseCase(products, auth)(productId = null, name = "  Corona  ", unitPrice = 6_000, categoryId = "drinks")

        assertTrue(result.isSuccess)
        val created = products.products.value.last()
        assertEquals("Corona" to 6_000L, created.name to created.unitPrice)
        assertTrue(created.active)
        assertNotEquals("", created.id)
    }

    @Test
    fun editingKeepsTheIdSoTheProductIsNotDuplicated() = runTest {
        SaveProductUseCase(products, auth)(productId = "beer", name = "Cerveza Aguila Light", unitPrice = 4_000, categoryId = "drinks")

        val edited = products.products.value.single { it.id == "beer" }
        assertEquals("Cerveza Aguila Light" to 4_000L, edited.name to edited.unitPrice)
        assertEquals(4, products.products.value.size)
    }

    @Test
    fun deactivatingKeepsTheProductInTheInventory() = runTest {
        SaveProductUseCase(products, auth)(productId = "beer", name = beer.name, unitPrice = beer.unitPrice, categoryId = "drinks", active = false)

        assertEquals(false, products.products.value.single { it.id == "beer" }.active)
    }

    @Test
    fun aProductNeedsNamePriceAndCategory() = runTest {
        val save = SaveProductUseCase(products, auth)

        assertEquals(InventoryError.BlankName, save(null, "   ", 1_000, "drinks").exceptionOrNull())
        assertEquals(InventoryError.InvalidPrice, save(null, "Corona", 0, "drinks").exceptionOrNull())
        assertEquals(InventoryError.InvalidPrice, save(null, "Corona", null, "drinks").exceptionOrNull())
        assertEquals(InventoryError.MissingCategory, save(null, "Corona", 1_000, null).exceptionOrNull())
        assertEquals(4, products.products.value.size)
    }

    // ---- RF-INV-05: the stock control

    @Test
    fun turningTheControlOnRecordsTheInitialCount() = runTest {
        val result = SaveProductUseCase(products, auth)(
            productId = "beer", name = beer.name, unitPrice = beer.unitPrice, categoryId = "drinks",
            stockControl = StockControl(tracksStock = true, countedQuantity = 50, lowStockThreshold = 10),
        )

        assertTrue(result.isSuccess)
        assertEquals(listOf(Triple("beer", 50, "admin")), products.initialCounts)
        val saved = products.products.value.single { it.id == "beer" }
        assertEquals(Triple(true, 50, 10), Triple(saved.tracksStock, saved.stockQuantity, saved.lowStockThreshold))
    }

    @Test
    fun aNewProductCanStartWithItsCount() = runTest {
        SaveProductUseCase(products, auth)(
            productId = null, name = "Gaseosa", unitPrice = 3_000, categoryId = "drinks",
            stockControl = StockControl(tracksStock = true, countedQuantity = 24),
        )

        assertEquals(24, products.products.value.single { it.name == "Gaseosa" }.stockQuantity)
        assertEquals(1, products.initialCounts.size)
    }

    @Test
    fun turningTheControlOnNeedsAWholeCountOfZeroOrMore() = runTest {
        val save = SaveProductUseCase(products, auth)

        assertEquals(InventoryError.MissingStockCount, save("beer", beer.name, beer.unitPrice, "drinks", stockControl = StockControl(tracksStock = true)).exceptionOrNull())
        assertEquals(
            InventoryError.InvalidStockQuantity,
            save("beer", beer.name, beer.unitPrice, "drinks", stockControl = StockControl(tracksStock = true, countedQuantity = -1)).exceptionOrNull(),
        )
        assertEquals(
            InventoryError.InvalidStockQuantity,
            save("beer", beer.name, beer.unitPrice, "drinks", stockControl = StockControl(tracksStock = true, countedQuantity = 5, lowStockThreshold = -1)).exceptionOrNull(),
        )
        assertTrue(products.initialCounts.isEmpty())
    }

    @Test
    fun turningTheControlOnNeedsConnection() = runTest {
        products.isUpToDate.value = false

        val result = SaveProductUseCase(products, auth)("beer", beer.name, beer.unitPrice, "drinks", stockControl = StockControl(tracksStock = true, countedQuantity = 50))

        assertEquals(InventoryError.NoConnection, result.exceptionOrNull())
    }

    // A product that already keeps stock is edited like any other: no new count, and the stock stays.
    @Test
    fun editingAProductThatKeepsStockDoesNotCountAgain() = runTest {
        products.products.value = listOf(beer.copy(tracksStock = true, stockQuantity = 47))

        SaveProductUseCase(products, auth)("beer", "Cerveza", 4_000, "drinks", stockControl = StockControl(tracksStock = true, countedQuantity = 99, lowStockThreshold = 5))

        assertEquals(beer.copy(name = "Cerveza", unitPrice = 4_000, tracksStock = true, stockQuantity = 47, lowStockThreshold = 5), products.products.value.single())
        assertTrue(products.initialCounts.isEmpty())
    }

    @Test
    fun turningTheControlOffKeepsTheStock() = runTest {
        products.products.value = listOf(beer.copy(tracksStock = true, stockQuantity = 47))

        SaveProductUseCase(products, auth)("beer", beer.name, beer.unitPrice, "drinks", stockControl = StockControl(tracksStock = false))

        assertEquals(false to 47, products.products.value.single().let { it.tracksStock to it.stockQuantity })
    }

    // RF-INV-08 and decision 9: the picker shows the stock registered, only for the products that keep one.
    @Test
    fun theCatalogCarriesTheStockOfTheProductsThatKeepOne() = runTest {
        products.products.value = listOf(beer.copy(tracksStock = true, stockQuantity = -2), water, chips)

        val drinksGroup = orderCatalog().first()

        assertEquals(mapOf("beer" to -2), drinksGroup.stockByProductId)
        assertEquals(null, drinksGroup.stockOf(drinksGroup.products.single { it.id == "water" }))
    }

    // Decision 1A of the reads plan: a sale changes the stock, not the catalog, so the stock is listened to apart.
    @Test
    fun theStockOfThePickerFollowsEachSaleWhileItIsOpen() = runTest {
        products.products.value = listOf(beer.copy(tracksStock = true, stockQuantity = 5), water, chips)
        val stockOfBeer = mutableListOf<Int?>()
        val listening = launch(UnconfinedTestDispatcher(testScheduler)) {
            ObserveOrderCatalogUseCase(FakeCatalogRepository(products, categories, taxes), products)()
                .collect { catalog -> stockOfBeer += catalog.first().stockByProductId["beer"] }
        }

        products.products.value = listOf(beer.copy(tracksStock = true, stockQuantity = 4), water, chips)
        listening.cancel()

        assertEquals(5, stockOfBeer.first())
        assertEquals(4, stockOfBeer.last())
        assertEquals(1, products.trackedProductListens)
    }

    // ---- RF-INV-04

    @Test
    fun aNewCategoryGoesToTheEnd() = runTest {
        SaveCategoryUseCase(categories)(categoryId = null, name = " Bar ")

        assertEquals(listOf("Bebidas", "Snacks", "Piscina", "Bar"), categoryNames())
    }

    @Test
    fun theFirstCategoryStartsTheList() = runTest {
        val emptyInventory = FakeCategoryRepository()

        SaveCategoryUseCase(emptyInventory)(categoryId = null, name = "Bar")

        assertEquals(0, emptyInventory.categories.value.single().position)
    }

    @Test
    fun renamingKeepsThePlaceAndTheProductsOfTheCategory() = runTest {
        SaveCategoryUseCase(categories)(categoryId = "drinks", name = "Bebidas frías")

        assertEquals(listOf("Bebidas frías", "Snacks", "Piscina"), categoryNames())
        assertEquals("drinks", categories.categories.value.single { it.name == "Bebidas frías" }.id)
    }

    @Test
    fun categoryNamesAreRequiredAndNotRepeated() = runTest {
        val save = SaveCategoryUseCase(categories)

        assertEquals(InventoryError.BlankName, save(null, "  ").exceptionOrNull())
        assertEquals(InventoryError.DuplicateCategory, save(null, "snacks").exceptionOrNull())
        assertEquals(InventoryError.DuplicateCategory, save("drinks", "Snacks").exceptionOrNull())
        assertTrue(save("snacks", "SNACKS").isSuccess)
        assertEquals(InventoryError.NotFound, save("gone", "Postres").exceptionOrNull())
    }

    @Test
    fun movingACategoryChangesTheOrder() = runTest {
        val move = MoveCategoryUseCase(categories)

        move("pool", MoveDirection.UP)
        assertEquals(listOf("Bebidas", "Piscina", "Snacks"), categoryNames())

        move("drinks", MoveDirection.DOWN)
        assertEquals(listOf("Piscina", "Bebidas", "Snacks"), categoryNames())
    }

    @Test
    fun theFirstCategoryCannotGoUpNorTheLastDown() = runTest {
        val move = MoveCategoryUseCase(categories)

        assertTrue(move("drinks", MoveDirection.UP).isSuccess)
        assertTrue(move("pool", MoveDirection.DOWN).isSuccess)

        assertEquals(listOf("Bebidas", "Snacks", "Piscina"), categoryNames())
    }

    @Test
    fun aCategoryWithoutProductsCanBeDeleted() = runTest {
        val result = DeleteCategoryUseCase(categories, products)("pool")

        assertTrue(result.isSuccess)
        assertEquals(listOf("Bebidas", "Snacks"), categoryNames())
    }

    @Test
    fun aCategoryWithProductsIsNotDeletedEvenIfTheyAreInactive() = runTest {
        products.products.value = listOf(oldJuice)

        val result = DeleteCategoryUseCase(categories, products)("drinks")

        assertEquals(InventoryError.CategoryInUse, result.exceptionOrNull())
        assertEquals(3, categories.categories.value.size)
    }

    // ---- RF-INV-07

    @Test
    fun aProductCarriesTheRateOfItsTaxIntoTheOrder() = runTest {
        products.products.value = listOf(beer.copy(taxId = "iva"), water)

        val offered = orderCatalog().single().products

        assertEquals(listOf("Agua" to 0, "cerveza Aguila" to 19_00), offered.map { it.name to it.taxRate })
    }

    @Test
    fun anInactiveTaxIsNotAppliedToNewOrders() = runTest {
        products.products.value = listOf(beer.copy(taxId = "consumption"))

        val offered = orderCatalog().single().products.single()

        assertEquals(0, offered.taxRate)
    }

    @Test
    fun theInventoryListsEveryTaxByName() = runTest {
        val inventory = ObserveInventoryUseCase(products, categories, taxes)().first()

        assertEquals(listOf(consumption, iva), inventory.taxes)
        assertEquals(iva, inventory.taxOf(beer.copy(taxId = "iva")))
    }

    @Test
    fun createsATaxFromThePercentageAsTyped() = runTest {
        val emptyTaxes = FakeTaxRepository()

        val result = SaveTaxUseCase(emptyTaxes)(taxId = null, name = " IVA ", rateText = "19")
        SaveTaxUseCase(emptyTaxes)(taxId = null, name = "Reducido", rateText = "8,5")

        assertTrue(result.isSuccess)
        assertEquals(listOf("IVA" to 19_00, "Reducido" to 8_50), emptyTaxes.taxes.value.map { it.name to it.rate })
    }

    @Test
    fun editingATaxKeepsItsIdAndCanDeactivateIt() = runTest {
        SaveTaxUseCase(taxes)(taxId = "iva", name = "IVA", rateText = "16", active = false)

        assertEquals(Tax(id = "iva", name = "IVA", rate = 16_00, active = false), taxes.taxes.value.single { it.id == "iva" })
        assertEquals(2, taxes.taxes.value.size)
    }

    @Test
    fun aTaxNeedsANameAndAValidPercentage() = runTest {
        val save = SaveTaxUseCase(taxes)

        assertEquals(InventoryError.BlankName, save(null, "  ", "19").exceptionOrNull())
        listOf("", "0", "abc", "101", "19,555", "-5", "1.2.3").forEach { rate ->
            assertEquals(InventoryError.InvalidTaxRate, save(null, "IVA", rate).exceptionOrNull(), rate)
        }
        assertEquals(2, taxes.taxes.value.size)
    }
}
