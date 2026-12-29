package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.departureDaysOn
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChangeCheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChargeAndCheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChargeOrderUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChargeStayUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInPreparer
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.DepartureCleaningPlanner
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterStayPaymentUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.StayPlanner
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCheckOutRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeGuestRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeOrderRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeStayChangeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeStayPaymentRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTaxRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.day
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.fakes.room
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** RF-EST-07 with the decision of 2026-12-25: a check-out registered after the expected day asks which day the guest left. */
class LateCheckOutTest {
    // 10:00 a. m. of Nov 22 in Colombia.
    private val clock = clockAt("2026-11-22T15:00:00Z")
    private val settings = FakeSettingsRepository()

    /** Luis was expected to leave on Nov 20, after two nights of $100.000, and is still checked in. */
    private val luis = reservation("luis", roomId = "r-205", checkIn = "2026-11-18", checkOut = "2026-11-20", roomNumber = 205, guestName = "Luis Pardo", rate = 100_000)
        .copy(state = ReservationState.CHECKED_IN)
    private val reservations = FakeReservationRepository(luis)
    private val rooms = FakeRoomRepository(room("r-205", 205).copy(occupancy = Occupancy.OCCUPIED, stayReservationId = "luis", expectedCheckOutDate = day("2026-11-20")))
    private val payments = FakeStayPaymentRepository(reservations)
    private val preparer = CheckInPreparer(FakeAuthRepository("reception"), FakeUserRepository(employee("reception", "Carlos Gómez", area = UserArea.RECEPTION)), FakeGuestRepository())
    private val changeCheckOut = ChangeCheckOutUseCase(
        preparer,
        StayPlanner(rooms, FakeRoomTypeRepository(), FakeTaxRepository(), reservations, settings, clock),
        settings,
        FakeStayChangeRepository(reservations, rooms),
        clock,
    )
    private val checkOut = CheckOutUseCase(preparer, settings, FakeCheckOutRepository(reservations, rooms), DepartureCleaningPlanner(FakeRoomTaskRepository(), FakeChecklistTemplateRepository()), changeCheckOut, clock)
    private val chargeAndCheckOut = ChargeAndCheckOutUseCase(
        settings,
        ChargeStayUseCase(RegisterStayPaymentUseCase(preparer, payments, clock), ChargeOrderUseCase(FakeAuthRepository("reception"), FakeOrderRepository())),
        checkOut,
        changeCheckOut,
        clock,
    )

    private fun stored() = reservations.reservations.value.single { it.id == "luis" }

    private fun nightsOfLuis() = reservations.nights.value.filter { it.reservationId == "luis" }.map { it.date }

    @Test
    fun theDayIsAskedOnlyOnceTheExpectedOneHasPassed() {
        assertNull(luis.departureDaysOn(day("2026-11-20")))
        assertEquals(day("2026-11-19")..day("2026-11-22"), luis.departureDaysOn(day("2026-11-22")))
    }

    @Test
    fun aGuestWhoStayedUntilTodayPaysTheNightsAfterTheExpectedDay() = runTest {
        val charged = chargeAndCheckOut(luis, PaymentMethod.CASH, expected = 400_000, leftOn = day("2026-11-22")).getOrThrow()

        assertEquals(400_000, charged.amount)
        assertEquals(day("2026-11-22"), stored().stay.checkOut)
        assertEquals(ReservationState.CHECKED_OUT, stored().state)
        assertEquals(400_000, stored().paidAmount)
        assertEquals(listOf("2026-11-18", "2026-11-19", "2026-11-20", "2026-11-21").map(::day), nightsOfLuis())
        assertEquals(ReservationEventType.MODIFIED, reservations.events.getValue("luis").first().type, "the nights added are in the history")
    }

    @Test
    fun aGuestWhoLeftOnADayInBetweenPaysUpToIt() = runTest {
        val charged = chargeAndCheckOut(luis, PaymentMethod.CASH, expected = 300_000, leftOn = day("2026-11-21")).getOrThrow()

        assertEquals(300_000, charged.amount)
        assertEquals(day("2026-11-21"), stored().stay.checkOut)
        assertEquals(ReservationState.CHECKED_OUT, stored().state)
    }

    @Test
    fun aGuestWhoLeftOnTheExpectedDayPaysNoMoreNights() = runTest {
        val charged = chargeAndCheckOut(luis, PaymentMethod.CASH, expected = 200_000, leftOn = day("2026-11-20")).getOrThrow()

        assertEquals(200_000, charged.amount)
        assertEquals(day("2026-11-20"), stored().stay.checkOut)
    }

    @Test
    fun aGuestWhoLeftBeforeTheExpectedDayIsChargedFewerNightsAndTheyAreReleased() = runTest {
        val charged = chargeAndCheckOut(luis, PaymentMethod.CASH, expected = 100_000, leftOn = day("2026-11-19")).getOrThrow()

        assertEquals(100_000, charged.amount)
        assertEquals(day("2026-11-19"), stored().stay.checkOut)
        assertEquals(listOf(day("2026-11-18")), nightsOfLuis())
    }

    @Test
    fun aGuestWhoPaidBeforeAndLeftEarlierIsRefundedFirst() = runTest {
        reservations.reservations.value = listOf(luis.copy(paidAmount = 200_000))

        val result = checkOut(stored(), leftOn = day("2026-11-19"))

        assertEquals(ReservationError.CreditToRefund(100_000), result.exceptionOrNull())
        assertEquals(ReservationState.CHECKED_IN, stored().state)
    }

    @Test
    fun aNightTakenByAnotherReservationStopsTheCheckOutAndChangesNothing() = runTest {
        val marta = reservation("marta", roomId = "r-205", checkIn = "2026-11-21", checkOut = "2026-11-23", roomNumber = 205, guestName = "Marta Gómez")
        reservations.reservations.value += marta
        reservations.nights.value += marta.roomNights

        val result = chargeAndCheckOut(luis, PaymentMethod.CASH, expected = 400_000, leftOn = day("2026-11-22"))

        assertEquals(ReservationError.NightsTaken(listOf(day("2026-11-21"))), result.exceptionOrNull())
        assertEquals(luis, stored())
        assertEquals(0, payments.payments.size)
    }

    @Test
    fun theDayIsRefusedBeforeTheExpectedOnePassesOrAfterToday() = runTest {
        val onTime = luis.copy(stay = luis.stay.copy(checkOut = day("2026-11-23")), nightlyRates = List(5) { 100_000 })
        reservations.reservations.value = listOf(onTime)

        assertEquals(ReservationError.InvalidDepartureDay, checkOut(onTime, leftOn = day("2026-11-21")).exceptionOrNull())
        reservations.reservations.value = listOf(luis)
        assertEquals(ReservationError.InvalidDepartureDay, checkOut(luis, leftOn = CalendarDate(2026, 11, 23)).exceptionOrNull())
        assertEquals(ReservationError.InvalidDepartureDay, checkOut(luis, leftOn = day("2026-11-18")).exceptionOrNull())
    }

    @Test
    fun aPassedStayIsExtendedUpToADayAlreadyGoneOnlyToLeave() = runTest {
        assertEquals(day("2026-11-21"), changeCheckOut(luis, day("2026-11-21")).getOrThrow().stay.checkOut)

        val onTime = luis.copy(id = "ana", stay = luis.stay.copy(checkOut = day("2026-11-23")), nightlyRates = List(5) { 100_000 })
        assertEquals(ReservationError.CheckOutNotAfterToday, changeCheckOut(onTime, day("2026-11-22")).exceptionOrNull())
    }
}
