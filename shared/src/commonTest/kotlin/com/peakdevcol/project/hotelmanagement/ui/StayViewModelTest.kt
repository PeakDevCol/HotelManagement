package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.domain.model.CheckOutBlocker
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInPreparer
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadReservationHistoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveStayUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterRefundUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterStayPaymentUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCheckOutRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeGuestRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeOrderRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeStayPaymentRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.ui.reservations.HistoryLoad
import com.peakdevcol.project.hotelmanagement.ui.reservations.StayEffect
import com.peakdevcol.project.hotelmanagement.ui.reservations.StayIntent
import com.peakdevcol.project.hotelmanagement.ui.reservations.StayViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** RF-EST-07, RF-EST-09 and decision 10A of M12: the screen of a stay. */
class StayViewModelTest : MainDispatcherTest() {
    private val clock = clockAt("2026-11-22T15:00:00Z")
    private val settings = FakeSettingsRepository()
    private val users = FakeUserRepository(employee("admin", "Laura Méndez", UserType.ADMIN), employee("reception", "Carlos Gómez", UserType.RECEPTION))

    // Pedro arrived yesterday for two nights at $100.000 and leaves tomorrow.
    private val pedro = reservation("pedro", roomId = "r-101", checkIn = "2026-11-21", checkOut = "2026-11-23", roomNumber = 101, guestName = "Pedro Ruiz", rate = 100_000)
        .copy(state = ReservationState.CHECKED_IN)
    private val reservations = FakeReservationRepository(pedro)
    private val rooms = FakeRoomRepository(room("r-101", 101).copy(occupancy = Occupancy.OCCUPIED, stayReservationId = "pedro"))
    private val checkOuts = FakeCheckOutRepository(reservations, rooms)

    private fun viewModel(userId: String = "reception"): StayViewModel {
        val preparer = CheckInPreparer(FakeAuthRepository(userId), users, FakeGuestRepository())
        val payments = FakeStayPaymentRepository(reservations)
        return StayViewModel(
            reservationId = "pedro",
            observeStay = ObserveStayUseCase(preparer, reservations, FakeOrderRepository(), settings, clock),
            loadReservationHistory = LoadReservationHistoryUseCase(reservations, users),
            registerStayPayment = RegisterStayPaymentUseCase(preparer, payments, clock),
            registerRefund = RegisterRefundUseCase(preparer, payments, clock),
            checkOut = CheckOutUseCase(preparer, settings, checkOuts, clock),
        )
    }

    // ---- RF-EST-09 with decisions 1A and 2A of the second PR of M12

    @Test
    fun aPaymentStartsWithTheWholeBalanceAndNeedsItsMethod() {
        val viewModel = viewModel()
        assertTrue(viewModel.state.value.canPay)

        viewModel.onIntent(StayIntent.StartPayment)
        assertEquals("200000", viewModel.state.value.paymentForm?.amountDigits)
        assertFalse(viewModel.state.value.canConfirmPayment, "the method is chosen each time")

        viewModel.onIntent(StayIntent.PaymentMethodSelect(PaymentMethod.CASH))
        viewModel.onIntent(StayIntent.PaymentAmountChange("200001"))
        assertFalse(viewModel.state.value.canConfirmPayment, "no more than the balance")
    }

    @Test
    fun aPaymentLowersTheBalanceAndShowsInTheHistory() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartPayment)
        viewModel.onIntent(StayIntent.PaymentAmountChange("50.000"))
        viewModel.onIntent(StayIntent.PaymentMethodSelect(PaymentMethod.TRANSFER))

        viewModel.onIntent(StayIntent.ConfirmPayment)

        assertEquals(StayEffect.Paid("Pedro Ruiz", 50_000), viewModel.effects.first())
        val state = viewModel.state.value
        assertNull(state.paymentForm)
        assertEquals(150_000, state.reservation?.balance)
        assertEquals(50_000, assertIs<HistoryLoad.Loaded>(state.history).history.entries.single().event.amount)
    }

    // ---- Decision 10A with 4A of the third PR

    @Test
    fun onlyAnAdministratorRefundsAndTheCreditOfLeavingEarlyComesTyped() {
        reservations.reservations.value = listOf(pedro.copy(paidAmount = 200_000))
        assertFalse(viewModel().state.value.canRefund)

        val viewModel = viewModel("admin")
        viewModel.onIntent(StayIntent.StartRefund)

        assertEquals("100000", viewModel.state.value.refundForm?.amountDigits, "leaving today, one of the two nights is left over")
        viewModel.onIntent(StayIntent.RefundMethodSelect(PaymentMethod.CASH))
        assertFalse(viewModel.state.value.canConfirmRefund, "a refund needs its reason")
        viewModel.onIntent(StayIntent.RefundReasonChange("Sale antes"))
        assertTrue(viewModel.state.value.canConfirmRefund)
    }

    // ---- RF-EST-07 with decision 9A

    @Test
    fun receptionDoesNotCheckOutAGuestWhoOwes() {
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartCheckOut)

        assertEquals(CheckOutBlocker.Balance(100_000), viewModel.state.value.blocker, "leaving today, one night is charged")
        assertFalse(viewModel.state.value.canConfirmCheckOut)
    }

    @Test
    fun anAdministratorLetsAGuestLeaveOwingWithAReasonAndTheScreenCloses() = runTest {
        val viewModel = viewModel("admin")
        viewModel.onIntent(StayIntent.StartCheckOut)
        assertFalse(viewModel.state.value.canConfirmCheckOut)
        viewModel.onIntent(StayIntent.CheckOutReasonChange("Paga mañana"))

        viewModel.onIntent(StayIntent.ConfirmCheckOut)

        assertEquals(StayEffect.CheckedOut("Pedro Ruiz", 101), viewModel.effects.first())
        assertEquals(ReservationState.CHECKED_OUT, reservations.reservations.value.single().state)
        assertFalse(viewModel.state.value.isOver, "checked out here, not on another device")
    }

    @Test
    fun aStayCheckedOutOnAnotherDeviceSaysItIsOver() {
        val viewModel = viewModel()

        reservations.reservations.value = listOf(pedro.copy(state = ReservationState.CHECKED_OUT))

        assertTrue(viewModel.state.value.isOver)
    }
}
