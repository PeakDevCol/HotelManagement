package com.peakdevcol.project.hotelmanagement.domain.repository

import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import kotlin.time.Instant

/**
 * RF-TAR-07: the photos at `Photos`. They are written together with the change of their task
 * (TaskProgressRepository and RoomTaskRepository), so here they are only read and cleaned up.
 */
interface PhotoRepository {
    /** One photo, read when its detail opens (V7, decision 4A of the fourth PR of M14). Null if it is gone. */
    suspend fun photo(photoId: String): Result<Photo?>

    /** Decision 10A of M14: deletes the photos whose task closed before [closedBefore], and says how many. */
    suspend fun deleteClosedBefore(closedBefore: Instant): Result<Int>
}

/**
 * V7: makes a photo fit in [maxBytes]: its longest side down to 1,600 pixels and a lower JPEG quality
 * until it fits. Each system does it with what it brings, without libraries (decision 9A of M14).
 */
interface PhotoCompressor {
    suspend fun compress(image: ByteArray, maxBytes: Int): Result<ByteArray>
}
