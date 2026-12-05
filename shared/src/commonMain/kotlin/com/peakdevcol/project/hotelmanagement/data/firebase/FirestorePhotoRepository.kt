package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.PhotoDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toPhoto
import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoError
import com.peakdevcol.project.hotelmanagement.domain.repository.PhotoRepository
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

internal const val PHOTO_OWNER_CLOSED_AT_FIELD = "ownerClosedAt"

internal class FirestorePhotoRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = 15.seconds,
) : PhotoRepository {

    private val photos get() = firestore.value.collection(FirestorePaths.PHOTOS)

    // From the device when it has it: a photo never changes once taken, so the cache is as good as the server.
    override suspend fun photo(photoId: String): Result<Photo?> = guardedPhoto {
        val snapshot = withTimeoutOrNull(serverWait) { photos.document(photoId).get() } ?: return@guardedPhoto Result.failure(PhotoError.Unknown)
        Result.success(if (snapshot.exists) snapshot.data<PhotoDto>(ServerTimestampBehavior.ESTIMATE).toPhoto(snapshot.id) else null)
    }

    // A range on a single field needs no composite index. Only photos of closed tasks have the field.
    override suspend fun deleteClosedBefore(closedBefore: Instant): Result<Int> = guardedPhoto {
        val expired = withTimeoutOrNull(serverWait) {
            photos.where { PHOTO_OWNER_CLOSED_AT_FIELD lessThan Timestamp(closedBefore.epochSeconds, closedBefore.nanosecondsOfSecond) }.get()
        } ?: return@guardedPhoto Result.failure(PhotoError.Unknown)
        if (expired.documents.isEmpty()) return@guardedPhoto Result.success(0)
        val batch = firestore.value.batch()
        expired.documents.forEach { batch.delete(it.reference) }
        withTimeoutOrNull(serverWait) { batch.commit() }
        Result.success(expired.documents.size)
    }

    private inline fun <T> guardedPhoto(block: () -> Result<T>): Result<T> = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(PhotoError.Unknown)
    }
}
