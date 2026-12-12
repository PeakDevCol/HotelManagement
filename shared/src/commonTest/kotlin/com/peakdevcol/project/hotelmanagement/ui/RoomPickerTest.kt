package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.domain.model.AvailableRoom
import com.peakdevcol.project.hotelmanagement.domain.model.RoomType
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.roomType
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomOption
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPicker
import com.peakdevcol.project.hotelmanagement.ui.reservations.toOption
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPickerIntent
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomTypeCount
import com.peakdevcol.project.hotelmanagement.ui.reservations.reduce
import com.peakdevcol.project.hotelmanagement.ui.reservations.typeCounts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * RF-RES-03: the room selector narrows the rooms already found by number and by type. RF-ORD-03:
 * reception and the administrators also find the room of an order by its guest.
 */
class RoomPickerTest {
    private val double = roomType("double", "Doble")
    private val suite = roomType("suite", "Suite", capacity = 4)
    private val rooms = listOf(available(101, suite), available(120, double), available(204, double), available(1201, double))
    private val occupied = listOf(
        RoomOption("r-101", 101, "suite", "Suite", guestName = "José Martínez"),
        RoomOption("r-204", 204, "double", "Doble", guestName = "Ana Rojas"),
        RoomOption("r-305", 305, "double", "Doble"),
    )

    private fun available(number: Int, type: RoomType) =
        AvailableRoom(room("r-$number", number, roomTypeId = type.id), type, nightlyRate = type.baseRate, taxRate = 0).toOption()

    private fun List<RoomOption>.numbers() = map { it.number }

    @Test
    fun everyRoomShowsUntilSomethingIsChosen() {
        assertEquals(listOf(101, 120, 204, 1201), RoomPicker().narrow(rooms).numbers())
    }

    @Test
    fun theNumberIsSearchedFromItsBeginning() {
        assertEquals(listOf(120, 1201), RoomPicker(query = "12").narrow(rooms).numbers())
        assertEquals(emptyList(), RoomPicker(query = "01").narrow(rooms).numbers(), "the 101 does not begin with 01")
    }

    @Test
    fun aTypeNarrowsTheRoomsAndTheSearchWithinIt() {
        assertEquals(listOf(101), RoomPicker(typeId = "suite").narrow(rooms).numbers())
        assertEquals(listOf(204), RoomPicker(query = "2", typeId = "double").narrow(rooms).numbers())
    }

    @Test
    fun theSearchKeepsOnlyTheDigitsOfARoomNumber() {
        assertEquals("1204", RoomPicker().reduce(RoomPickerIntent.QueryChange("hab. 12-04"))?.query)
        assertEquals("1234", RoomPicker().reduce(RoomPickerIntent.QueryChange("123456"))?.query, "no room passes 9.999")
    }

    @Test
    fun openingStartsCleanAndClosingForgetsTheSearch() {
        val narrowed = RoomPicker(query = "12", typeId = "double")

        assertEquals(RoomPicker(), narrowed.reduce(RoomPickerIntent.Open))
        assertNull(narrowed.reduce(RoomPickerIntent.Dismiss))
        assertNull(null.reduce(RoomPickerIntent.QueryChange("12")), "a closed selector takes no search")
    }

    @Test
    fun theTypesComeByNameWithHowManyRoomsEachHas() {
        assertEquals(listOf(RoomTypeCount("double", "Doble", 3), RoomTypeCount("suite", "Suite", 1)), rooms.typeCounts())
    }

    @Test
    fun aRoomIsFoundByItsGuestWithoutCaringForAccentsOrCase() {
        val byGuest = RoomPicker(byGuest = true)

        assertEquals(listOf(101), byGuest.copy(query = "jose").narrow(occupied).numbers())
        assertEquals(listOf(204), byGuest.copy(query = "ROJAS ").narrow(occupied).numbers())
        assertEquals(listOf(204), byGuest.copy(query = "20").narrow(occupied).numbers(), "the number still counts")
    }

    @Test
    fun withoutGuestsTheNameIsNeitherTypedNorSearched() {
        assertEquals("", RoomPicker().reduce(RoomPickerIntent.QueryChange("Ana"))?.query)
        assertEquals("Ana R", RoomPicker(byGuest = true).reduce(RoomPickerIntent.QueryChange("Ana R"))?.query)
        assertEquals(emptyList(), RoomPicker(query = "ana").narrow(occupied).numbers())
    }
}
