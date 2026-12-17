package com.peakdevcol.project.hotelmanagement.fakes

import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovement
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovementType
import com.peakdevcol.project.hotelmanagement.domain.repository.StockMovementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

/** Like the transactions of Firestore, it changes the stock of [products] together with its movement. */
class FakeStockMovementRepository(private val products: FakeProductRepository) : StockMovementRepository {
    /** Every movement, the oldest first. */
    val movements = MutableStateFlow<List<StockMovement>>(emptyList())
    var writeFailure: InventoryError? = null
    var readFailure: InventoryError? = null

    /** The movements each older page was read after. */
    val olderPageReads = mutableListOf<String>()

    /** The limit of the last listening to the history. */
    var lastLimit: Int? = null
    private var nextSecond = 1_765_000_000L

    override fun observeMovements(productId: String, limit: Int): Flow<List<StockMovement>> {
        lastLimit = limit
        return movements.map { all -> all.filter { it.productId == productId }.reversed().take(limit) }
    }

    override suspend fun movementsBefore(productId: String, before: StockMovement, limit: Int): Result<List<StockMovement>> {
        readFailure?.let { return Result.failure(it) }
        olderPageReads += before.id
        val newestFirst = movements.value.filter { it.productId == productId }.reversed()
        return Result.success(newestFirst.drop(newestFirst.indexOfFirst { it.id == before.id } + 1).take(limit))
    }

    override suspend fun registerEntry(productId: String, quantity: Int, note: String?, employeeId: String): Result<Unit> =
        changeStock(productId) { stock -> stock + quantity }
            .map { record(productId, StockMovementType.ENTRY, quantity, note, employeeId) }

    override suspend fun adjustByCount(productId: String, countedQuantity: Int, reason: String, employeeId: String): Result<Unit> =
        changeStock(productId) { countedQuantity }
            .map { stockBefore -> record(productId, StockMovementType.ADJUSTMENT, countedQuantity - stockBefore, reason, employeeId) }

    fun record(productId: String, type: StockMovementType, quantity: Int, note: String? = null, employeeId: String = "admin", orderId: String? = null) {
        val id = "m${movements.value.size + 1}"
        movements.value += StockMovement(
            id = id,
            productId = productId,
            type = type,
            quantity = quantity,
            orderId = orderId,
            note = note,
            createdBy = employeeId,
            createdAt = Instant.fromEpochSeconds(nextSecond++),
        )
    }

    /** Returns the stock before the change. */
    private fun changeStock(productId: String, stockAfter: (Int) -> Int): Result<Int> {
        writeFailure?.let { return Result.failure(it) }
        if (!products.isUpToDate.value) return Result.failure(InventoryError.NoConnection)
        val product = products.products.value.firstOrNull { it.id == productId } ?: return Result.failure(InventoryError.NotFound)
        if (!product.tracksStock) return Result.failure(InventoryError.NotTrackingStock)
        products.products.value = products.products.value.map { if (it.id == productId) it.copy(stockQuantity = stockAfter(it.stockQuantity)) else it }
        return Result.success(product.stockQuantity)
    }
}
