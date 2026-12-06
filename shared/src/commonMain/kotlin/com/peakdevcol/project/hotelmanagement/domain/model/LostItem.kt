package com.peakdevcol.project.hotelmanagement.domain.model

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** RF-LIM-07: where a forgotten object is. */
enum class LostItemState {
    STORED,
    RETURNED,
    DISCARDED,
}

/**
 * RF-LIM-07: an object found in a room, stored at `LostItems/{id}`. [storedAt] says where it is kept
 * (decision 3A of the third PR of M15). Once returned or discarded, [closedBy] and [closedAt] say
 * who did it and when, with [returnedTo] and [returnedContact] for a return (4A) and
 * [discardReason] for a discard before its days (5A).
 */
data class LostItem(
    val id: String,
    val description: String,
    val roomId: String,
    val foundBy: String,
    val storedAt: String,
    val state: LostItemState = LostItemState.STORED,
    val foundAt: Instant? = null,
    val photoId: String? = null,
    val closedBy: String? = null,
    val closedAt: Instant? = null,
    val returnedTo: String? = null,
    val returnedContact: String? = null,
    val discardReason: String? = null,
    /** RNF-04: saved on the device and still waiting for the connection. */
    val isPendingToSend: Boolean = false,
)

const val MAX_LOST_ITEM_DESCRIPTION_LENGTH = 200
const val MAX_LOST_ITEM_PLACE_LENGTH = 100
const val MAX_RECEIVER_NAME_LENGTH = 100
const val MAX_RECEIVER_CONTACT_LENGTH = 60

/** Decision 5A of the third PR of M15: once the days of the parameter pass, it can be discarded without a reason. */
fun LostItem.isDueToDiscard(now: Instant, settings: HotelSettings): Boolean =
    state == LostItemState.STORED && foundAt?.let { it + settings.lostItemDays.days <= now } == true

/** A forgotten object of the list, with the number of its room and the names of who found it and who closed it. */
data class LostItemListing(
    val item: LostItem,
    val roomNumber: Int?,
    val foundByName: String?,
    val closedByName: String? = null,
)

/** RF-LIM-07: the objects stored now, live, and the parameters that say when each one can be discarded. */
data class LostItemBoard(
    val stored: List<LostItemListing> = emptyList(),
    val settings: HotelSettings = HotelSettings(),
) {
    /** Decision 3A of the third PR of M15: the place of the object stored last, to suggest it. */
    val lastPlace: String? get() = stored.maxByOrNull { it.item.foundAt ?: Instant.DISTANT_PAST }?.item?.storedAt
}

/** Why a forgotten object was not registered, returned or discarded. */
sealed class LostItemError(message: String) : Exception(message) {
    data object MissingRoom : LostItemError("There is no active room with that number")
    data object BlankDescription : LostItemError("What was found is required")
    data object BlankPlace : LostItemError("Where it is kept is required")
    data object BlankReceiver : LostItemError("Who receives it is required")
    data object BlankReason : LostItemError("A reason is required before its days pass")
    data object Changed : LostItemError("The object changed in the meantime")
    data object NoConnection : LostItemError("This reading needs connection")
    data object NotAllowed : LostItemError("Only reception and the administrators return or discard objects")
    data object NoSession : LostItemError("There is no session")
    data object Unknown : LostItemError("Unknown error")
}
