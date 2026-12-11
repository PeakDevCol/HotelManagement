package com.peakdevcol.project.hotelmanagement.domain.model

/** A group of products of the inventory. The administrator defines them and their order (RF-INV-04). */
data class Category(
    val id: String,
    val name: String,
    /** Where the category goes in the lists: the lowest first. */
    val position: Int,
)

/** A product as the inventory keeps it (RF-INV-01). An order copies its name and price when it is added. */
data class InventoryProduct(
    val id: String,
    val name: String,
    val unitPrice: Long,
    val categoryId: String,
    val taxId: String? = null,
    /** RF-INV-03: an inactive product is kept for the history, but cannot be ordered. */
    val active: Boolean = true,
    /** RF-INV-05: only a product counted by units, like a beer, keeps a stock. A dish does not. */
    val tracksStock: Boolean = false,
    /** Whole units, below zero when more was sold than counted (decision 2 of 2026-12-11). */
    val stockQuantity: Int = 0,
    /** RF-INV-10: optional. Without it the product is never low on stock. */
    val lowStockThreshold: Int? = null,
) {
    /** RF-INV-10: shown in red, also without a minimum. */
    val isOutOfStock: Boolean get() = tracksStock && stockQuantity <= 0

    val isLowStock: Boolean get() = tracksStock && lowStockThreshold != null && stockQuantity <= lowStockThreshold

    /** Decision 6A: an inactive product cannot be sold, so it does not ask for more. */
    val needsRestock: Boolean get() = active && isLowStock
}

/** RF-INV-10: the products that need restock, the emptiest first. */
fun Collection<InventoryProduct>.needingRestock(): List<InventoryProduct> =
    filter { it.needsRestock }.sortedWith(compareBy({ it.stockQuantity }, { it.name.lowercase() }))

/** The whole inventory, with the categories in their order. */
data class Inventory(
    val categories: List<Category>,
    val products: List<InventoryProduct>,
    val taxes: List<Tax> = emptyList(),
) {
    fun taxOf(product: InventoryProduct): Tax? = taxes.firstOrNull { it.id == product.taxId }

    /** The rate an order must copy for this product: an inactive tax no longer applies. */
    fun appliedTaxRateOf(product: InventoryProduct): Int = taxOf(product)?.takeIf { it.active }?.rate ?: 0

    fun productsOf(category: Category): List<InventoryProduct> =
        products.filter { it.categoryId == category.id }.sortedBy { it.name.lowercase() }

    /** RF-INV-10: the active products at their minimum or below, the emptiest first. */
    val lowStockProducts: List<InventoryProduct> get() = products.needingRestock()

    /** Products whose category no longer exists. They are still shown, so nothing gets lost from sight. */
    val productsWithoutCategory: List<InventoryProduct>
        get() {
            val categoryIds = categories.map { it.id }.toSet()
            return products.filterNot { it.categoryId in categoryIds }.sortedBy { it.name.lowercase() }
        }
}

/** The products of one category that can be ordered, ready for the product picker. */
data class CatalogGroup(
    /** Null for products whose category no longer exists. */
    val categoryName: String?,
    val products: List<Product>,
    /**
     * RF-INV-08: the stock registered for the products that keep one, by id. It does not subtract
     * what is in orders not paid yet (decision 9 of 2026-12-11), and the order line never stores it.
     */
    val stockByProductId: Map<String, Int> = emptyMap(),
) {
    fun stockOf(product: Product): Int? = stockByProductId[product.id]
}

/** Why a change to the inventory was not saved. */
sealed class InventoryError(message: String) : Exception(message) {
    data object BlankName : InventoryError("The name is required")
    data object InvalidPrice : InventoryError("The price must be greater than zero")
    data object MissingCategory : InventoryError("The product needs a category")
    data object DuplicateCategory : InventoryError("There is already a category with that name")
    data object InvalidTaxRate : InventoryError("The rate must be a percentage above 0 and up to 100")

    /** A category with products is not deleted: its products would be left without group. */
    data object CategoryInUse : InventoryError("The category still has products")
    data object NotFound : InventoryError("It no longer exists")
    data object NotAllowed : InventoryError("Only an administrator changes the inventory")

    /** RF-INV-05: turning the stock control on needs the units there are now. */
    data object MissingStockCount : InventoryError("The stock control needs a count")
    data object InvalidStockQuantity : InventoryError("A quantity of stock is a whole number of units, 0 or more")

    /** RF-INV-09: an adjustment says why the count differs. */
    data object MissingStockReason : InventoryError("An adjustment needs a reason")

    /** RF-INV-09: the product stopped keeping stock while the entry or the adjustment was written. */
    data object NotTrackingStock : InventoryError("The product does not keep stock")

    /** RF-INV-05 and RF-INV-09: a count reads the stock of the server, so it needs connection. */
    data object NoConnection : InventoryError("The server could not be reached")
    data object Unknown : InventoryError("Unknown error")
}
