package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChargeAndCheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInPreparer
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.DepartureCleaningPlanner
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterStayPaymentUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCheckOutRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeGuestRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeStayPaymentRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.fakes.room
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** RF-EST-07 and RF-EST-09 with decisions 1A and 4A of 2026-12-12: the balance is charged and the guest leaves, in one step. */
class ChargeAndCheckOutUseCaseTest {
    private val clock = clockAt("2026-11-22T15:00:00Z")
    private val settings = FakeSettingsRepository()

    // Pedro arrived yesterday for two nights at $100.000, owes them both and leaves today, a day early.
    private val pedro = reservation("pedro", roomId = "r-101", checkIn = "2026-11-21", checkOut = "2026-11-23", roomNumber = 101, guestName = "Pedro Ruiz", rate = 100_000)
        .copy(state = ReservationState.CHECKED_IN)
    private val reservations = FakeReservationRepository(pedro)
    private val rooms = FakeRoomRepository(room("r-101", 101).copy(occupancy = Occupancy.OCCUPIED, stayReservationId = "pedro"))
    private val payments = FakeStayPaymentRepository(reservations)
    private val checkOuts = FakeCheckOutRepository(reservations, rooms)
    private val preparer = CheckInPreparer(FakeAuthRepository("reception"), FakeUserRepository(employee("reception", "Carlos Gómez", area = UserArea.RECEPTION)), FakeGuestRepository())
    private val chargeAndCheckOut = ChargeAndCheckOutUseCase(
        settingsRepository = settings,
        registerStayPayment = RegisterStayPaymentUseCase(preparer, payments, clock),
        checkOut = CheckOutUseCase(preparer, settings, checkOuts, DepartureCleaningPlanner(FakeRoomTaskRepository(), FakeChecklistTemplateRepository()), clock),
        clock = clock,
    )

    @Test
    fun theBalanceOfTheNightsSpentIsChargedAndTheGuestLeaves() = runTest {
        val charged = chargeAndCheckOut(pedro, PaymentMethod.TRANSFER).getOrThrow()

        assertEquals(100_000, charged.amount, "leaving today, only one night is charged")
        assertEquals(PaymentMethod.TRANSFER, payments.payments.single().method)
        assertEquals(100_000, payments.payments.single().amount)
        val stored = reservations.reservations.value.single()
        assertEquals(ReservationState.CHECKED_OUT, stored.state)
        assertEquals(0, stored.balance)
        assertEquals(stored, charged.checkedOut.copy(checkedOutAt = stored.checkedOutAt))
    }

    @Test
    fun aStayWithNothingToChargeIsNotThisStep() = runTest {
        val paid = pedro.copy(paidAmount = 100_000)
        reservations.reservations.value = listOf(paid)

        assertEquals(ReservationError.InvalidPaymentAmount, chargeAndCheckOut(paid, PaymentMethod.CASH).exceptionOrNull())
        assertTrue(payments.payments.isEmpty())
        assertEquals(ReservationState.CHECKED_IN, reservations.reservations.value.single().state)
    }

    @Test
    fun aPaymentThatFailsChecksNobodyOut() = runTest {
        payments.failure = ReservationError.Changed

        assertEquals(ReservationError.Changed, chargeAndCheckOut(pedro, PaymentMethod.CASH).exceptionOrNull())
        assertEquals(ReservationState.CHECKED_IN, reservations.reservations.value.single().state)
    }

    @Test
    fun aCheckOutThatFailsAfterThePaymentLeavesTheStayPaid() = runTest {
        checkOuts.failure = ReservationError.Unknown

        val error = chargeAndCheckOut(pedro, PaymentMethod.CASH).exceptionOrNull()

        assertEquals(ReservationError.PaidButNotCheckedOut(100_000, ReservationError.Unknown), error)
        val stored = reservations.reservations.value.single()
        assertEquals(ReservationState.CHECKED_IN, stored.state)
        assertEquals(100_000, stored.paidAmount)
        assertEquals(1, payments.payments.size)
    }
}
