package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.OrderActionError
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDestination
import com.peakdevcol.project.hotelmanagement.domain.model.OrderState
import com.peakdevcol.project.hotelmanagement.domain.model.OrderStateChange
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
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
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.order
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
    private val dinner = order("dinner", state = OrderState.CLOSED, destination = OrderDestination.Room(101))
    private val drinks = order("drinks", destination = OrderDestination.Room(101))
    private val orders = FakeOrderRepository().apply { openOrders.value = listOf(dinner, drinks) }
    private val checkOuts = FakeCheckOutRepository(reservations, rooms)
    private val preparer = CheckInPreparer(FakeAuthRepository("reception"), FakeUserRepository(employee("reception", "Carlos Gómez", area = UserArea.RECEPTION)), FakeGuestRepository())
    private val changeCheckOut = ChangeCheckOutUseCase(
        preparer,
        StayPlanner(rooms, FakeRoomTypeRepository(), FakeTaxRepository(), reservations, settings, clock),
        settings,
        FakeStayChangeRepository(reservations, rooms),
        clock,
    )
    private val chargeAndCheckOut = ChargeAndCheckOutUseCase(
        settingsRepository = settings,
        chargeStay = ChargeStayUseCase(RegisterStayPaymentUseCase(preparer, payments, clock), ChargeOrderUseCase(FakeAuthRepository("reception"), orders)),
        checkOut = CheckOutUseCase(preparer, settings, checkOuts, DepartureCleaningPlanner(FakeRoomTaskRepository(), FakeChecklistTemplateRepository()), changeCheckOut, clock),
        changeCheckOut = changeCheckOut,
        clock = clock,
    )

    @Test
    fun theBalanceOfTheNightsSpentIsChargedAndTheGuestLeaves() = runTest {
        val charged = chargeAndCheckOut(pedro, PaymentMethod.TRANSFER, expected = 100_000).getOrThrow()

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

        assertEquals(ReservationError.InvalidPaymentAmount, chargeAndCheckOut(paid, PaymentMethod.CASH, expected = 0).exceptionOrNull())
        assertTrue(payments.payments.isEmpty())
        assertEquals(ReservationState.CHECKED_IN, reservations.reservations.value.single().state)
    }

    @Test
    fun aPaymentThatFailsChecksNobodyOut() = runTest {
        payments.failure = ReservationError.Changed

        assertEquals(ReservationError.Changed, chargeAndCheckOut(pedro, PaymentMethod.CASH, expected = 100_000).exceptionOrNull())
        assertEquals(ReservationState.CHECKED_IN, reservations.reservations.value.single().state)
    }

    @Test
    fun aCheckOutThatFailsAfterThePaymentLeavesTheStayPaid() = runTest {
        checkOuts.failure = ReservationError.Unknown

        val error = chargeAndCheckOut(pedro, PaymentMethod.CASH, expected = 100_000).exceptionOrNull()

        assertEquals(ReservationError.PaidButNotCheckedOut(100_000, ReservationError.Unknown), error)
        val stored = reservations.reservations.value.single()
        assertEquals(ReservationState.CHECKED_IN, stored.state)
        assertEquals(100_000, stored.paidAmount)
        assertEquals(1, payments.payments.size)
    }

    // ---- The orders to the room, charged in the same step (2026-12-23)

    private fun stateOf(orderId: String) = orders.openOrders.value.first { it.id == orderId }.state

    @Test
    fun theOrdersToTheRoomAreChargedWithTheStayEachWithItsOwnPayment() = runTest {
        val charged = chargeAndCheckOut(pedro, PaymentMethod.TRANSFER, expected = 114_000, listOf(dinner, drinks)).getOrThrow()

        assertEquals(114_000, charged.amount, "one night and two orders of 7.000 pesos")
        assertEquals(100_000, payments.payments.single().amount, "the lodging stays apart from the orders")
        assertEquals(
            listOf("dinner" to OrderStateChange.Pay("reception", PaymentMethod.TRANSFER, tipAmount = 0, expectedAmount = 7_000), "drinks" to OrderStateChange.Pay("reception", PaymentMethod.TRANSFER, tipAmount = 0, expectedAmount = 7_000)),
            orders.appliedChanges.filter { it.second is OrderStateChange.Pay },
        )
        assertEquals(ReservationState.CHECKED_OUT, reservations.reservations.value.single().state)
    }

    @Test
    fun aPaidStayStillChargesItsOrders() = runTest {
        val paid = pedro.copy(paidAmount = 100_000)
        reservations.reservations.value = listOf(paid)

        assertEquals(14_000, chargeAndCheckOut(paid, PaymentMethod.CASH, expected = 14_000, listOf(dinner, drinks)).getOrThrow().amount)
        assertTrue(payments.payments.isEmpty())
        assertEquals(ReservationState.CHECKED_OUT, reservations.reservations.value.single().state)
    }

    @Test
    fun anOrderLeftApartIsNotTouched() = runTest {
        chargeAndCheckOut(pedro, PaymentMethod.CASH, expected = 107_000, listOf(dinner)).getOrThrow()

        assertEquals(OrderState.PAID, stateOf("dinner"))
        assertEquals(OrderState.IN_PROGRESS, stateOf("drinks"))
    }

    @Test
    fun anOrderPaidOnAnotherDeviceStopsTheCheckOutAndSaysWhatWasCharged() = runTest {
        orders.openOrders.value = listOf(dinner, drinks.copy(state = OrderState.PAID))

        val error = chargeAndCheckOut(pedro, PaymentMethod.CASH, expected = 114_000, listOf(dinner, drinks)).exceptionOrNull()

        assertEquals(ReservationError.PaidButNotCheckedOut(107_000, ReservationError.OrdersChanged), error)
        assertEquals(ReservationState.CHECKED_IN, reservations.reservations.value.single().state)
    }

    @Test
    fun anOrderThatFailsBeforeAnyPaymentSaysOnlyWhy() = runTest {
        val paid = pedro.copy(paidAmount = 100_000)
        reservations.reservations.value = listOf(paid)
        orders.changeFailure = OrderActionError.NoConnection

        assertEquals(ReservationError.NoConnection, chargeAndCheckOut(paid, PaymentMethod.CASH, expected = 7_000, listOf(dinner)).exceptionOrNull())
        assertEquals(ReservationState.CHECKED_IN, reservations.reservations.value.single().state)
    }

    @Test
    fun aStayPaymentThatFailsChargesNoOrder() = runTest {
        payments.failure = ReservationError.Changed

        assertEquals(ReservationError.Changed, chargeAndCheckOut(pedro, PaymentMethod.CASH, expected = 107_000, listOf(dinner)).exceptionOrNull())
        assertTrue(orders.appliedChanges.isEmpty())
    }

    @Test
    fun aCreditToRefundChargesNoOrder() = runTest {
        val paidMore = pedro.copy(paidAmount = 200_000)
        reservations.reservations.value = listOf(paidMore)

        assertEquals(ReservationError.CreditToRefund(100_000), chargeAndCheckOut(paidMore, PaymentMethod.CASH, expected = 7_000, listOf(dinner)).exceptionOrNull())
        assertTrue(orders.appliedChanges.isEmpty())
    }

    // ---- Only what the button says is charged (2026-12-26)

    @Test
    fun anAmountThatIsNoLongerTheOneOfTheButtonChargesNothing() = runTest {
        assertEquals(ReservationError.ChargeChanged, chargeAndCheckOut(pedro, PaymentMethod.CASH, expected = 107_001, listOf(dinner)).exceptionOrNull())

        assertTrue(payments.payments.isEmpty())
        assertTrue(orders.appliedChanges.isEmpty())
        assertEquals(ReservationState.CHECKED_IN, reservations.reservations.value.single().state)
    }

    @Test
    fun anOrderThatGrewOnAnotherDeviceIsNotCharged() = runTest {
        orders.openOrders.value = listOf(dinner.copy(products = dinner.products + dinner.products), drinks)

        val error = chargeAndCheckOut(pedro, PaymentMethod.CASH, expected = 107_000, listOf(dinner)).exceptionOrNull()

        assertEquals(ReservationError.PaidButNotCheckedOut(100_000, ReservationError.OrdersChanged), error)
        assertEquals(OrderState.CLOSED, stateOf("dinner"))
        assertEquals(ReservationState.CHECKED_IN, reservations.reservations.value.single().state)
    }

    @Test
    fun aCheckOutThatFailsAfterTheStayAndTheOrdersSaysEverythingCharged() = runTest {
        checkOuts.failure = ReservationError.NoConnection

        val error = chargeAndCheckOut(pedro, PaymentMethod.CASH, expected = 114_000, listOf(dinner, drinks)).exceptionOrNull()

        assertEquals(ReservationError.PaidButNotCheckedOut(114_000, ReservationError.NoConnection), error)
        assertEquals(listOf(OrderState.PAID, OrderState.PAID), listOf(stateOf("dinner"), stateOf("drinks")))
    }
}
