package com.peakdevcol.project.hotelmanagement.domain.model

import kotlin.time.Instant

/** Why the stock of a product changed (RF-INV-08 and RF-INV-09). */
enum class StockMovementType {
    /** The count taken when the stock control is turned on. Its quantity is the count itself. */
    INITIAL_COUNT,

    /** The units of a paid order, below zero. */
    SALE,

    /** Goods that came in. */
    ENTRY,

    /** The difference a physical count found, with its reason. */
    ADJUSTMENT,
}

/** One change of the stock of a product. It is never edited nor deleted (RNF-11). */
data class StockMovement(
    val id: String,
    val productId: String,
    val type: StockMovementType,
    /** Whole units with their sign. */
    val quantity: Int,
    /** The order of a sale. */
    val orderId: String? = null,
    val note: String? = null,
    val createdBy: String,
    /** Null while the server has not written it. */
    val createdAt: Instant? = null,
)

/** RF-INV-08: what the payment of an order takes from the stock of one product. */
data class StockSale(
    val productId: String,
    /** The units sold, summed over the lines of the order. */
    val quantity: Int,
    val stockBefore: Int,
) {
    val stockAfter: Int get() = stockBefore - quantity
}

/**
 * RF-INV-08: the sales the payment of an order leaves, one per product that keeps a stock, with
 * its lines summed. Whether a product keeps a stock is decided by [products] as they are when the
 * order is paid, so a dish or a product whose control was turned off takes nothing. The stock may
 * go below zero: charging is never blocked by the stock (decision 2 of 2026-12-11).
 */
fun stockSalesOf(lines: List<Product>, products: Collection<InventoryProduct>): List<StockSale> {
    val tracked = products.filter { it.tracksStock }.associateBy { it.id }
    return lines.groupBy { it.id }
        .mapNotNull { (productId, linesOfProduct) ->
            val product = tracked[productId] ?: return@mapNotNull null
            StockSale(productId = productId, quantity = linesOfProduct.sumOf { it.quantity }, stockBefore = product.stockQuantity)
        }
        .filter { it.quantity > 0 }
}

/** RF-INV-09: a movement of the history, with the name of who made it. */
data class StockMovementEntry(
    val movement: StockMovement,
    /** Null when the employee is no longer in the list of profiles. */
    val employeeName: String?,
)

/** RF-INV-09: the last movements of a product, the most recent first. */
data class StockHistory(
    val entries: List<StockMovementEntry>,
    /** Whether there are older movements than the ones in [entries]. */
    val hasMore: Boolean,
) {
    /**
     * Decision 6A of the reads plan: these entries together with [read], which win when they repeat
     * one. Movements are never deleted, so one that leaves the live page stays shown.
     */
    fun including(read: List<StockMovementEntry>, hasMore: Boolean): StockHistory =
        StockHistory(entries = (read + entries).distinctBy { it.movement.id }.sortedWith(newestFirst), hasMore = hasMore)

    private companion object {
        // A movement the server has not dated yet is the newest one.
        val newestFirst = compareByDescending<StockMovementEntry> { it.movement.createdAt ?: Instant.DISTANT_FUTURE }
            .thenByDescending { it.movement.id }
    }
}
