package com.peakdevcol.project.hotelmanagement.data.firebase.dto

import com.peakdevcol.project.hotelmanagement.domain.model.BlockDays
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.RoomNight
import dev.gitlive.firebase.firestore.BaseTimestamp
import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable

/** A block as it is created at `RoomBlocks/{id}` (RF-MAN-03): only what the rules let it carry. */
@Serializable
internal data class NewRoomBlockDto(
    val roomId: String,
    val from: String,
    /** Item 8 of the review of 2026-12-21: null for a block with no end date. */
    val until: String?,
    val reason: String,
    val taskId: String,
    val createdBy: String,
    val createdAt: BaseTimestamp,
    val active: Boolean,
)

/** A block stored at `RoomBlocks/{id}`. The days are of Colombia, written as `2026-12-03`. */
@Serializable
internal data class RoomBlockDto(
    val roomId: String = "",
    val from: String = "",
    val until: String? = null,
    val reason: String = "",
    val taskId: String = "",
    val createdBy: String = "",
    val createdAt: BaseTimestamp? = null,
    val active: Boolean = false,
)

/** A night held by a block at `RoomNights/{roomId}_{date}`: no reservation and no arrival. */
@Serializable
internal data class BlockNightDto(
    val roomId: String,
    val date: String,
    val blockId: String,
)

internal fun RoomBlock.toNewDto() = NewRoomBlockDto(
    roomId = roomId,
    from = days.from.isoText,
    until = days.until?.isoText,
    reason = reason,
    taskId = taskId,
    createdBy = createdBy,
    createdAt = Timestamp.ServerTimestamp,
    active = true,
)

/** Null when its days cannot be read, so the board and the calendar never show a block they cannot place. */
internal fun RoomBlockDto.toRoomBlock(id: String): RoomBlock? {
    val first = CalendarDate.parse(from) ?: return null
    val last = until?.let { CalendarDate.parse(it) ?: return null }
    return RoomBlock(
        id = id,
        roomId = roomId,
        days = BlockDays(first, last),
        reason = reason,
        taskId = taskId,
        createdBy = createdBy,
        createdAt = (createdAt as? Timestamp)?.toInstant(),
        active = active,
    )
}

internal fun RoomNight.toBlockNightDto() = BlockNightDto(roomId = roomId, date = date.isoText, blockId = blockId.orEmpty())
