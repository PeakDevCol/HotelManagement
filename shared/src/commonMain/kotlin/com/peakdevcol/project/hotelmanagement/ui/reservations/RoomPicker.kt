package com.peakdevcol.project.hotelmanagement.ui.reservations

import com.peakdevcol.project.hotelmanagement.domain.model.AvailableRoom
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_ROOM_NUMBER
import com.peakdevcol.project.hotelmanagement.domain.model.RoomChoice
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.searchable
import com.peakdevcol.project.hotelmanagement.domain.model.status

/** A room the selector offers: its number and type, and what the screen adds about it. */
data class RoomOption(
    val roomId: String,
    val number: Int,
    val typeId: String,
    val typeName: String,
    /** RF-RES-03: the rate of a night, when the room is being reserved. */
    val nightlyRate: Long? = null,
    val status: RoomStatus? = null,
    /** RNF-14: the guest in the room, only for reception and the administrators. */
    val guestName: String? = null,
)

fun AvailableRoom.toOption(): RoomOption =
    RoomOption(roomId = room.id, number = room.number, typeId = type.id, typeName = type.name, nightlyRate = nightlyRate, status = room.status)

/** RF-ORD-03 and RF-MAN-01: a room of the hotel to send an order to or to report, with its guest when there is one. */
fun RoomChoice.toOption(withStatus: Boolean = false): RoomOption = RoomOption(
    roomId = room.id,
    number = room.number,
    typeId = room.roomTypeId,
    typeName = type?.name.orEmpty(),
    status = room.status.takeIf { withStatus },
    guestName = guestName,
)

/**
 * RF-RES-03: the room selector while it is open, so the form keeps one line for the room however
 * many the hotel has. The rooms are those the screen already found; the selector only narrows them.
 */
data class RoomPicker(
    /** The beginning of a room number or, [byGuest], part of the name of the guest in it. */
    val query: String = "",
    /** The type chosen, or null for every type. */
    val typeId: String? = null,
    /** RF-ORD-03 with RNF-14: reception and the administrators also find a room by its guest. */
    val byGuest: Boolean = false,
) {
    /** The rooms of the chosen type that match what was typed, in the order given. */
    fun narrow(rooms: List<RoomOption>): List<RoomOption> {
        val typed = query.trim()
        return rooms.filter { (typeId == null || it.typeId == typeId) && it.matches(typed) }
    }

    private fun RoomOption.matches(typed: String): Boolean =
        number.toString().startsWith(typed) || (byGuest && typed.isNotEmpty() && guestName?.searchable()?.contains(typed.searchable()) == true)
}

sealed interface RoomPickerIntent {
    data object Open : RoomPickerIntent
    data class QueryChange(val text: String) : RoomPickerIntent
    data class TypeSelect(val typeId: String?) : RoomPickerIntent
    data object Dismiss : RoomPickerIntent
}

/** The selector after [intent], or null once it is closed. A number is only digits; a name, a few words. */
fun RoomPicker?.reduce(intent: RoomPickerIntent): RoomPicker? = when (intent) {
    RoomPickerIntent.Open -> RoomPicker()
    RoomPickerIntent.Dismiss -> null
    is RoomPickerIntent.QueryChange -> this?.copy(query = if (byGuest) intent.text.take(MAX_GUEST_QUERY_LENGTH) else intent.text.filter(Char::isDigit).take(MAX_ROOM_NUMBER.toString().length))
    is RoomPickerIntent.TypeSelect -> this?.copy(typeId = intent.typeId)
}

/** A type of room with how many of the rooms are of it. */
data class RoomTypeCount(val typeId: String, val typeName: String, val count: Int)

/** The types of these rooms, by name, each with its count. */
fun List<RoomOption>.typeCounts(): List<RoomTypeCount> =
    groupBy { it.typeId }.values
        .map { rooms -> RoomTypeCount(rooms.first().typeId, rooms.first().typeName, rooms.size) }
        .sortedBy { it.typeName.lowercase() }

private const val MAX_GUEST_QUERY_LENGTH = 40
