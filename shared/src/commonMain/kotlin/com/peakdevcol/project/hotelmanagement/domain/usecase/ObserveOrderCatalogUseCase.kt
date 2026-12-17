package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.CatalogGroup
import com.peakdevcol.project.hotelmanagement.domain.model.Inventory
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.Product
import com.peakdevcol.project.hotelmanagement.domain.repository.CatalogRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * RF-ORD-07: the products that can be ordered, grouped by category in the order the administrator
 * gave them. Inactive products and empty categories are left out. Each product carries the rate
 * of its tax (RF-INV-07), and each group the stock of the products that keep one (RF-INV-08).
 *
 * Decision 1A of the reads plan: the catalog comes from what the device kept until an administrator
 * changes it, and the stock is listened to live, only for the products that keep one.
 */
class ObserveOrderCatalogUseCase(
    private val catalogRepository: CatalogRepository,
    private val productRepository: ProductRepository,
) {
    operator fun invoke(): Flow<List<CatalogGroup>> =
        combine(catalogRepository.observeCatalog(), productRepository.observeTrackedProducts()) { catalog, tracked ->
            val stockByProductId = tracked.filter { it.tracksStock }.associate { it.id to it.stockQuantity }
            val inventory = catalog.copy(
                categories = catalog.categories.sortedBy { it.position },
                products = catalog.products.filter { it.active },
            )
            val groups = inventory.categories.map { inventory.groupOf(it.name, inventory.productsOf(it), stockByProductId) } +
                inventory.groupOf(categoryName = null, products = inventory.productsWithoutCategory, stockByProductId = stockByProductId)
            groups.filter { it.products.isNotEmpty() }
        }

    private fun Inventory.groupOf(categoryName: String?, products: List<InventoryProduct>, stockByProductId: Map<String, Int>) = CatalogGroup(
        categoryName = categoryName,
        products = orderProducts(products),
        stockByProductId = products.mapNotNull { product -> stockByProductId[product.id]?.let { product.id to it } }.toMap(),
    )

    // The order copies the rate with the name and the price, so later changes to the tax do not alter it.
    private fun Inventory.orderProducts(products: List<InventoryProduct>): List<Product> =
        products.map { Product(id = it.id, name = it.name, unitPrice = it.unitPrice, taxRate = appliedTaxRateOf(it)) }
}
