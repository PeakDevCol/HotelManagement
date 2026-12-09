package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.fakes.FakeChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCleaningRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.DepartureCleaningPlanner
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.fewestNightsOn
import com.peakdevcol.project.hotelmanagement.domain.model.nightsLeftOn
import com.peakdevcol.project.hotelmanagement.domain.model.status
import com.peakdevcol.project.hotelmanagement.domain.model.withCheckOut
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChangeCheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChangeRoomUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInPreparer
import com.peakdevcol.project.hotelmanagement.domain.usecase.StayPlanner
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeGuestRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeStayChangeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTaxRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.day
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.roomType
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/** RF-EST-05 and RF-EST-06 with decision 11A of M12 and the decisions of its fourth PR. */
class StayChangeTest {
    // 10:00 a. m. of Nov 22 in Colombia.
    private val clock = clockAt("2026-11-22T15:00:00Z")
    private val settings = FakeSettingsRepository()
    private val users = FakeUserRepository(employee("admin", "Laura Méndez", UserType.ADMIN), employee("reception", "Carlos Gómez", area = UserArea.RECEPTION))
    private val roomTasks = FakeRoomTaskRepository()
    private val types = FakeRoomTypeRepository(
        roomType("double", "Doble", capacity = 2, baseRate = 250_000),
        roomType("suite", "Suite", capacity = 4, baseRate = 600_000),
        roomType("single", "Sencilla", capacity = 1, baseRate = 90_000),
    )

    /** Pedro arrived yesterday with one more adult, for three nights of $119.000 with 19 % included. */
    private val pedro = reservation("pedro", roomId = "r-101", checkIn = "2026-11-21", checkOut = "2026-11-24", roomNumber = 101, guestName = "Pedro Ruiz", rate = 119_000)
        .copy(taxAmount = 57_000, state = ReservationState.CHECKED_IN)

    /** Marta arrives in the 101 when Pedro was leaving, plus one night. */
    private val marta = reservation("marta", roomId = "r-101", checkIn = "2026-11-25", checkOut = "2026-11-26", roomNumber = 101, guestName = "Marta Gómez")
    private val rooms = FakeRoomRepository(
        room("r-101", 101).copy(occupancy = Occupancy.OCCUPIED, housekeeping = Housekeeping.DIRTY, stayReservationId = "pedro"),
        room("r-102", 102),
        room("r-103", 103).copy(housekeeping = Housekeeping.DIRTY),
        room("r-104", 104).copy(occupancy = Occupancy.OCCUPIED),
        room("r-301", 301, roomTypeId = "suite"),
        room("r-105", 105, roomTypeId = "single"),
    )
    private val reservations = FakeReservationRepository(pedro, marta)
    private val changes = FakeStayChangeRepository(reservations, rooms)
    private val planner = StayPlanner(rooms, types, FakeTaxRepository(), reservations, settings, clock)

    private fun preparer(userId: String) = CheckInPreparer(FakeAuthRepository(userId), users, FakeGuestRepository())

    private fun changeCheckOut(userId: String = "reception") = ChangeCheckOutUseCase(preparer(userId), planner, settings, changes, clock)

    private fun changeRoom(userId: String = "reception") = ChangeRoomUseCase(preparer(userId), rooms, types, planner, settings, changes, DepartureCleaningPlanner(roomTasks, FakeChecklistTemplateRepository()), clock)

    private fun stored() = reservations.reservations.value.first { it.id == "pedro" }

    private fun nightsOf(reservationId: String) = reservations.nights.value.filter { it.reservationId == reservationId }.map { it.id }.sorted()

    // ---- RF-EST-05

    @Test
    fun aNewCheckOutKeepsTheRateAndTheShareOfTax() {
        val longer = pedro.withCheckOut(day("2026-11-25"))

        assertEquals(List(4) { 119_000L }, longer.nightlyRates)
        assertEquals(76_000, longer.taxAmount)
        assertEquals(38_000, pedro.withCheckOut(day("2026-11-23")).taxAmount)
        assertSame(pedro, pedro.withCheckOut(day("2026-11-24")))
    }

    @Test
    fun theTaxOfAStayNeverFallsBelowTheTaxAlreadyPaid() {
        val paid = pedro.copy(paidAmount = 119_000, paidTaxAmount = 19_001)

        assertEquals(19_001, paid.withCheckOut(day("2026-11-22")).taxAmount)
    }

    @Test
    fun theStayIsShortenedUntilTomorrowAtMost() {
        assertEquals(2, pedro.fewestNightsOn(day("2026-11-22")), "arrived yesterday: tonight is the last night")
        assertEquals(1, pedro.copy(stay = pedro.stay.copy(checkIn = day("2026-11-22"))).fewestNightsOn(day("2026-11-22")))
    }

    @Test
    fun extendingHoldsTheNewNightsAndMovesTheExpectedCheckOutOfTheRoom() = runTest {
        val extended = changeCheckOut()(pedro, day("2026-11-25")).getOrThrow()

        assertEquals(day("2026-11-25"), stored().stay.checkOut)
        assertEquals(476_000, stored().total)
        assertEquals(extended, stored())
        assertEquals(listOf("r-101_2026-11-21", "r-101_2026-11-22", "r-101_2026-11-23", "r-101_2026-11-24"), nightsOf("pedro"))
        assertEquals(day("2026-11-25"), rooms.rooms.value.first { it.id == "r-101" }.expectedCheckOutDate)
        val event = reservations.events.getValue("pedro").single()
        assertEquals(ReservationEventType.MODIFIED, event.type)
        assertEquals(3, event.before?.stay?.nightCount)
        assertEquals(4, event.after?.stay?.nightCount)
    }

    @Test
    fun aNightHeldByAnotherReservationStopsTheExtension() = runTest {
        assertEquals(ReservationError.NightsTaken(listOf(day("2026-11-25"))), changeCheckOut()(pedro, day("2026-11-26")).exceptionOrNull())
        assertEquals(pedro, stored())
    }

    @Test
    fun shorteningReleasesTheNightsLeftOut() = runTest {
        changeCheckOut()(pedro, day("2026-11-23")).getOrThrow()

        assertEquals(listOf("r-101_2026-11-21", "r-101_2026-11-22"), nightsOf("pedro"))
        assertEquals(238_000, stored().total)
        assertEquals(38_000, stored().taxAmount)
    }

    @Test
    fun theNewCheckOutIsFromTomorrowUpTo30Nights() = runTest {
        assertEquals(ReservationError.CheckOutNotAfterToday, changeCheckOut()(pedro, day("2026-11-22")).exceptionOrNull())
        assertEquals(ReservationError.TooManyNights, changeCheckOut()(pedro, day("2026-12-22")).exceptionOrNull())
    }

    @Test
    fun aStayIsNeverShortenedBelowWhatWasPaid() = runTest {
        val paidAll = pedro.copy(paidAmount = 357_000, paidTaxAmount = 57_000)
        reservations.reservations.value = listOf(paidAll, marta)

        assertEquals(ReservationError.CreditToRefund(119_000), changeCheckOut()(paidAll, day("2026-11-23")).exceptionOrNull())
    }

    // ---- RF-EST-06

    @Test
    fun theNightsLeftMoveToTheNewRoomAndThePastOnesStay() = runTest {
        val moved = changeRoom()(pedro, "r-102").getOrThrow()

        assertEquals(102, moved.roomNumber)
        assertEquals(pedro.nightlyRates, moved.nightlyRates, "decision 11A: the same rate")
        assertEquals(listOf("r-101_2026-11-21", "r-102_2026-11-22", "r-102_2026-11-23"), nightsOf("pedro"))
        val left = rooms.rooms.value.first { it.id == "r-101" }
        assertEquals(RoomStatus.DIRTY, left.status)
        assertNull(left.stayReservationId)
        val taken = rooms.rooms.value.first { it.id == "r-102" }
        assertEquals(Occupancy.OCCUPIED, taken.occupancy)
        assertEquals("pedro", taken.stayReservationId)
        assertEquals(day("2026-11-24"), taken.expectedCheckOutDate)
        val event = reservations.events.getValue("pedro").single()
        assertEquals(101, event.before?.roomNumber)
        assertEquals(102, event.after?.roomNumber)
        assertNull(event.reason)
    }

    @Test
    fun aRoomOfAnotherTypeKeepsTheRateIfThePeopleFit() = runTest {
        assertEquals(ReservationError.OverCapacity, changeRoom()(pedro, "r-105").exceptionOrNull())

        assertEquals(pedro.nightlyRates, changeRoom()(pedro, "r-301").getOrThrow().nightlyRates)
    }

    @Test
    fun aRoomNotReadyIsOnlyHandedOverByAnAdministratorWithAReason() = runTest {
        assertEquals(ReservationError.RoomNotReady(RoomStatus.OCCUPIED), changeRoom()(pedro, "r-104").exceptionOrNull())
        assertEquals(ReservationError.RoomNotReady(RoomStatus.DIRTY), changeRoom()(pedro, "r-103").exceptionOrNull())
        assertEquals(ReservationError.BlankReason, changeRoom("admin")(pedro, "r-103").exceptionOrNull())

        changeRoom("admin")(pedro, "r-103", "  Aire dañado en la 101  ").getOrThrow()

        assertEquals("Aire dañado en la 101", reservations.events.getValue("pedro").single().reason)
    }

    @Test
    fun aNightHeldInTheNewRoomStopsTheChange() = runTest {
        reservations.reservations.value = listOf(pedro, marta.copy(roomId = "r-102", roomNumber = 102, stay = marta.stay.copy(checkIn = day("2026-11-23"), checkOut = day("2026-11-24"))))
        reservations.nights.value = reservations.reservations.value.flatMap { it.roomNights }

        assertEquals(ReservationError.NightsTaken(listOf(day("2026-11-23"))), changeRoom()(pedro, "r-102").exceptionOrNull())
    }

    @Test
    fun aStayWithoutNightsAheadIsExtendedBeforeChangingRoom() = runTest {
        val late = pedro.copy(stay = pedro.stay.copy(checkOut = day("2026-11-22")), nightlyRates = List(1) { 119_000L })
        reservations.reservations.value = listOf(late)

        assertNull(late.nightsLeftOn(day("2026-11-22")))
        assertEquals(ReservationError.NoNightsLeft, changeRoom()(late, "r-102").exceptionOrNull())
    }

    @Test
    fun theRoomTheStayLeavesGetsItsDeparture() = runTest {
        changeRoom()(pedro, "r-102").getOrThrow()

        val cleaning = changes.cleanings.single()
        assertEquals("r-101_pedro_departure", cleaning.departure.id)
        assertEquals("r-101", cleaning.departure.roomId)
        assertNull(cleaning.closedStayover)
    }
}
