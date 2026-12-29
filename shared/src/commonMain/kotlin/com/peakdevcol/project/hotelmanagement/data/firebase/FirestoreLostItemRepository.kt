package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.LostItemDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toLostItem
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewDto
import com.peakdevcol.project.hotelmanagement.domain.model.LostItem
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemError
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemState
import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import com.peakdevcol.project.hotelmanagement.domain.repository.LostItemRepository
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.FirestoreExceptionCode
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import dev.gitlive.firebase.firestore.Source
import dev.gitlive.firebase.firestore.Timestamp
import dev.gitlive.firebase.firestore.code
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** RF-LIM-07: the forgotten objects. Registering, returning and discarding work without connection (RNF-04). */
internal class FirestoreLostItemRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = 3.seconds,
    private val readWait: Duration = 15.seconds,
) : LostItemRepository {

    private val items get() = firestore.value.collection(FirestorePaths.LOST_ITEMS)
    private val photos get() = firestore.value.collection(FirestorePaths.PHOTOS)

    // RNF-12: the returned and discarded ones leave the query by themselves.
    override fun observeStored(): Flow<List<LostItem>> =
        items
            .where { STATE_FIELD equalTo LostItemState.STORED.code() }
            .snapshots(includeMetadataChanges = true)
            .mapInBackground { snapshot -> snapshot.documents.mapNotNull { it.toLostItem() } }

    // A range on a single field needs no composite index.
    override suspend fun closedBetween(from: Instant, until: Instant): Result<List<LostItem>> = guardedLostItem {
        withTimeoutOrNull(readWait) {
            items.where { all(CLOSED_AT_FIELD greaterThanOrEqualTo from.toTimestamp(), CLOSED_AT_FIELD lessThan until.toTimestamp()) }.get(Source.SERVER)
        }
            ?.let { snapshot -> Result.success(convertInBackground { snapshot.documents.mapNotNull { it.toLostItem() } }) }
            ?: Result.failure(LostItemError.NoConnection)
    }

    // RF-TAR-07: the photo travels with its object, also without connection.
    override suspend fun register(item: LostItem, photo: Photo?): Result<Unit> = offlineWrite {
        val batch = firestore.value.batch()
        photo?.let { batch.set(photos.document(it.id), it.toNewDto()) }
        batch.set(items.document(item.id), item.toNewDto())
        batch.commit()
    }

    // The days of its photo start counting when the object leaves (decision 10A of M14).
    override suspend fun close(item: LostItem, closed: LostItem): Result<Unit> = offlineWrite {
        val batch = firestore.value.batch()
        val fields = listOfNotNull<Pair<String, Any?>>(
            STATE_FIELD to closed.state.code(),
            "closedBy" to closed.closedBy,
            CLOSED_AT_FIELD to FieldValue.serverTimestamp,
            ("returnedTo" to closed.returnedTo).takeIf { closed.state == LostItemState.RETURNED },
            ("returnedContact" to closed.returnedContact).takeIf { closed.state == LostItemState.RETURNED },
            ("discardReason" to closed.discardReason).takeIf { closed.state == LostItemState.DISCARDED },
        )
        batch.update(items.document(item.id), *fields.toTypedArray())
        item.photoId?.let { batch.update(photos.document(it), PHOTO_OWNER_CLOSED_AT_FIELD to FieldValue.serverTimestamp) }
        batch.commit()
    }

    // Saved on the device at once; the wait only hears a rejection, like an object closed meanwhile.
    private suspend fun offlineWrite(write: suspend () -> Unit): Result<Unit> = try {
        withTimeoutOrNull(serverWait) { write() }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(if ((e as? FirebaseFirestoreException)?.code == FirestoreExceptionCode.PERMISSION_DENIED) LostItemError.Changed else LostItemError.Unknown)
    }

    private inline fun <T> guardedLostItem(block: () -> Result<T>): Result<T> = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(LostItemError.Unknown)
    }

    private fun DocumentSnapshot.toLostItem(): LostItem? =
        data<LostItemDto>(ServerTimestampBehavior.ESTIMATE).toLostItem(id, isPendingToSend = metadata.hasPendingWrites)

    private fun Instant.toTimestamp() = Timestamp(epochSeconds, nanosecondsOfSecond)

    private companion object {
        const val STATE_FIELD = "state"
        const val CLOSED_AT_FIELD = "closedAt"
    }
}
