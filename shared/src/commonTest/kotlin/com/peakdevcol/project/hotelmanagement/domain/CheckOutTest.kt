package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.usecase.ChangeCheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.StayPlanner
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
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.checkOutBlockerOf
import com.peakdevcol.project.hotelmanagement.domain.model.departingOn
import com.peakdevcol.project.hotelmanagement.domain.model.taxOfRefund
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInPreparer
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveStayUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterRefundUseCase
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import com.peakdevcol.project.hotelmanagement.domain.model.NotDoneReason
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.fakes.cleaning
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/** RF-EST-07 with decisions 9A and 10A of M12 and 3A and 4A of its third PR. */
class CheckOutTest {
    // 10:00 a. m. of Nov 22 in Colombia.
    private val clock = clockAt("2026-11-22T15:00:00Z")
    private val settings = FakeSettingsRepository()
    private val users = FakeUserRepository(employee("admin", "Laura Méndez", UserType.ADMIN), employee("reception", "Carlos Gómez", area = UserArea.RECEPTION))
    private val roomTasks = FakeRoomTaskRepository()

    /** Three nights of $119.000 with 19 % included, from today. */
    private val threeNights = reservation("ana", roomId = "r-204", checkIn = "2026-11-22", checkOut = "2026-11-25", rate = 119_000)
        .copy(taxAmount = 57_000, state = ReservationState.CHECKED_IN)
    private val rooms = FakeRoomRepository(room("r-204", 204).copy(occupancy = Occupancy.OCCUPIED, stayReservationId = "ana"))
    private val reservations = FakeReservationRepository(threeNights)
    private val checkOuts = FakeCheckOutRepository(reservations, rooms)
    private val stayPayments = FakeStayPaymentRepository(reservations)

    private fun preparer(userId: String) = CheckInPreparer(FakeAuthRepository(userId), users, FakeGuestRepository())

    private fun checkOut(userId: String = "reception") = CheckOutUseCase(
        preparer(userId),
        settings,
        checkOuts,
        DepartureCleaningPlanner(roomTasks, FakeChecklistTemplateRepository()),
        ChangeCheckOutUseCase(preparer(userId), StayPlanner(rooms, FakeRoomTypeRepository(), FakeTaxRepository(), reservations, settings, clock), settings, FakeStayChangeRepository(reservations, rooms), clock),
        clock,
    )

    private fun refund(userId: String = "admin") = RegisterRefundUseCase(preparer(userId), stayPayments, clock)

    private fun stored() = reservations.reservations.value.single()

    // ---- Decision 9A: leaving early

    @Test
    fun leavingBeforeTheExpectedDayShortensTheStayToTodayWithOneNightAtLeast() {
        val departed = threeNights.departingOn(day("2026-11-22"))

        assertEquals(day("2026-11-23"), departed.stay.checkOut, "the guest arrived today: one night")
        assertEquals(119_000, departed.total)
        assertEquals(19_000, departed.taxAmount)
        val laterArrival = threeNights.copy(stay = threeNights.stay.copy(checkIn = day("2026-11-20"), checkOut = day("2026-11-25")), nightlyRates = List(5) { 119_000L })
        assertEquals(day("2026-11-22"), laterArrival.departingOn(day("2026-11-22")).stay.checkOut, "two nights used, leaving this morning")
    }

    @Test
    fun leavingOnTheExpectedDayOrLaterKeepsTheStay() {
        assertSame(threeNights, threeNights.departingOn(day("2026-11-25")))
        assertSame(threeNights, threeNights.departingOn(day("2026-11-27")), "decision 3A: the extra nights are not charged")
    }

    @Test
    fun whatStopsTheCheckOutIsMoneyToGiveBackOrToCollect() {
        val paidAll = threeNights.copy(paidAmount = 357_000, paidTaxAmount = 57_000)

        assertEquals(CheckOutBlocker.Credit(238_000), checkOutBlockerOf(paidAll.departingOn(day("2026-11-22"))))
        assertEquals(CheckOutBlocker.Balance(357_000), checkOutBlockerOf(threeNights))
        assertNull(checkOutBlockerOf(paidAll))
    }

    // ---- RF-EST-07

    @Test
    fun theCheckOutFreesTheRoomToBeCleanedAndReleasesTheNightsLeft() = runTest {
        val settled = threeNights.copy(paidAmount = 119_000, paidTaxAmount = 19_000)
        reservations.reservations.value = listOf(settled)

        val checkedOut = checkOut()(settled).getOrThrow()

        assertEquals(ReservationState.CHECKED_OUT, checkedOut.state)
        assertEquals("reception", checkedOut.checkedOutBy)
        assertEquals(listOf("r-204_2026-11-22"), reservations.nights.value.map { it.id })
        val freed = rooms.rooms.value.single()
        assertEquals(Occupancy.VACANT, freed.occupancy)
        assertEquals(Housekeeping.DIRTY, freed.housekeeping)
        assertNull(freed.stayReservationId)
        assertNull(freed.expectedCheckOutDate)
        val event = reservations.events.getValue("ana").single()
        assertEquals(ReservationEventType.CHECKED_OUT, event.type)
        assertEquals(3, event.before?.stay?.nightCount)
        assertEquals(1, event.after?.stay?.nightCount)
    }

    @Test
    fun withSomethingToPayOnlyAnAdministratorLetsTheGuestLeaveWithAReason() = runTest {
        assertEquals(ReservationError.BalanceNotSettled(119_000), checkOut()(threeNights).exceptionOrNull())
        assertEquals(ReservationError.BlankReason, checkOut("admin")(threeNights).exceptionOrNull())

        checkOut("admin")(threeNights, "  Paga mañana por transferencia  ").getOrThrow()

        assertEquals("Paga mañana por transferencia", reservations.events.getValue("ana").single().reason)
    }

    @Test
    fun aGuestWhoPaidMoreThanTheShorterStayIsRefundedFirst() = runTest {
        val paidAll = threeNights.copy(paidAmount = 357_000, paidTaxAmount = 57_000)
        reservations.reservations.value = listOf(paidAll)

        assertEquals(ReservationError.CreditToRefund(238_000), checkOut()(paidAll).exceptionOrNull())

        val refunded = refund()(paidAll, 238_000, PaymentMethod.CASH, "Sale antes").getOrThrow()
        assertEquals(119_000, refunded.paidAmount)
        assertEquals(19_000, refunded.paidTaxAmount, "the tax left is the tax of the night that stays")
        assertEquals(ReservationState.CHECKED_OUT, checkOut()(refunded).getOrThrow().state)
    }

    // ---- Decision 10A with 4A of the third PR

    @Test
    fun aRefundIsANegativePaymentWithItsTaxRoundedUp() = runTest {
        val paid = threeNights.copy(paidAmount = 200_000, paidTaxAmount = 31_932)
        reservations.reservations.value = listOf(paid)

        refund()(paid, 100_000, PaymentMethod.TRANSFER, "Pago registrado dos veces").getOrThrow()

        val payment = stayPayments.payments.single()
        assertEquals(-100_000, payment.amount)
        assertEquals(-15_967, payment.taxAmount, "100.000 × 57.000 / 357.000 is 15.966,4, rounded up")
        val event = reservations.events.getValue("ana").single()
        assertEquals(ReservationEventType.REFUND, event.type)
        assertEquals("Pago registrado dos veces", event.reason)
        assertEquals(15_965, stored().paidTaxAmount)
    }

    @Test
    fun aRefundIsFromOnePesoUpToWhatWasPaidWithAReasonAndOnlyByAnAdministrator() = runTest {
        val paid = threeNights.copy(paidAmount = 100_000, paidTaxAmount = 15_966)
        reservations.reservations.value = listOf(paid)

        assertEquals(ReservationError.NotAllowed, refund("reception")(paid, 1_000, PaymentMethod.CASH, "Error").exceptionOrNull())
        assertEquals(ReservationError.BlankReason, refund()(paid, 1_000, PaymentMethod.CASH, " ").exceptionOrNull())
        assertEquals(ReservationError.InvalidRefundAmount, refund()(paid, 100_001, PaymentMethod.CASH, "Error").exceptionOrNull())
        assertEquals(15_966, paid.taxOfRefund(100_000), "giving back everything gives back all the tax")
    }

    // ---- The stay screen

    @Test
    fun theStayComesWithTheOpenOrdersToItsRoomAndEndsWithTheCheckOut() = runTest {
        val orders = FakeOrderRepository().apply {
            openOrders.value = listOf(
                order("o1", destination = OrderDestination.Room(204), state = OrderState.CLOSED),
                order("o2", destination = OrderDestination.Room(305)),
                order("o3", destination = OrderDestination.Table(204)),
            )
        }
        val observe = ObserveStayUseCase(preparer("reception"), reservations, orders, settings, clock)

        val view = observe("ana").first()!!
        assertEquals(listOf("o1"), view.unpaidOrders.map { it.id })
        assertEquals(1, view.departure.stay.nightCount)

        checkOut("admin")(threeNights, "Prueba").getOrThrow()
        assertNull(observe("ana").first(), "a stay checked out is no longer in the hotel")
    }

    @Test
    fun theCheckOutGivesTheRoomItsDepartureAndClosesItsStayover() = runTest {
        roomTasks.tasks.value = listOf(cleaning("stayover", TaskType.STAYOVER, roomId = "r-204"), cleaning("other", TaskType.STAYOVER, roomId = "r-101"))

        checkOut("admin").invoke(threeNights, "Paga en la mañana").getOrThrow()

        val cleaning = checkOuts.cleanings.single()
        assertEquals("r-204_ana_departure", cleaning.departure.id)
        assertEquals("stayover", cleaning.closedStayover?.id)
        assertEquals(NotDoneReason.GUEST_LEFT, cleaning.closingEvent?.notDoneReason)
        assertEquals("admin", cleaning.closingEvent?.by)
    }
}
