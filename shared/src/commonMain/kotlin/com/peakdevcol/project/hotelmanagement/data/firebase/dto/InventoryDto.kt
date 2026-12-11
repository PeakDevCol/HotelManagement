package com.peakdevcol.project.hotelmanagement.data.firebase.dto

import com.peakdevcol.project.hotelmanagement.domain.model.Category
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.Tax
import kotlinx.serialization.Serializable

/** A category stored at `Categories/{id}`. */
@Serializable
internal data class CategoryDto(
    val name: String = "",
    val position: Int = 0,
)

internal fun Category.toDto() = CategoryDto(name = name, position = position)

internal fun CategoryDto.toCategory(id: String) = Category(id = id, name = name, position = position)

/** A tax stored at `Taxes/{id}`. The rate is in hundredths of a point: 19 % is 1900. */
@Serializable
internal data class TaxDto(
    val name: String = "",
    val rate: Int = 0,
    val active: Boolean = true,
)

internal fun Tax.toDto() = TaxDto(name = name, rate = rate, active = active)

internal fun TaxDto.toTax(id: String) = Tax(id = id, name = name, rate = rate, active = active)

/**
 * A product stored at `Products/{id}`. The lines of an order use [ProductDto], which copies name and
 * price. Products saved before the stock control (RF-INV-05) have none of its fields.
 */
@Serializable
internal data class InventoryProductDto(
    val name: String = "",
    val unitPrice: Long = 0,
    val categoryId: String = "",
    val taxId: String? = null,
    val active: Boolean = true,
    val tracksStock: Boolean = false,
    val stockQuantity: Int = 0,
    val lowStockThreshold: Int? = null,
    /** Lets the rules match each change of the stock with its movement. */
    val lastMovementId: String? = null,
)

/**
 * What the form of a product writes, merged into the document. The stock and its last movement
 * are left out, so a copy of the product made earlier, or without connection, never overwrites a
 * stock that a payment lowered meanwhile.
 */
@Serializable
internal data class ProductCatalogDto(
    val name: String,
    val unitPrice: Long,
    val categoryId: String,
    val taxId: String?,
    val active: Boolean,
    val tracksStock: Boolean,
    val lowStockThreshold: Int?,
)

/** RF-INV-05: the catalog of the product with the stock of its initial count, merged into the document. */
@Serializable
internal data class ProductStockStartDto(
    val name: String,
    val unitPrice: Long,
    val categoryId: String,
    val taxId: String?,
    val active: Boolean,
    val tracksStock: Boolean,
    val lowStockThreshold: Int?,
    val stockQuantity: Int,
    val lastMovementId: String,
)

internal fun InventoryProduct.toCatalogDto() = ProductCatalogDto(
    name = name,
    unitPrice = unitPrice,
    categoryId = categoryId,
    taxId = taxId,
    active = active,
    tracksStock = tracksStock,
    lowStockThreshold = lowStockThreshold,
)

internal fun InventoryProduct.toStockStartDto(movementId: String) = ProductStockStartDto(
    name = name,
    unitPrice = unitPrice,
    categoryId = categoryId,
    taxId = taxId,
    active = active,
    tracksStock = true,
    lowStockThreshold = lowStockThreshold,
    stockQuantity = stockQuantity,
    lastMovementId = movementId,
)

internal fun InventoryProductDto.toProduct(id: String) = InventoryProduct(
    id = id,
    name = name,
    unitPrice = unitPrice,
    categoryId = categoryId,
    taxId = taxId,
    active = active,
    tracksStock = tracksStock,
    stockQuantity = stockQuantity,
    lowStockThreshold = lowStockThreshold,
)

/** The fields of a product that the stock control writes on their own, inside its transactions. */
internal object ProductStockFields {
    const val TRACKS_STOCK = "tracksStock"
    const val STOCK = "stockQuantity"
    const val LAST_MOVEMENT = "lastMovementId"
}
