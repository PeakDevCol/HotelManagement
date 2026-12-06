package com.peakdevcol.project.hotelmanagement.data.firebase.dto

import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoOwner
import dev.gitlive.firebase.firestore.BaseTimestamp
import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable
import kotlin.io.encoding.Base64

internal const val PHOTO_OWNER_TASK = "task"
internal const val PHOTO_OWNER_LOST_ITEM = "lost_item"

/**
 * A photo as it is created at `Photos/{id}` (RF-TAR-07). GitLive does not store bytes, so [data] is
 * the JPEG in Base64, a third larger (V7).
 */
@Serializable
internal data class NewPhotoDto(
    val data: String,
    val sizeBytes: Int,
    val ownerType: String,
    val ownerId: String,
    val createdBy: String,
    val createdAt: BaseTimestamp,
)

@Serializable
internal data class PhotoDto(
    val data: String = "",
    val sizeBytes: Int = 0,
    val ownerType: String = "",
    val ownerId: String = "",
    val createdBy: String = "",
    val createdAt: BaseTimestamp? = null,
    val ownerClosedAt: BaseTimestamp? = null,
)

internal fun Photo.toNewDto() = NewPhotoDto(
    data = Base64.encode(jpeg),
    sizeBytes = sizeBytes,
    ownerType = if (owner == PhotoOwner.LOST_ITEM) PHOTO_OWNER_LOST_ITEM else PHOTO_OWNER_TASK,
    ownerId = ownerId,
    createdBy = createdBy,
    createdAt = Timestamp.ServerTimestamp,
)

/** Null when its data is not Base64, so a damaged photo is never shown. */
internal fun PhotoDto.toPhoto(id: String): Photo? {
    val jpeg = runCatching { Base64.decode(data) }.getOrNull()?.takeIf { it.isNotEmpty() } ?: return null
    return Photo(
        id = id,
        ownerId = ownerId,
        jpeg = jpeg,
        createdBy = createdBy,
        createdAt = (createdAt as? Timestamp)?.toInstant(),
        ownerClosedAt = (ownerClosedAt as? Timestamp)?.toInstant(),
        owner = if (ownerType == PHOTO_OWNER_LOST_ITEM) PhotoOwner.LOST_ITEM else PhotoOwner.TASK,
    )
}
