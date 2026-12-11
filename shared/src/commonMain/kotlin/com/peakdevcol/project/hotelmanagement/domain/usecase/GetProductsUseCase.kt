package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.CatalogGroup
import com.peakdevcol.project.hotelmanagement.domain.model.Inventory
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.Product
import com.peakdevcol.project.hotelmanagement.domain.repository.CategoryRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ProductRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TaxRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/**
 * RF-ORD-07: the products that can be ordered, grouped by category in the order the administrator
 * gave them. Inactive products and empty categories are left out. Each product carries the rate
 * of its tax (RF-INV-07), and each group the stock of the products that keep one (RF-INV-08).
 */
class GetProductsUseCase(
    private val productRepository: ProductRepository,
    private val categoryRepository: CategoryRepository,
    private val taxRepository: TaxRepository,
) {
    suspend operator fun invoke(): Result<List<CatalogGroup>> = try {
        val inventory = Inventory(
            categories = categoryRepository.observeCategories().first().sortedBy { it.position },
            products = productRepository.observeProducts().first().filter { it.active },
            taxes = taxRepository.observeTaxes().first(),
        )
        val groups = inventory.categories.map { inventory.groupOf(it.name, inventory.productsOf(it)) } +
            inventory.groupOf(categoryName = null, products = inventory.productsWithoutCategory)
        Result.success(groups.filter { it.products.isNotEmpty() })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun Inventory.groupOf(categoryName: String?, products: List<InventoryProduct>) = CatalogGroup(
        categoryName = categoryName,
        products = orderProducts(products),
        stockByProductId = products.filter { it.tracksStock }.associate { it.id to it.stockQuantity },
    )

    // The order copies the rate with the name and the price, so later changes to the tax do not alter it.
    private fun Inventory.orderProducts(products: List<InventoryProduct>): List<Product> =
        products.map { Product(id = it.id, name = it.name, unitPrice = it.unitPrice, taxRate = appliedTaxRateOf(it)) }
}
