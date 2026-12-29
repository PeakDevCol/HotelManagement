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
import com.peakdevcol.project.hotelmanagement.domain.model.OrderActionError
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
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChargeStayUseCase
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
import kotlin.time.Clock
import kotlin.time.Instant

/** RF-EST-05 to RF-EST-07, RF-EST-09 and decision 10A of M12: the screen of a stay. */
class StayViewModelTest : MainDispatcherTest() {
    private var now = Instant.parse("2026-11-22T15:00:00Z")
    private val clock = object : Clock {
        override fun now(): Instant = now
    }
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
        val chargeStay = ChargeStayUseCase(RegisterStayPaymentUseCase(preparer, payments, clock), ChargeOrderUseCase(FakeAuthRepository(userId), orders))
        val changeCheckOut = ChangeCheckOutUseCase(preparer, planner, settings, changes, clock)
        val checkOut = CheckOutUseCase(preparer, settings, checkOuts, DepartureCleaningPlanner(FakeRoomTaskRepository(), FakeChecklistTemplateRepository()), changeCheckOut, clock)
        return StayViewModel(
            reservationId = "pedro",
            opening = opening,
            observeStay = ObserveStayUseCase(preparer, reservations, orders, settings, clock),
            loadReservationHistory = LoadReservationHistoryUseCase(reservations, users),
            chargeStay = chargeStay,
            registerRefund = RegisterRefundUseCase(preparer, payments, clock),
            checkOut = checkOut,
            chargeAndCheckOut = ChargeAndCheckOutUseCase(settings, chargeStay, checkOut, changeCheckOut, clock),
            findAvailableRooms = FindAvailableRoomsUseCase(FindFreeRoomsUseCase(rooms, types, FakeTaxRepository(), reservations, settings, clock)),
            changeCheckOut = changeCheckOut,
            changeRoom = ChangeRoomUseCase(preparer, rooms, types, planner, settings, changes, DepartureCleaningPlanner(FakeRoomTaskRepository(), FakeChecklistTemplateRepository()), clock),
        ).also { it.state.shown() }
    }

    /** Pedro has a night ahead, so his check-out is asked for and its notice accepted. */
    private fun StayViewModel.leaveToday() {
        onIntent(StayIntent.StartCheckOut)
        onIntent(StayIntent.ConfirmEarlyCheckOut)
    }

    /** With nothing to charge, the check-out is confirmed in its dialog. */
    private fun StayViewModel.checkOutConfirming() {
        onIntent(StayIntent.ConfirmCheckOut)
        assertTrue(state.value.isConfirmingCheckOut)
        onIntent(StayIntent.ConfirmCheckOut)
    }

    private val leavingToday = pedro.copy(stay = pedro.stay.copy(checkOut = day("2026-11-22")), nightlyRates = listOf(100_000))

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

    // ---- Decision of 2026-12-29: a payment charges the orders to the room too, without the check-out

    private val dinner = order("dinner", state = OrderState.CLOSED, destination = OrderDestination.Room(101))
    private val drinks = order("drinks", destination = OrderDestination.Room(101))

    private fun stateOf(orderId: String) = orders.openOrders.value.first { it.id == orderId }.state

    @Test
    fun aPaymentChargesTheStayAndItsOrdersAndTheGuestStays() = runTest {
        orders.openOrders.value = listOf(dinner, drinks)
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartPayment)
        assertEquals(214_000, viewModel.state.value.paymentTotal, "two nights and two orders of 7.000 pesos")
        viewModel.onIntent(StayIntent.PaymentMethodSelect(PaymentMethod.CASH))

        viewModel.onIntent(StayIntent.ConfirmPayment)

        assertEquals(StayEffect.Paid("Pedro Ruiz", 214_000), viewModel.effects.first())
        assertEquals(listOf(OrderState.PAID, OrderState.PAID), listOf(stateOf("dinner"), stateOf("drinks")))
        val stored = reservations.reservations.value.single()
        assertEquals(200_000, stored.paidAmount, "the orders are not lodging")
        assertEquals(ReservationState.CHECKED_IN, stored.state)
    }

    @Test
    fun aPartialPaymentLeavesAnOrderApart() {
        orders.openOrders.value = listOf(dinner, drinks)
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartPayment)
        viewModel.onIntent(StayIntent.PaymentAmountChange("50000"))
        viewModel.onIntent(StayIntent.PaymentOrderToggle("drinks"))
        viewModel.onIntent(StayIntent.PaymentMethodSelect(PaymentMethod.CASH))
        assertEquals(57_000, viewModel.state.value.paymentTotal)

        viewModel.onIntent(StayIntent.ConfirmPayment)

        assertEquals(OrderState.PAID, stateOf("dinner"))
        assertEquals(OrderState.IN_PROGRESS, stateOf("drinks"))
        assertEquals(50_000, reservations.reservations.value.single().paidAmount)
    }

    @Test
    fun withTheStayPaidItsOrdersAreStillPaidWithoutTheCheckOut() {
        reservations.reservations.value = listOf(pedro.copy(paidAmount = 200_000))
        orders.openOrders.value = listOf(dinner)
        val viewModel = viewModel()
        assertTrue(viewModel.state.value.canPay)
        viewModel.onIntent(StayIntent.StartPayment)
        viewModel.onIntent(StayIntent.PaymentMethodSelect(PaymentMethod.CASH))
        assertEquals(7_000, viewModel.state.value.paymentTotal)

        viewModel.onIntent(StayIntent.PaymentOrderToggle("dinner"))
        assertFalse(viewModel.state.value.canConfirmPayment, "nothing is left to charge")
        viewModel.onIntent(StayIntent.PaymentOrderToggle("dinner"))
        viewModel.onIntent(StayIntent.ConfirmPayment)

        assertEquals(OrderState.PAID, stateOf("dinner"))
        assertEquals(ReservationState.CHECKED_IN, reservations.reservations.value.single().state)
    }

    @Test
    fun anOrderThatFailsAfterTheStayWasPaidIsTriedAgainWithoutPayingTheStayTwice() {
        orders.openOrders.value = listOf(dinner)
        orders.changeFailure = OrderActionError.NoConnection
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartPayment)
        viewModel.onIntent(StayIntent.PaymentAmountChange("50000"))
        viewModel.onIntent(StayIntent.PaymentMethodSelect(PaymentMethod.CASH))

        viewModel.onIntent(StayIntent.ConfirmPayment)

        assertEquals(ReservationError.PartlyCharged(50_000, ReservationError.NoConnection), viewModel.state.value.paymentForm?.error)
        assertEquals(7_000, viewModel.state.value.paymentTotal, "only the order is left")

        orders.changeFailure = null
        viewModel.onIntent(StayIntent.ConfirmPayment)

        assertEquals(OrderState.PAID, stateOf("dinner"))
        assertEquals(50_000, reservations.reservations.value.single().paidAmount)
    }

    @Test
    fun theChargeOfTheArrivalLeavesOutTheOrdersOfAnEarlierGuest() {
        orders.openOrders.value = listOf(dinner)
        val state = viewModel(opening = StayOpening.ARRIVAL_CHARGE).state.value

        assertTrue(state.payableOrders.isEmpty())
        assertEquals(200_000, state.paymentTotal)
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
        viewModel.leaveToday()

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
        viewModel.leaveToday()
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
        viewModel.leaveToday()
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
        viewModel.checkOutConfirming()

        assertEquals(ReservationState.CHECKED_OUT, reservations.reservations.value.single().state)
    }

    @Test
    fun anAdministratorLetsAGuestLeaveOwingWithAReasonAndTheScreenCloses() = runTest {
        val viewModel = viewModel("admin")
        viewModel.leaveToday()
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
        viewModel.leaveToday()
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

        viewModel.leaveToday()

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

        viewModel.leaveToday()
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
        viewModel.leaveToday()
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

        viewModel.checkOutConfirming()

        assertEquals(StayEffect.CheckedOut("Pedro Ruiz", 101), viewModel.effects.first())
        assertTrue(orders.appliedChanges.isEmpty())
    }

    @Test
    fun anAdministratorWhoDoesNotChargeLeavesTheOrdersToo() {
        orders.openOrders.value = roomOrders
        val viewModel = viewModel("admin")
        viewModel.leaveToday()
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

    // ---- RF-EST-06

    @Test
    fun receptionChoosesAmongTheDisponibleRooms() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartRoomChange)

        assertIs<RoomSearch.Found>(viewModel.state.value.roomForm?.search)
        assertEquals(listOf(102), viewModel.state.value.roomChoices.map { it.room.number })
        viewModel.onIntent(StayIntent.RoomSelect("r-102"))

        viewModel.onIntent(StayIntent.ConfirmRoomChange)

        assertEquals(StayEffect.RoomChanged("Pedro Ruiz", 102), viewModel.effects.first())
        assertEquals(102, reservations.reservations.value.single().roomNumber)
    }

    // Decision of 2026-12-27: before, an administrator also chose among the rooms to be cleaned.
    @Test
    fun anAdministratorChoosesAmongTheSameRooms() {
        val viewModel = viewModel("admin")
        viewModel.onIntent(StayIntent.StartRoomChange)

        assertEquals(listOf(102), viewModel.state.value.roomChoices.map { it.room.number })
        assertFalse(viewModel.state.value.canConfirmRoomChange)

        viewModel.onIntent(StayIntent.RoomSelect("r-103"))
        assertFalse(viewModel.state.value.canConfirmRoomChange)
        viewModel.onIntent(StayIntent.RoomSelect("r-102"))
        assertTrue(viewModel.state.value.canConfirmRoomChange)
    }

    // ---- Redesign of 2026-12-26: one figure and one button

    @Test
    fun aGuestWhoLeavesTodayShowsReadyToChargeAndWithoutAMethod() {
        reservations.reservations.value = listOf(leavingToday)
        orders.openOrders.value = roomOrders

        listOf(StayOpening.DETAIL, StayOpening.CHECK_OUT).forEach { opening ->
            val state = viewModel(opening = opening).state.value

            assertEquals(CheckOutForm(), state.checkOutForm)
            assertEquals(114_000, state.amountDue)
            assertEquals(114_000, state.checkOutCharge)
            assertFalse(state.canConfirmCheckOut, "nothing is charged until the method is chosen")
        }
    }

    @Test
    fun aGuestWithNightsAheadShowsNoCheckOutUntilTheNoticeIsAccepted() {
        orders.openOrders.value = roomOrders
        val viewModel = viewModel()
        assertTrue(viewModel.state.value.isStayingOn)
        assertEquals(214_000, viewModel.state.value.amountDue, "the two nights and the orders")
        viewModel.onIntent(StayIntent.CheckOutMethodSelect(PaymentMethod.CASH))
        viewModel.onIntent(StayIntent.ConfirmCheckOut)
        assertEquals(ReservationState.CHECKED_IN, reservations.reservations.value.single().state)

        viewModel.onIntent(StayIntent.StartCheckOut)
        assertTrue(viewModel.state.value.isEarlyNoticeOpen)
        assertNull(viewModel.state.value.checkOutCharge)
        viewModel.onIntent(StayIntent.DismissForm)
        assertFalse(viewModel.state.value.isEarlyNoticeOpen)
        assertTrue(viewModel.state.value.isStayingOn)

        viewModel.leaveToday()
        assertEquals(114_000, viewModel.state.value.amountDue, "one night and the orders")
        viewModel.onIntent(StayIntent.CancelEarlyCheckOut)
        assertTrue(viewModel.state.value.isStayingOn)
        assertEquals(214_000, viewModel.state.value.amountDue)
    }

    @Test
    fun askedForFromTheBoardAnEarlyCheckOutOpensItsNoticeOnce() {
        val viewModel = viewModel(opening = StayOpening.CHECK_OUT)
        assertTrue(viewModel.state.value.isEarlyNoticeOpen)

        viewModel.onIntent(StayIntent.DismissForm)
        reservations.reservations.value = reservations.reservations.value.map { it.copy(notes = "Llega tarde") }

        assertFalse(viewModel.state.value.isEarlyNoticeOpen)
    }

    @Test
    fun withNothingToChargeOneTouchOnlyAsks() = runTest {
        reservations.reservations.value = listOf(leavingToday.copy(paidAmount = 100_000))
        val viewModel = viewModel()

        viewModel.onIntent(StayIntent.ConfirmCheckOut)
        assertTrue(viewModel.state.value.isConfirmingCheckOut)
        assertEquals(ReservationState.CHECKED_IN, reservations.reservations.value.single().state)
        viewModel.onIntent(StayIntent.DismissForm)
        assertFalse(viewModel.state.value.isConfirmingCheckOut)

        viewModel.checkOutConfirming()
        assertEquals(StayEffect.CheckedOut("Pedro Ruiz", 101), viewModel.effects.first())
    }

    @Test
    fun anOrderThatArrivesWhileConfirmingIsChargedInsteadOfLeft() {
        reservations.reservations.value = listOf(leavingToday.copy(paidAmount = 100_000))
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.ConfirmCheckOut)

        orders.openOrders.value = roomOrders.take(1)
        assertFalse(viewModel.state.value.isConfirmingCheckOut)
        viewModel.onIntent(StayIntent.ConfirmCheckOut)

        assertEquals(ReservationState.CHECKED_IN, reservations.reservations.value.single().state, "the order needs its method")
        assertEquals(7_000, viewModel.state.value.checkOutCharge)
    }

    @Test
    fun aSecondTouchOfTheButtonChargesNothingMore() = runTest {
        reservations.reservations.value = listOf(leavingToday)
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.CheckOutMethodSelect(PaymentMethod.CASH))

        repeat(2) { viewModel.onIntent(StayIntent.ConfirmCheckOut) }

        assertEquals(100_000, reservations.reservations.value.single().paidAmount)
        assertEquals(1, reservations.events["pedro"].orEmpty().count { it.type == ReservationEventType.PAYMENT })
        assertFalse(viewModel.state.value.canConfirmCheckOut)
    }

    @Test
    fun aScreenLeftOpenSinceYesterdayChargesNothingAndShowsTheNewFigure() {
        val threeNights = pedro.copy(stay = pedro.stay.copy(checkOut = day("2026-11-24")), nightlyRates = List(3) { 100_000L })
        reservations.reservations.value = listOf(threeNights)
        val viewModel = viewModel()
        viewModel.leaveToday()
        viewModel.onIntent(StayIntent.CheckOutMethodSelect(PaymentMethod.CASH))
        assertEquals(100_000, viewModel.state.value.checkOutCharge)

        now = Instant.parse("2026-11-23T15:00:00Z")
        viewModel.onIntent(StayIntent.ConfirmCheckOut)

        val state = viewModel.state.value
        assertEquals(ReservationError.ChargeChanged, state.checkOutForm?.error)
        assertEquals(200_000, state.checkOutCharge)
        assertEquals(0, state.reservation?.paidAmount)
    }

    @Test
    fun aPartialPaymentLeavesTheCheckOutOnTheScreenWithTheRestAndWithoutAMethod() {
        reservations.reservations.value = listOf(leavingToday)
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.CheckOutMethodSelect(PaymentMethod.CASH))
        viewModel.onIntent(StayIntent.StartPayment)
        viewModel.onIntent(StayIntent.PaymentAmountChange("40000"))
        viewModel.onIntent(StayIntent.PaymentMethodSelect(PaymentMethod.TRANSFER))

        viewModel.onIntent(StayIntent.ConfirmPayment)

        val state = viewModel.state.value
        assertNull(state.paymentForm)
        assertEquals(60_000, state.checkOutCharge)
        assertNull(state.checkOutForm?.method, "the method is chosen each time")
        assertEquals(listOf(40_000L), state.account?.payments?.map { it.amount })
    }

    @Test
    fun aPaymentBeforeLeavingEarlyIsNoMoreThanTheShorterStay() {
        val viewModel = viewModel()
        viewModel.leaveToday()

        viewModel.onIntent(StayIntent.StartPayment)

        assertEquals("100000", viewModel.state.value.paymentForm?.amountDigits)
        viewModel.onIntent(StayIntent.PaymentMethodSelect(PaymentMethod.CASH))
        viewModel.onIntent(StayIntent.PaymentAmountChange("100001"))
        assertFalse(viewModel.state.value.canConfirmPayment)
    }

    @Test
    fun aCreditStopsTheCheckOutUntilItIsRefunded() = runTest {
        reservations.reservations.value = listOf(pedro.copy(paidAmount = 200_000))
        orders.openOrders.value = roomOrders
        val viewModel = viewModel("admin")
        viewModel.leaveToday()
        assertEquals(100_000, viewModel.state.value.creditToRefund)
        assertNull(viewModel.state.value.checkOutCharge)
        assertFalse(viewModel.state.value.canConfirmCheckOut)

        viewModel.onIntent(StayIntent.StartRefund)
        viewModel.onIntent(StayIntent.RefundMethodSelect(PaymentMethod.CASH))
        viewModel.onIntent(StayIntent.RefundReasonChange("Sale antes"))
        viewModel.onIntent(StayIntent.ConfirmRefund)

        assertEquals(0, viewModel.state.value.creditToRefund)
        assertEquals(14_000, viewModel.state.value.checkOutCharge, "only the orders are left")
    }

    @Test
    fun extendingAStayThatLeavesTodayTakesTheCheckOutOffTheScreen() {
        reservations.reservations.value = listOf(leavingToday)
        reservations.nights.value = leavingToday.roomNights
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.StartDatesChange)
        viewModel.onIntent(StayIntent.NightsChange(2))

        viewModel.onIntent(StayIntent.ConfirmDatesChange)

        assertTrue(viewModel.state.value.isStayingOn)
    }

    @Test
    fun onlyAnAdministratorIsOfferedToLeaveWithoutCharging() {
        reservations.reservations.value = listOf(leavingToday)
        assertFalse(viewModel().state.value.canLeaveWithoutCharge)

        val viewModel = viewModel("admin")
        assertTrue(viewModel.state.value.canLeaveWithoutCharge)
        viewModel.onIntent(StayIntent.CheckOutWithoutChargeChange(true))
        viewModel.onIntent(StayIntent.CheckOutReasonChange("Paga la empresa"))
        viewModel.onIntent(StayIntent.DismissForm)

        assertEquals(CheckOutForm(), viewModel.state.value.checkOutForm, "closed, the button charges again")
        assertEquals(100_000, viewModel.state.value.checkOutCharge)
    }

    @Test
    fun anOrderLeftAsideStaysAsideWhenAnotherArrives() {
        reservations.reservations.value = listOf(leavingToday)
        orders.openOrders.value = roomOrders.take(1)
        val viewModel = viewModel()
        viewModel.onIntent(StayIntent.CheckOutOrderToggle("dinner"))
        assertEquals(100_000, viewModel.state.value.amountDue)

        orders.openOrders.value = roomOrders

        assertEquals(107_000, viewModel.state.value.amountDue)
        assertEquals(listOf("drinks"), viewModel.state.value.account?.orders?.map { it.id })
    }
}
