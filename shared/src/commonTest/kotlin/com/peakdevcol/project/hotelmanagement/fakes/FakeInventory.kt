package com.peakdevcol.project.hotelmanagement.fakes

import kotlinx.coroutines.flow.combine
import com.peakdevcol.project.hotelmanagement.domain.model.Inventory
import com.peakdevcol.project.hotelmanagement.domain.repository.CatalogRepository
import com.peakdevcol.project.hotelmanagement.domain.model.CatalogGroup
import com.peakdevcol.project.hotelmanagement.domain.model.Category
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.Product
import com.peakdevcol.project.hotelmanagement.domain.model.Tax
import com.peakdevcol.project.hotelmanagement.domain.repository.CategoryRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ProductRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TaxRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveOrderCatalogUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

class FakeProductRepository(vararg products: InventoryProduct) : ProductRepository {
    val products = MutableStateFlow(products.toList())
    val isUpToDate = MutableStateFlow(true)
    var readFailure: Throwable? = null
    var saveFailure: InventoryError? = null

    /** The initial counts recorded, as (product id, units, employee id). */
    val initialCounts = mutableListOf<Triple<String, Int, String>>()

    /** How many times the products that keep stock were listened to (decision 8A of 2026-12-11). */
    var trackedProductListens = 0

    override fun observeProducts(): Flow<List<InventoryProduct>> =
        readFailure?.let { error -> flow { throw error } } ?: products

    override fun observeTrackedProducts(): Flow<List<InventoryProduct>> =
        products.map { all -> all.filter { it.tracksStock } }.onStart { trackedProductListens++ }

    override fun observeIsUpToDate(): Flow<Boolean> = isUpToDate

    // Like the merge of Firestore, saving keeps the stock the product already had.
    override suspend fun save(product: InventoryProduct): Result<Unit> {
        saveFailure?.let { return Result.failure(it) }
        val stock = products.value.firstOrNull { it.id == product.id }?.stockQuantity ?: 0
        products.value = products.value.filterNot { it.id == product.id } + product.copy(stockQuantity = stock)
        return Result.success(Unit)
    }

    override suspend fun startTrackingStock(product: InventoryProduct, countedQuantity: Int, employeeId: String): Result<Unit> {
        saveFailure?.let { return Result.failure(it) }
        if (!isUpToDate.value) return Result.failure(InventoryError.NoConnection)
        initialCounts += Triple(product.id, countedQuantity, employeeId)
        products.value = products.value.filterNot { it.id == product.id } + product.copy(tracksStock = true, stockQuantity = countedQuantity)
        return Result.success(Unit)
    }
}

class FakeCategoryRepository(vararg categories: Category) : CategoryRepository {
    val categories = MutableStateFlow(categories.toList())
    var saveFailure: InventoryError? = null

    override fun observeCategories(): Flow<List<Category>> = categories

    override suspend fun save(categories: List<Category>): Result<Unit> {
        saveFailure?.let { return Result.failure(it) }
        val savedIds = categories.map { it.id }.toSet()
        this.categories.value = this.categories.value.filterNot { it.id in savedIds } + categories
        return Result.success(Unit)
    }

    override suspend fun delete(categoryId: String): Result<Unit> {
        saveFailure?.let { return Result.failure(it) }
        categories.value = categories.value.filterNot { it.id == categoryId }
        return Result.success(Unit)
    }
}

class FakeTaxRepository(vararg taxes: Tax) : TaxRepository {
    val taxes = MutableStateFlow(taxes.toList())
    var saveFailure: InventoryError? = null

    override fun observeTaxes(): Flow<List<Tax>> = taxes

    override suspend fun save(tax: Tax): Result<Unit> {
        saveFailure?.let { return Result.failure(it) }
        taxes.value = taxes.value.filterNot { it.id == tax.id } + tax
        return Result.success(Unit)
    }
}

/**
 * The catalog the device kept, which in a test is always the one of the inventory: the products,
 * categories and taxes as their fakes have them now.
 */
class FakeCatalogRepository(
    private val products: FakeProductRepository = FakeProductRepository(),
    private val categories: FakeCategoryRepository = FakeCategoryRepository(),
    private val taxes: FakeTaxRepository = FakeTaxRepository(),
) : CatalogRepository {
    override fun observeCatalog(): Flow<Inventory> =
        combine(products.observeProducts(), categories.observeCategories(), taxes.observeTaxes()) { all, groups, rates ->
            Inventory(categories = groups, products = all, taxes = rates)
        }
}

/** An inventory with a single category, for the screens that only need something to order. */
class FakeCatalog(vararg products: Product) {
    val categoryName = "Bebidas"
    val productRepository = FakeProductRepository()
    private val categoryRepository = FakeCategoryRepository(Category(id = "drinks", name = categoryName, position = 0))
    val observeOrderCatalog = ObserveOrderCatalogUseCase(FakeCatalogRepository(productRepository, categoryRepository), productRepository)

    init {
        offer(products.toList())
    }

    fun offer(products: List<Product>) {
        productRepository.products.value =
            products.map { InventoryProduct(id = it.id, name = it.name, unitPrice = it.unitPrice, categoryId = "drinks") }
    }

    fun groupOf(vararg products: Product) = listOf(CatalogGroup(categoryName, products.toList()))
}
