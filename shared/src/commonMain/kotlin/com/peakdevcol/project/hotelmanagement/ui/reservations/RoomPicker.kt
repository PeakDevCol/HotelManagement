package com.peakdevcol.project.hotelmanagement.ui.reservations

import com.peakdevcol.project.hotelmanagement.domain.model.AvailableRoom
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_ROOM_NUMBER
import com.peakdevcol.project.hotelmanagement.domain.model.RoomType

/**
 * RF-RES-03: the room selector while it is open, so the form keeps one line for the room however
 * many the hotel has. The rooms are those the screen already found; the selector only narrows them.
 */
data class RoomPicker(
    /** The beginning of a room number. */
    val query: String = "",
    /** The type chosen, or null for every type. */
    val typeId: String? = null,
) {
    /** The rooms of the chosen type whose number begins with what was typed, by number. */
    fun narrow(rooms: List<AvailableRoom>): List<AvailableRoom> =
        rooms.filter { (typeId == null || it.type.id == typeId) && it.room.number.toString().startsWith(query) }
}

sealed interface RoomPickerIntent {
    data object Open : RoomPickerIntent
    data class QueryChange(val text: String) : RoomPickerIntent
    data class TypeSelect(val typeId: String?) : RoomPickerIntent
    data object Dismiss : RoomPickerIntent
}

/** The selector after [intent], or null once it is closed. A number is only digits. */
fun RoomPicker?.reduce(intent: RoomPickerIntent): RoomPicker? = when (intent) {
    RoomPickerIntent.Open -> RoomPicker()
    RoomPickerIntent.Dismiss -> null
    is RoomPickerIntent.QueryChange -> this?.copy(query = intent.text.filter(Char::isDigit).take(MAX_ROOM_NUMBER.toString().length))
    is RoomPickerIntent.TypeSelect -> this?.copy(typeId = intent.typeId)
}

/** A type of room with how many of [rooms] are of it. */
data class RoomTypeCount(val type: RoomType, val count: Int)

/** The types of these rooms, by name, each with its count. */
fun List<AvailableRoom>.typeCounts(): List<RoomTypeCount> =
    groupBy { it.type.id }.values
        .map { rooms -> RoomTypeCount(rooms.first().type, rooms.size) }
        .sortedBy { it.type.name.lowercase() }
