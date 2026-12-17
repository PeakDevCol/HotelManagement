package com.peakdevcol.project.hotelmanagement.domain.repository

import com.peakdevcol.project.hotelmanagement.domain.model.StockMovement
import kotlinx.coroutines.flow.Flow

/** RF-INV-09: the history of the stock of each product, and the changes only an administrator makes. */
interface StockMovementRepository {
    /** The last [limit] movements of the product, the most recent first, and their changes. */
    fun observeMovements(productId: String, limit: Int): Flow<List<StockMovement>>

    /** Up to [limit] movements of the product older than [before], the most recent first, read once from the server. */
    suspend fun movementsBefore(productId: String, before: StockMovement, limit: Int): Result<List<StockMovement>>

    /** Adds [quantity] units that came in. It reads the stock of the server, so it needs connection. */
    suspend fun registerEntry(productId: String, quantity: Int, note: String?, employeeId: String): Result<Unit>

    /**
     * Leaves the stock at [countedQuantity] and records the difference with its [reason]. It reads
     * the stock of the server, so it needs connection.
     */
    suspend fun adjustByCount(productId: String, countedQuantity: Int, reason: String, employeeId: String): Result<Unit>
}
