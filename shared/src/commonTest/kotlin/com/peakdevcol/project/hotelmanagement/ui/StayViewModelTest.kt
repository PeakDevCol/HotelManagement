package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.ui.reservations.CheckOutForm
import com.peakdevcol.project.hotelmanagement.ui.reservations.StayOpening
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.fakes.FakeChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCleaningRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.DepartureCleaningPlanner
import com.peakdevcol.project.hotelmanagement.domain.model.CheckOutBlocker
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDestination
import com.peakdevcol.project.hotelmanagement.domain.model.OrderState
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChangeCheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChangeRoomUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInPreparer
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChargeAndCheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChargeOrderUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FindAvailableRoomsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FindFreeRoomsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadReservationHistoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveStayUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterRefundUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterStayPaymentUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.StayPlanner
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCheckOutRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeGuestRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeOrderRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeStayChangeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeStayPaymentRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTaxRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.day
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.order
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.roomType
import com.peakdevcol.project.hotelmanagement.ui.reservations.HistoryLoad
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomSearch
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

/** RF-EST-05 to RF-EST-07, RF-EST-09 and decision 10A of M12: the screen of a stay. */
class StayViewModelTest : MainDispatcherTest() {
    private val clock = clockAt("2026-11-22T15:00:00Z")
    private val settings = FakeSettingsRepository()
    private val users = FakeUserRepository(employee("admin", "Laura Méndez", UserType.ADMIN), employee("reception", "Carlos Gómez", area = UserArea.RECEPTION))

    // Pedro arrived yesterday for two nights at $100.000 and leaves tomorrow.
    private val pedro = reservation("pedro", roomId = "r-101", checkIn = "2026-11-21", checkOut = "2026-11-23", roomNumber = 101, guestName = "Pedro Ruiz", rate = 100_000)
        .copy(state = ReservationState.CHECKED_IN)
    private val reservations = FakeReservationRepository(pedro)
    private val rooms = FakeRoomRepository(
        room("r-101", 101).copy(occupancy = Occupancy.OCCUPIED, stayReservationId = "pedro"),
        room("r-102", 102),
        room("r-103", 103).copy(housekeeping = Housekeeping.CLEANING),
    )
    private val types = FakeRoomTypeRepository(roomType("double", "Doble", capacity = 2))
    private val orders = FakeOrderRepository()
    private val checkOuts = FakeCheckOutRepository(reservations, rooms)
    private val changes = FakeStayChangeRepository(reservations, rooms)

    private fun viewModel(userId: String = "reception", opening: StayOpening = StayOpening.DETAIL): StayViewModel {
        val preparer = CheckInPreparer(FakeAuthRepository(userId), users, FakeGuestRepository())
        val payments = FakeStayPaymentRepository(reservations)
        val planner = StayPlanner(rooms, types, FakeTaxRepository(), reservations, settings, clock)
        val registerStayPayment = RegisterStayPaymentUseCase(preparer, payments, clock)
        val changeCheckOut = ChangeCheckOutUseCase(preparer, planner, settings, changes, clock)
        val checkOut = CheckOutUseCase(preparer, settings, checkOuts, DepartureCleaningPlanner(FakeRoomTaskRepository(), FakeChecklistTemplateRepository()), changeCheckOut, clock)
        return StayViewModel(
            reservationId = "pedro",
            opening = opening,
            observeStay = ObserveStayUseCase(preparer, reservations, orders, settings, clock),
            loadReservationHistory = LoadReservationHistoryUseCase(reservations, users),
            registerStayPayment = registerStayPayment,
            registerRefund = RegisterRefundUseCase(preparer, payments, clock),
            checkOut = checkOut,
            chargeAndCheckOut = ChargeAndCheckOutUseCase(settings, registerStayPayment, ChargeOrderUseCase(FakeAuthRepository(userId), orders), checkOut, changeCheckOut, clock),
            findAvailableRooms = FindAvailableRoomsUseCase(FindFreeRoomsUseCase(rooms, types, FakeTaxRepository(), reservations, settings, clock)),
            changeCheckOut = changeCheckOut,
            changeRoom = ChangeRoomUseCase(preparer, rooms, types, planner, settings, changes, DepartureCleaningPlanner(FakeRoomTaskRepository(), FakeChecklistTemplateRepository()), clock),
        ).also { it.state.shown() }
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
    fun aPaymentMadeWhileTheScreenWasLeftShowsInTheHistoryWhenItComesBack() {
        val viewModel = viewModel()

        reservations.events["pedro"] = listOf(ReservationEvent(id = "p1", type = ReservationEventType.PAYMENT, by = "reception", amount = 100_000, method = PaymentMethod.CASH))
        viewModel.state.leftAndShownAgain()

        assertEquals(listOf("p1"), assertIs<HistoryLoad.Loaded>(viewModel.state.value.history).history.entries.map { it.event.id })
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
    fun receptionDoesNotCheckOutAGuestWhoOwesWithoutCharging() {
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartCheckOut)

        assertEquals(CheckOutBlocker.Balance(100_000), viewModel.state.value.blocker, "leaving today, one night is charged")
        assertFalse(viewModel.state.value.canConfirmCheckOut, "the charge needs its method (decision 3A of 2026-12-12)")

        viewModel.onIntent(StayIntent.CheckOutWithoutChargeChange(true))

        assertFalse(viewModel.state.value.checkOutForm!!.withoutCharge, "only an administrator lets a guest leave owing")
        assertEquals(100_000, viewModel.state.value.checkOutCharge)
    }

    // ---- RF-EST-07 and RF-EST-09 with decisions 1A, 4A and 6A of 2026-12-12

    @Test
    fun receptionChargesTheBalanceAndChecksOutInOneStep() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartCheckOut)
        viewModel.onIntent(StayIntent.CheckOutMethodSelect(PaymentMethod.TRANSFER))
        assertTrue(viewModel.state.value.canConfirmCheckOut)

        viewModel.onIntent(StayIntent.ConfirmCheckOut)

        assertEquals(StayEffect.ChargedAndCheckedOut("Pedro Ruiz", 101, 100_000), viewModel.effects.first())
        val stored = reservations.reservations.value.single()
        assertEquals(ReservationState.CHECKED_OUT, stored.state)
        assertEquals(100_000, stored.paidAmount)
        assertEquals(0, stored.balance)
        assertFalse(viewModel.state.value.isOver, "checked out here, not on another device")
    }

    @Test
    fun aCheckOutThatFailsAfterTheChargeLeavesTheStayPaidAndOnlyTheCheckOutMissing() {
        checkOuts.failure = ReservationError.Unknown
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartCheckOut)
        viewModel.onIntent(StayIntent.CheckOutMethodSelect(PaymentMethod.CASH))

        viewModel.onIntent(StayIntent.ConfirmCheckOut)

        val state = viewModel.state.value
        assertEquals(ReservationError.PaidButNotCheckedOut(100_000, ReservationError.Unknown), state.checkOutForm?.error)
        assertEquals(ReservationState.CHECKED_IN, state.reservation?.state)
        assertEquals(100_000, state.reservation?.paidAmount)
        assertNull(state.blocker, "nothing is owed for today now")
        assertNull(state.checkOutCharge, "the button is only the check-out")
        assertFalse(state.isOver)

        checkOuts.failure = null
        viewModel.onIntent(StayIntent.ConfirmCheckOut)

        assertEquals(ReservationState.CHECKED_OUT, reservations.reservations.value.single().state)
    }

    @Test
    fun anAdministratorLetsAGuestLeaveOwingWithAReasonAndTheScreenCloses() = runTest {
        val viewModel = viewModel("admin")
        viewModel.onIntent(StayIntent.StartCheckOut)
        viewModel.onIntent(StayIntent.CheckOutWithoutChargeChange(true))
        assertFalse(viewModel.state.value.canConfirmCheckOut)
        assertNull(viewModel.state.value.checkOutCharge)
        viewModel.onIntent(StayIntent.CheckOutReasonChange("Paga mañana"))

        viewModel.onIntent(StayIntent.ConfirmCheckOut)

        assertEquals(StayEffect.CheckedOut("Pedro Ruiz", 101), viewModel.effects.first())
        assertEquals(ReservationState.CHECKED_OUT, reservations.reservations.value.single().state)
        assertFalse(viewModel.state.value.isOver, "checked out here, not on another device")
    }

    // ---- The orders to the room, charged with the check-out (2026-12-23)

    private val roomOrders = listOf(
        order("dinner", state = OrderState.CLOSED, destination = OrderDestination.Room(101)),
        order("drinks", destination = OrderDestination.Room(101)),
    )

    @Test
    fun theCheckOutChargesTheStayAndTheOrdersToItsRoomInOneStep() = runTest {
        orders.openOrders.value = roomOrders + order("other", destination = OrderDestination.Room(102))
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartCheckOut)
        assertEquals(114_000, viewModel.state.value.checkOutCharge)
        viewModel.onIntent(StayIntent.CheckOutMethodSelect(PaymentMethod.CASH))

        viewModel.onIntent(StayIntent.ConfirmCheckOut)

        assertEquals(StayEffect.ChargedAndCheckedOut("Pedro Ruiz", 101, 114_000), viewModel.effects.first())
        assertEquals(listOf(OrderState.PAID, OrderState.PAID, OrderState.IN_PROGRESS), orders.openOrders.value.map { it.state })
        assertEquals(ReservationState.CHECKED_OUT, reservations.reservations.value.single().state)
    }

    @Test
    fun aStayBeforeOrOnItsExpectedDayDoesNotAskTheDayTheGuestLeft() {
        val viewModel = viewModel()

        viewModel.onIntent(StayIntent.StartCheckOut)

        assertNull(viewModel.state.value.checkOutForm?.leftOn)
        assertNull(viewModel.state.value.departureDays)
    }

    @Test
    fun aStayWhoseExpectedDayPassedAsksTheDayTheGuestLeftAndChargesUpToIt() = runTest {
        // Pedro was expected to leave yesterday, after two nights from Nov 19.
        val late = pedro.copy(stay = pedro.stay.copy(checkIn = day("2026-11-19"), checkOut = day("2026-11-21")))
        reservations.reservations.value = listOf(late)
        reservations.nights.value = late.roomNights
        val viewModel = viewModel()

        viewModel.onIntent(StayIntent.StartCheckOut)
        assertEquals(day("2026-11-22"), viewModel.state.value.checkOutForm?.leftOn)
        assertEquals(300_000, viewModel.state.value.checkOutCharge)
        viewModel.onIntent(StayIntent.DepartureNightsChange(1))
        assertEquals(day("2026-11-20"), viewModel.state.value.checkOutForm?.leftOn)
        assertEquals(100_000, viewModel.state.value.checkOutCharge)
        viewModel.onIntent(StayIntent.DepartureNightsChange(9))
        assertEquals(day("2026-11-22"), viewModel.state.value.checkOutForm?.leftOn, "never after today")
        viewModel.onIntent(StayIntent.CheckOutMethodSelect(PaymentMethod.CASH))

        viewModel.onIntent(StayIntent.ConfirmCheckOut)

        assertEquals(StayEffect.ChargedAndCheckedOut("Pedro Ruiz", 101, 300_000), viewModel.effects.first())
        val stored = reservations.reservations.value.single()
        assertEquals(ReservationState.CHECKED_OUT to day("2026-11-22"), stored.state to stored.stay.checkOut)
    }

    @Test
    fun aPaidStayWithOrdersNeedsTheMethodUnlessTheyAreLeftApart() = runTest {
        reservations.reservations.value = listOf(pedro.copy(paidAmount = 100_000))
        orders.openOrders.value = roomOrders
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartCheckOut)
        assertEquals(14_000, viewModel.state.value.checkOutCharge)
        assertFalse(viewModel.state.value.canConfirmCheckOut)

        viewModel.onIntent(StayIntent.CheckOutOrderToggle("dinner"))
        assertEquals(7_000, viewModel.state.value.checkOutCharge)
        viewModel.onIntent(StayIntent.CheckOutOrderToggle("drinks"))
        assertNull(viewModel.state.value.checkOutCharge)
        assertTrue(viewModel.state.value.canConfirmCheckOut)
        viewModel.onIntent(StayIntent.CheckOutOrderToggle("drinks"))
        assertEquals(7_000, viewModel.state.value.checkOutCharge, "checked again")
        viewModel.onIntent(StayIntent.CheckOutOrderToggle("drinks"))

        viewModel.onIntent(StayIntent.ConfirmCheckOut)

        assertEquals(StayEffect.CheckedOut("Pedro Ruiz", 101), viewModel.effects.first())
        assertTrue(orders.appliedChanges.isEmpty())
    }

    @Test
    fun anAdministratorWhoDoesNotChargeLeavesTheOrdersToo() {
        orders.openOrders.value = roomOrders
        val viewModel = viewModel("admin")
        viewModel.onIntent(StayIntent.StartCheckOut)
        viewModel.onIntent(StayIntent.CheckOutWithoutChargeChange(true))
        assertNull(viewModel.state.value.checkOutCharge)
        viewModel.onIntent(StayIntent.CheckOutReasonChange("Paga la empresa"))

        viewModel.onIntent(StayIntent.ConfirmCheckOut)

        assertEquals(ReservationState.CHECKED_OUT, reservations.reservations.value.single().state)
        assertTrue(orders.appliedChanges.isEmpty())
    }

    // ---- RF-EST-01 with decision 5A of 2026-12-12

    @Test
    fun rightAfterTheCheckInThePaymentOpensOnceWithTheBalance() {
        val viewModel = viewModel(opening = StayOpening.ARRIVAL_CHARGE)

        val form = viewModel.state.value.paymentForm
        assertEquals("200000", form?.amountDigits)
        assertTrue(form!!.atArrival)
        assertNull(form.method, "the method is chosen each time")

        viewModel.onIntent(StayIntent.DismissForm)
        reservations.reservations.value = listOf(pedro.copy(notes = "Llega con mascota"))

        assertNull(viewModel.state.value.paymentForm, "\"Ahora no\" is not asked again")
    }

    @Test
    fun aStayAlreadyPaidOpensWithoutTheArrivalPayment() {
        reservations.reservations.value = listOf(pedro.copy(paidAmount = 200_000))

        assertNull(viewModel(opening = StayOpening.ARRIVAL_CHARGE).state.value.paymentForm)
    }

    @Test
    fun aStayOpenedFromTheListDoesNotStartWithThePayment() {
        assertNull(viewModel().state.value.paymentForm)
    }

    @Test
    fun aStayCheckedOutOnAnotherDeviceSaysItIsOver() {
        val viewModel = viewModel()

        reservations.reservations.value = listOf(pedro.copy(state = ReservationState.CHECKED_OUT))

        assertTrue(viewModel.state.value.isOver)
    }

    // ---- RF-EST-05 with decision 2A of the fourth PR

    @Test
    fun theNightsGoFromTomorrowUpTo30AndShowTheNewTotal() {
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartDatesChange)
        assertFalse(viewModel.state.value.canConfirmDates, "nothing changed yet")

        viewModel.onIntent(StayIntent.NightsChange(0))
        assertEquals(2, viewModel.state.value.datesForm?.nights, "arrived yesterday: tonight is the last night at least")
        viewModel.onIntent(StayIntent.NightsChange(31))
        assertEquals(30, viewModel.state.value.datesForm?.nights)

        viewModel.onIntent(StayIntent.NightsChange(3))
        assertEquals(300_000, viewModel.state.value.datesChange?.total)
        assertTrue(viewModel.state.value.canConfirmDates)
    }

    @Test
    fun anExtensionIsSavedAndSaysTheNewCheckOut() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartDatesChange)
        viewModel.onIntent(StayIntent.NightsChange(3))

        viewModel.onIntent(StayIntent.ConfirmDatesChange)

        assertEquals(StayEffect.CheckOutChanged("Pedro Ruiz", day("2026-11-24")), viewModel.effects.first())
        assertNull(viewModel.state.value.datesForm)
        assertEquals(day("2026-11-24"), reservations.reservations.value.single().stay.checkOut)
    }

    @Test
    fun aShorterStayThanWhatWasPaidWaitsForTheRefund() {
        val threeNights = pedro.copy(stay = pedro.stay.copy(checkOut = day("2026-11-24")), nightlyRates = List(3) { 100_000L })
        reservations.reservations.value = listOf(threeNights.copy(paidAmount = 300_000))
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartDatesChange)

        viewModel.onIntent(StayIntent.NightsChange(2))

        assertEquals(100_000, viewModel.state.value.datesCredit)
        assertFalse(viewModel.state.value.canConfirmDates)
    }

    // ---- RF-EST-06 with decision 3A of the fourth PR

    @Test
    fun receptionChoosesAmongTheDisponibleRooms() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartRoomChange)

        assertIs<RoomSearch.Found>(viewModel.state.value.roomForm?.search)
        assertEquals(listOf(102), viewModel.state.value.roomChoices.map { it.room.number })
        viewModel.onIntent(StayIntent.RoomSelect("r-102"))
        assertFalse(viewModel.state.value.needsHandoverReason)

        viewModel.onIntent(StayIntent.ConfirmRoomChange)

        assertEquals(StayEffect.RoomChanged("Pedro Ruiz", 102), viewModel.effects.first())
        assertEquals(102, reservations.reservations.value.single().roomNumber)
    }

    @Test
    fun anAdministratorHandsOverARoomBeingCleanedWithAReason() {
        val viewModel = viewModel("admin")
        viewModel.onIntent(StayIntent.StartRoomChange)
        assertEquals(listOf(102, 103), viewModel.state.value.roomChoices.map { it.room.number })

        viewModel.onIntent(StayIntent.RoomSelect("r-103"))
        assertTrue(viewModel.state.value.needsHandoverReason)
        assertFalse(viewModel.state.value.canConfirmRoomChange)
        viewModel.onIntent(StayIntent.RoomChangeReasonChange("Aire dañado"))
        assertTrue(viewModel.state.value.canConfirmRoomChange)
    }

    // ---- Redesign of 2026-12-26: from the board, the stay opens ready to charge

    @Test
    fun fromTheBoardTheCheckOutOpensOnceAndWithoutAMethod() {
        val viewModel = viewModel(opening = StayOpening.CHECK_OUT)

        assertEquals(CheckOutForm(), viewModel.state.value.checkOutForm)
        assertFalse(viewModel.state.value.canConfirmCheckOut, "nothing is charged until the method is chosen")

        viewModel.onIntent(StayIntent.DismissForm)
        reservations.reservations.value = reservations.reservations.value.map { it.copy(notes = "Llega tarde") }

        assertNull(viewModel.state.value.checkOutForm)
    }
}
