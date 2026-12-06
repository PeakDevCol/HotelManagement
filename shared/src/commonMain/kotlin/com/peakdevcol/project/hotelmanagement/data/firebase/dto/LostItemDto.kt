package com.peakdevcol.project.hotelmanagement.data.firebase.dto

import com.peakdevcol.project.hotelmanagement.domain.model.LostItem
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemState
import dev.gitlive.firebase.firestore.BaseTimestamp
import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable

/** A forgotten object as it is registered at `LostItems/{id}` (RF-LIM-07): only what the rules let a new one carry. */
@Serializable
internal data class NewLostItemDto(
    val description: String,
    val roomId: String,
    val foundBy: String,
    val foundAt: BaseTimestamp,
    val storedAt: String,
    val state: String,
    val photoId: String? = null,
)

@Serializable
internal data class LostItemDto(
    val description: String = "",
    val roomId: String = "",
    val foundBy: String = "",
    val foundAt: BaseTimestamp? = null,
    val storedAt: String = "",
    val state: String = "",
    val photoId: String? = null,
    val closedBy: String? = null,
    val closedAt: BaseTimestamp? = null,
    val returnedTo: String? = null,
    val returnedContact: String? = null,
    val discardReason: String? = null,
)

internal fun LostItem.toNewDto() = NewLostItemDto(
    description = description,
    roomId = roomId,
    foundBy = foundBy,
    foundAt = Timestamp.ServerTimestamp,
    storedAt = storedAt,
    state = state.code(),
    photoId = photoId,
)

/** Null when its state is unknown, so the list never shows an object the app cannot handle. */
internal fun LostItemDto.toLostItem(id: String, isPendingToSend: Boolean = false): LostItem? = LostItem(
    id = id,
    description = description,
    roomId = roomId,
    foundBy = foundBy,
    storedAt = storedAt,
    state = LostItemState.entries.firstOrNull { it.code() == state } ?: return null,
    foundAt = (foundAt as? Timestamp)?.toInstant(),
    photoId = photoId,
    closedBy = closedBy,
    closedAt = (closedAt as? Timestamp)?.toInstant(),
    returnedTo = returnedTo,
    returnedContact = returnedContact,
    discardReason = discardReason,
    isPendingToSend = isPendingToSend,
)

internal fun LostItemState.code(): String = when (this) {
    LostItemState.STORED -> "stored"
    LostItemState.RETURNED -> "returned"
    LostItemState.DISCARDED -> "discarded"
}
