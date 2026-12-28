package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.InventoryProductDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.ProductStockFields
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.StockMovementDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.adjustmentDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.entryDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toMovement
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovement
import com.peakdevcol.project.hotelmanagement.domain.model.newId
import com.peakdevcol.project.hotelmanagement.domain.repository.StockMovementRepository
import dev.gitlive.firebase.firestore.Direction
import dev.gitlive.firebase.firestore.FieldPath
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.FirestoreExceptionCode
import dev.gitlive.firebase.firestore.QuerySnapshot
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import dev.gitlive.firebase.firestore.Source
import dev.gitlive.firebase.firestore.Timestamp
import dev.gitlive.firebase.firestore.Transaction
import dev.gitlive.firebase.firestore.code
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class FirestoreStockMovementRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val transactionWait: Duration = 15.seconds,
) : StockMovementRepository {

    private val movements get() = firestore.value.collection(FirestorePaths.STOCK_MOVEMENTS)

    // RNF-13: only the movements shown, with the index productId + createdAt descending.
    override fun observeMovements(productId: String, limit: Int): Flow<List<StockMovement>> =
        newestFirst(productId).limit(limit).snapshots.mapInBackground { it.toMovements() }

    // Decision 6A of the reads plan: the older pages are read once, after the oldest movement shown.
    override suspend fun movementsBefore(productId: String, before: StockMovement, limit: Int): Result<List<StockMovement>> = try {
        val createdAt = before.createdAt ?: return Result.failure(InventoryError.Unknown)
        withTimeoutOrNull(transactionWait) {
            newestFirst(productId).startAfter(Timestamp(createdAt.epochSeconds, createdAt.nanosecondsOfSecond), before.id).limit(limit).get(Source.SERVER)
        }
            ?.let { Result.success(convertInBackground { it.toMovements() }) }
            ?: Result.failure(InventoryError.NoConnection)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(InventoryError.Unknown)
    }

    // By the id too, so two movements of the same moment never hide each other between pages. The
    // same index: Firestore adds the id to it.
    private fun newestFirst(productId: String) =
        movements.where { PRODUCT_FIELD equalTo productId }
            .orderBy(CREATED_AT_FIELD, Direction.DESCENDING)
            .orderBy(FieldPath.documentId, Direction.DESCENDING)

    private fun QuerySnapshot.toMovements(): List<StockMovement> =
        documents.mapNotNull { it.data<StockMovementDto>(ServerTimestampBehavior.ESTIMATE).toMovement(it.id) }

    override suspend fun registerEntry(productId: String, quantity: Int, note: String?, employeeId: String): Result<Unit> =
        changeStock(productId) { stockBefore, movementId ->
            StockChange(stockAfter = stockBefore + quantity, movement = entryDto(productId, quantity, note, employeeId), movementId = movementId)
        }

    override suspend fun adjustByCount(productId: String, countedQuantity: Int, reason: String, employeeId: String): Result<Unit> =
        changeStock(productId) { stockBefore, movementId ->
            StockChange(
                stockAfter = countedQuantity,
                movement = adjustmentDto(productId, countedQuantity - stockBefore, reason, employeeId),
                movementId = movementId,
            )
        }

    private class StockChange(val stockAfter: Int, val movement: StockMovementDto, val movementId: String)

    // A transaction reads the stock of the server, so an entry or a count never lands on top of the
    // sales it did not see, and it needs connection (RF-INV-09). The stock is written as the exact
    // value, never incremented (V6), and the rules match it with its movement.
    private suspend fun changeStock(productId: String, change: (stockBefore: Int, movementId: String) -> StockChange): Result<Unit> = try {
        withTimeoutOrNull(transactionWait) {
            firestore.value.runTransaction { changeStockIn(this, productId, change) }
        } ?: Result.failure(InventoryError.NoConnection)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.toInventoryError())
    }

    private suspend fun changeStockIn(transaction: Transaction, productId: String, change: (Int, String) -> StockChange): Result<Unit> {
        val productReference = firestore.value.collection(FirestorePaths.PRODUCTS).document(productId)
        val snapshot = transaction.get(productReference)
        if (!snapshot.exists) return Result.failure(InventoryError.NotFound)
        val product = snapshot.data<InventoryProductDto>()
        if (!product.tracksStock) return Result.failure(InventoryError.NotTrackingStock)

        val stockChange = change(product.stockQuantity, newId())
        transaction.update(productReference, ProductStockFields.STOCK to stockChange.stockAfter, ProductStockFields.LAST_MOVEMENT to stockChange.movementId)
        transaction.set(movements.document(stockChange.movementId), stockChange.movement)
        return Result.success(Unit)
    }

    private fun Exception.toInventoryError(): InventoryError = when ((this as? FirebaseFirestoreException)?.code) {
        FirestoreExceptionCode.UNAVAILABLE, FirestoreExceptionCode.DEADLINE_EXCEEDED -> InventoryError.NoConnection
        FirestoreExceptionCode.PERMISSION_DENIED -> InventoryError.NotAllowed
        else -> InventoryError.Unknown
    }

    private companion object {
        const val PRODUCT_FIELD = "productId"
        const val CREATED_AT_FIELD = "createdAt"
    }
}
