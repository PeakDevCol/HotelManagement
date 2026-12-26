package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyCalendar
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyPeriod
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyRoom
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancySpan
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveOccupancyUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.day
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.roomType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomBlockRepository
import kotlin.test.Test
import kotlin.test.assertEquals

/** RF-RES-04, with decision 2A of the third PR of M11 and decision 4A. */
class OccupancyTest {
    private val twoWeeks = OccupancyPeriod.from(day("2026-11-22"))

    @Test
    fun twoWeeksGoFourteenDaysAtATime() {
        assertEquals(day("2026-12-05"), twoWeeks.lastDay)
        assertEquals(14, twoWeeks.days.size)
        assertEquals(day("2026-12-06"), twoWeeks.next().firstDay)
        assertEquals(day("2026-11-08"), twoWeeks.previous().firstDay)
    }

    @Test
    fun aMonthIsTheWholeCalendarMonth() {
        val february = OccupancyPeriod.from(day("2027-02-14"), OccupancySpan.MONTH)

        assertEquals(day("2027-02-01"), february.firstDay)
        assertEquals(day("2027-02-28"), february.lastDay)
        assertEquals(day("2027-03-01"), february.next().firstDay)
        assertEquals(day("2027-01-01"), february.previous().firstDay)
    }

    @Test
    fun changingTheSpanKeepsTheMomentInSight() {
        val today = day("2026-11-22")

        assertEquals(OccupancyPeriod(OccupancySpan.MONTH, day("2026-11-01")), twoWeeks.inSpan(OccupancySpan.MONTH, today))
        assertEquals(twoWeeks, twoWeeks.inSpan(OccupancySpan.MONTH, today).inSpan(OccupancySpan.TWO_WEEKS, today), "today is in that month")
        assertEquals(
            OccupancyPeriod(OccupancySpan.TWO_WEEKS, day("2027-01-01")),
            OccupancyPeriod(OccupancySpan.MONTH, day("2027-01-01")).inSpan(OccupancySpan.TWO_WEEKS, today),
        )
    }

    @Test
    fun theCalendarHasTheRoomsByFloorWithTheStaysThatTouchThePeriod() = runTest {
        val rooms = FakeRoomRepository(room("r-204", 204), room("r-101", 101), room("r-305", 305).copy(active = false), room("r-306", 306).copy(active = false))
        val reservations = FakeReservationRepository(
            // Arrived 20 days before the period and still holds its first nights.
            reservation("long", roomId = "r-204", checkIn = "2026-11-02", checkOut = "2026-11-25", roomNumber = 204),
            reservation("later", roomId = "r-204", checkIn = "2026-11-28", checkOut = "2026-11-30", roomNumber = 204),
            reservation("before", roomId = "r-101", checkIn = "2026-11-10", checkOut = "2026-11-22", roomNumber = 101),
            reservation("after", roomId = "r-101", checkIn = "2026-12-06", checkOut = "2026-12-08", roomNumber = 101),
            reservation("cancelled", roomId = "r-101", checkIn = "2026-11-23", checkOut = "2026-11-24", roomNumber = 101).copy(state = ReservationState.CANCELLED),
            reservation("in-house", roomId = "r-305", checkIn = "2026-11-21", checkOut = "2026-11-23", roomNumber = 305).copy(state = ReservationState.CHECKED_IN),
        )

        val calendar = ObserveOccupancyUseCase(reservations, rooms, FakeRoomTypeRepository(roomType("double", "Doble")), FakeRoomBlockRepository())(twoWeeks, today = day("2026-12-20")).first()

        assertEquals(listOf(101, 204, 305), calendar.rooms.map { it.room.number }, "an inactive room shows only while a stay holds it")
        assertEquals(listOf("long", "later"), calendar.rooms.first { it.room.number == 204 }.reservations.map { it.id })
        assertEquals(emptyList(), calendar.rooms.first { it.room.number == 101 }.reservations, "it left the morning the period starts")
        assertEquals("Doble", calendar.rooms.first().typeName)
    }

    // ---- Redesign of 2026-12-26: the calendar is always in sight on wide windows

    private val today = day("2026-11-22")
    private val week = OccupancyPeriod(OccupancySpan.WEEK, today)

    @Test
    fun aWeekGoesSevenDaysAtATime() {
        assertEquals(day("2026-11-28"), week.lastDay)
        assertEquals(day("2026-11-29"), week.next().firstDay)
        assertEquals(day("2026-11-15"), week.previous().firstDay)
        assertEquals(week, twoWeeks.inSpan(OccupancySpan.WEEK, today))
    }

    @Test
    fun theTwoWeeksFromTodayCoverBothOfTheirWeeks() {
        assertEquals(twoWeeks, week.toRead(read = null, today = today))
        assertEquals(twoWeeks, week.next().toRead(read = twoWeeks, today = today))
    }

    @Test
    fun aWeekOutOfTheDaysReadBringsTheNextOneWithIt() {
        val thirdWeek = week.next().next()
        val read = thirdWeek.toRead(read = twoWeeks, today = today)

        assertEquals(OccupancyPeriod(OccupancySpan.TWO_WEEKS, day("2026-12-06")), read)
        assertEquals(read, thirdWeek.next().toRead(read, today))
        assertEquals(read, thirdWeek.next().resizedTo(OccupancySpan.TWO_WEEKS, read, today), "hiding the panel reads nothing")
    }

    @Test
    fun theMonthStaysWhenThePanelIsHidden() {
        val month = OccupancyPeriod.from(today, OccupancySpan.MONTH)

        assertEquals(month, month.resizedTo(OccupancySpan.TWO_WEEKS, month, today))
    }

    @Test
    fun theWeeksFromTodayUseOnlyWhatTheListsAlreadyListenTo() = runTest {
        val reservations = FakeReservationRepository(
            reservation("in-house", roomId = "r-204", checkIn = "2026-11-10", checkOut = "2026-11-25").copy(state = ReservationState.CHECKED_IN),
            reservation("missed", roomId = "r-101", checkIn = "2026-11-20", checkOut = "2026-11-24", roomNumber = 101),
            reservation("today", roomId = "r-305", checkIn = "2026-11-22", checkOut = "2026-11-23", roomNumber = 305),
            reservation("last-day", roomId = "r-204", checkIn = "2026-12-05", checkOut = "2026-12-07"),
            reservation("left", roomId = "r-305", checkIn = "2026-11-21", checkOut = "2026-11-24", roomNumber = 305).copy(state = ReservationState.CHECKED_OUT),
        )
        val blocks = FakeRoomBlockRepository(RoomBlock("block", "r-101", Stay(day("2026-11-26"), day("2026-11-28")), "Aire", "task", "carlos"))
        val rooms = FakeRoomRepository(room("r-204", 204), room("r-101", 101), room("r-305", 305))
        val observeOccupancy = ObserveOccupancyUseCase(reservations, rooms, FakeRoomTypeRepository(), blocks)

        val live = observeOccupancy(twoWeeks, today).first()
        assertEquals(emptyList(), reservations.arrivingReads)

        assertEquals(listOf("in-house", "last-day"), live.rooms.first { it.room.number == 204 }.reservations.map { it.id })
        assertEquals(observeOccupancy(twoWeeks, today = day("2026-11-23")).first(), live, "the same calendar as reading it on its own")
        assertEquals(1, reservations.arrivingReads.size)
    }

    @Test
    fun theFreeRoomsOfEachNightLeaveOutTheHeldTheBlockedAndTheInactiveOnes() {
        val blocked = OccupancyRoom(room("r-101", 101), null, emptyList(), listOf(RoomBlock("b", "r-101", Stay(day("2026-11-23"), day("2026-11-25")), "Aire", "task", "carlos")))
        val held = OccupancyRoom(room("r-204", 204), null, listOf(reservation("ana", "r-204", "2026-11-22", "2026-11-24")))
        val inactive = OccupancyRoom(room("r-305", 305).copy(active = false), null, emptyList())
        val calendar = OccupancyCalendar(OccupancyPeriod(OccupancySpan.WEEK, day("2026-11-21")), listOf(blocked, held, inactive))

        assertEquals(listOf(null, 1, 0, 1, 2, 2, 2), calendar.freeRoomsFrom(today), "a night that is over says nothing")
    }

    @Test
    fun theCalendarIsNarrowedByRoomOrGuest() {
        val calendar = OccupancyCalendar(
            week,
            listOf(
                OccupancyRoom(room("r-204", 204), null, listOf(reservation("ana", "r-204", "2026-11-22", "2026-11-24", guestName = "Ana Rojas"))),
                OccupancyRoom(room("r-305", 305), null, emptyList()),
            ),
        )

        assertEquals(listOf(305), calendar.matching("30").rooms.map { it.room.number }, "a room without reservations is found too")
        assertEquals(listOf(204), calendar.matching("roj").rooms.map { it.room.number })
        assertEquals(2, calendar.matching(" ").rooms.size)
    }
}
