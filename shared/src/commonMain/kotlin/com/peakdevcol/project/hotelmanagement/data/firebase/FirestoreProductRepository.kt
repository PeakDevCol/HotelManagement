package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.InventoryProductDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.ProductStockFields
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.initialCountDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toCatalogDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toProduct
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toStockStartDto
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.newId
import com.peakdevcol.project.hotelmanagement.domain.repository.ProductRepository
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.FirestoreExceptionCode
import dev.gitlive.firebase.firestore.code
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class FirestoreProductRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = INVENTORY_SERVER_WAIT,
    private val transactionWait: Duration = 15.seconds,
) : ProductRepository {

    private val products get() = firestore.value.collection(FirestorePaths.PRODUCTS)

    // RNF-12: the whole catalog is one small collection, read once and then kept up to date from the cache.
    override fun observeProducts(): Flow<List<InventoryProduct>> =
        products.snapshots.mapInBackground { snapshot -> snapshot.documents.map { it.data<InventoryProductDto>().toProduct(it.id) } }

    // Decision 8A of 2026-12-11: one reading per product that keeps stock, and one per change of its stock.
    override fun observeTrackedProducts(): Flow<List<InventoryProduct>> =
        products.where { ProductStockFields.TRACKS_STOCK equalTo true }.snapshots.mapInBackground { snapshot ->
            snapshot.documents.map { it.data<InventoryProductDto>().toProduct(it.id) }
        }

    // The same query as the products, so Firestore listens to it only once.
    override fun observeIsUpToDate(): Flow<Boolean> =
        products.snapshots(includeMetadataChanges = true).mapInBackground { snapshot -> !snapshot.metadata.isFromCache }

    // Merging leaves the stock and its last movement as the server has them (decision 2A of 2026-12-11).
    override suspend fun save(product: InventoryProduct): Result<Unit> = inventoryWrite(serverWait) {
        firestore.value.batch()
            .set(products.document(product.id), product.toCatalogDto(), merge = true)
            .touchCatalogVersion(firestore.value)
            .commit()
    }

    // RF-INV-05: a transaction cannot run without the server, so a count never lands late on top of
    // the sales made meanwhile. The rules check that the product and its initial count go together.
    override suspend fun startTrackingStock(product: InventoryProduct, countedQuantity: Int, employeeId: String): Result<Unit> = try {
        val movementId = newId()
        withTimeoutOrNull(transactionWait) {
            firestore.value.runTransaction {
                set(products.document(product.id), product.toStockStartDto(movementId), merge = true)
                touchCatalogVersion(firestore.value)
                set(
                    firestore.value.collection(FirestorePaths.STOCK_MOVEMENTS).document(movementId),
                    initialCountDto(product.id, countedQuantity, employeeId),
                )
            }
            Result.success(Unit)
        } ?: Result.failure(InventoryError.NoConnection)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.toInventoryError())
    }

    private fun Exception.toInventoryError(): InventoryError = when ((this as? FirebaseFirestoreException)?.code) {
        FirestoreExceptionCode.UNAVAILABLE, FirestoreExceptionCode.DEADLINE_EXCEEDED -> InventoryError.NoConnection
        FirestoreExceptionCode.PERMISSION_DENIED -> InventoryError.NotAllowed
        else -> InventoryError.Unknown
    }
}
