package com.peakdevcol.project.hotelmanagement.domain.model

import kotlin.time.Instant

/**
 * RF-TAR-07: a compressed photo, stored at `Photos/{id}` apart from what it belongs to, so the lists
 * never read it (V7). [jpeg] is at most the size of the parameter. [ownerClosedAt] is when its task
 * was finished or cancelled; the photo expires the days of the parameter after it (decision 10A of M14).
 */
/** What a photo belongs to: a task (RF-TAR-07) or a forgotten object (RF-LIM-07). */
enum class PhotoOwner {
    TASK,
    LOST_ITEM,
}

data class Photo(
    val id: String,
    val ownerId: String,
    val jpeg: ByteArray,
    val createdBy: String,
    val createdAt: Instant? = null,
    val ownerClosedAt: Instant? = null,
    val owner: PhotoOwner = PhotoOwner.TASK,
) {
    val sizeBytes: Int get() = jpeg.size

    // A photo is its id: comparing the bytes of two photos is never needed and would be slow.
    override fun equals(other: Any?): Boolean = other is Photo && other.id == id && other.ownerClosedAt == ownerClosedAt

    override fun hashCode(): Int = id.hashCode()
}

/** V7: the longest side of a photo once compressed, enough to see a damage on a phone or a computer. */
const val PHOTO_MAX_SIDE_PIXELS = 1_600

/** Why a photo was not added. */
sealed class PhotoError(message: String) : Exception(message) {
    /** The file is not a photo the app can read, or it does not fit even at the lowest quality. */
    data object Unreadable : PhotoError("The photo cannot be read or compressed")
    data object Unknown : PhotoError("Unknown error")
}
