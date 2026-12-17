package com.peakdevcol.project.hotelmanagement.data.firebase

import dev.gitlive.firebase.firestore.WriteBatch
import dev.gitlive.firebase.firestore.Transaction
import dev.gitlive.firebase.firestore.FirebaseFirestore
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.CatalogVersionDto
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.FirestoreExceptionCode
import dev.gitlive.firebase.firestore.code
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal val INVENTORY_SERVER_WAIT: Duration = 3.seconds

/**
 * Runs a write to the inventory. Firestore applies it on the device at once, so the lists show
 * it right away, and sends it when there is connection (RNF-04). The wait is only there to hear
 * a rejection from the server, like the one a non-administrator gets from the rules.
 */
internal suspend fun inventoryWrite(serverWait: Duration, write: suspend () -> Unit): Result<Unit> = try {
    withTimeoutOrNull(serverWait) { write() }
    Result.success(Unit)
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    val denied = (e as? FirebaseFirestoreException)?.code == FirestoreExceptionCode.PERMISSION_DENIED
    Result.failure(if (denied) InventoryError.NotAllowed else InventoryError.Unknown)
}

/**
 * Decision 2A of the reads plan: every change of a product, a category or a tax writes the version
 * of the catalog in the same request, so every device reads the catalog again (the rules check it).
 */
internal fun WriteBatch.touchCatalogVersion(firestore: FirebaseFirestore): WriteBatch =
    set(firestore.catalogVersionDocument(), CatalogVersionDto())

internal fun Transaction.touchCatalogVersion(firestore: FirebaseFirestore): Transaction =
    set(firestore.catalogVersionDocument(), CatalogVersionDto())

private fun FirebaseFirestore.catalogVersionDocument() = collection(FirestorePaths.SETTINGS).document(SettingsDocuments.CATALOG_VERSION)
