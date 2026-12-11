package com.peakdevcol.project.hotelmanagement.data.firebase.dto

import com.peakdevcol.project.hotelmanagement.domain.model.StockMovement
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovementType
import com.peakdevcol.project.hotelmanagement.domain.model.StockSale
import dev.gitlive.firebase.firestore.BaseTimestamp
import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** A change of stock stored at `StockMovements/{id}` (RF-INV-08 and RF-INV-09). It is never edited. */
@Serializable
internal data class StockMovementDto(
    val productId: String,
    val type: String,
    val quantity: Int,
    val orderId: String? = null,
    val note: String? = null,
    val createdBy: String,
    val createdAt: BaseTimestamp = Timestamp.ServerTimestamp,
)

/** RF-INV-08: one sale per order and product. The rules let it be created only once. */
internal fun saleMovementId(orderId: String, productId: String) = "order_${orderId}_$productId"

internal fun StockSale.toMovementDto(orderId: String, employeeId: String) = StockMovementDto(
    productId = productId,
    type = StockMovementType.SALE.code(),
    quantity = -quantity,
    orderId = orderId,
    createdBy = employeeId,
)

internal fun initialCountDto(productId: String, countedQuantity: Int, employeeId: String) = StockMovementDto(
    productId = productId,
    type = StockMovementType.INITIAL_COUNT.code(),
    quantity = countedQuantity,
    createdBy = employeeId,
)

/** Returns null when the type is not one the app knows. */
internal fun StockMovementDto.toMovement(id: String): StockMovement? {
    val movementType = StockMovementType.entries.firstOrNull { it.code() == type } ?: return null
    return StockMovement(
        id = id,
        productId = productId,
        type = movementType,
        quantity = quantity,
        orderId = orderId,
        note = note,
        createdBy = createdBy,
        createdAt = (createdAt as? Timestamp)?.let { Instant.fromEpochSeconds(it.seconds, it.nanoseconds) },
    )
}

/** The type codes of section 8 of the PRD, which the Firestore rules also check. */
internal fun StockMovementType.code(): String = name.lowercase()

internal fun entryDto(productId: String, quantity: Int, note: String?, employeeId: String) = StockMovementDto(
    productId = productId,
    type = StockMovementType.ENTRY.code(),
    quantity = quantity,
    note = note,
    createdBy = employeeId,
)

internal fun adjustmentDto(productId: String, difference: Int, reason: String, employeeId: String) = StockMovementDto(
    productId = productId,
    type = StockMovementType.ADJUSTMENT.code(),
    quantity = difference,
    note = reason,
    createdBy = employeeId,
)
