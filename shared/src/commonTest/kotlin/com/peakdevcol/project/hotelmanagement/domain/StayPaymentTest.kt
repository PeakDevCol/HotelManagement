package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.BalanceFilter
import com.peakdevcol.project.hotelmanagement.domain.model.BalancePeriod
import com.peakdevcol.project.hotelmanagement.domain.model.BalanceReport
import com.peakdevcol.project.hotelmanagement.domain.model.BalanceTotals
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.CashClosingDraft
import com.peakdevcol.project.hotelmanagement.domain.model.DestinationKind
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentSource
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInPreparer
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterStayPaymentUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeGuestRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeStayPaymentRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.beer
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.lodgingPayment
import com.peakdevcol.project.hotelmanagement.fakes.payment
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDestination
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** RF-EST-09 and RF-BAL-08, with decisions 7A and 8A of M12 and 1A of its second PR. */
class StayPaymentTest {
    // Two nights of $119.000 with 19 % included: $238.000, of which $38.000 is tax.
    private val stay = reservation("ana", roomId = "r-204", checkIn = "2026-11-22", checkOut = "2026-11-24", rate = 119_000)
        .copy(taxAmount = 38_000, state = ReservationState.CHECKED_IN)
    private val reservations = FakeReservationRepository(stay)
    private val payments = FakeStayPaymentRepository(reservations)
    private val users = FakeUserRepository(employee("reception", "Carlos Gómez", area = UserArea.RECEPTION), employee("waiter", "Pedro Ruiz"))

    private fun pay(userId: String = "reception") =
        RegisterStayPaymentUseCase(CheckInPreparer(FakeAuthRepository(userId), users, FakeGuestRepository()), payments, clockAt("2026-11-22T15:00:00Z"))

    private fun stored() = reservations.reservations.value.single()

    // ---- RF-EST-09

    @Test
    fun aPartialPaymentTakesItsShareOfTheTaxRoundedDown() = runTest {
        val paid = pay()(stay, 100_000, PaymentMethod.CASH).getOrThrow()

        val payment = payments.payments.single()
        assertEquals(15_966, payment.taxAmount, "100.000 × 38.000 / 238.000 is 15.966,3")
        assertEquals(0, payment.tipAmount)
        assertEquals(PaymentSource.RESERVATION, payment.source)
        assertEquals("reservation_ana_${reservations.events.getValue("ana").single().id}", payment.id)
        assertEquals(138_000, paid.balance)
        assertEquals(paid, stored())
        val event = reservations.events.getValue("ana").single()
        assertEquals(ReservationEventType.PAYMENT, event.type)
        assertEquals(100_000, event.amount)
        assertEquals(PaymentMethod.CASH, event.method)
    }

    @Test
    fun thePaymentThatLeavesNothingToPayTakesTheRestOfTheTax() = runTest {
        val first = pay()(stay, 100_000, PaymentMethod.CASH).getOrThrow()
        val settled = pay()(first, 138_000, PaymentMethod.TRANSFER).getOrThrow()

        assertEquals(0, settled.balance)
        assertEquals(38_000, payments.payments.sumOf { it.taxAmount }, "the taxes of the payments add up to the tax of the stay")
    }

    @Test
    fun aPaymentIsFromOnePesoUpToTheBalance() = runTest {
        assertEquals(ReservationError.InvalidPaymentAmount, pay()(stay, 0, PaymentMethod.CASH).exceptionOrNull())
        assertEquals(ReservationError.InvalidPaymentAmount, pay()(stay, 238_001, PaymentMethod.CASH).exceptionOrNull())
        assertEquals(238_000, pay()(stay, 238_000, PaymentMethod.CASH).getOrThrow().paidAmount)
    }

    @Test
    fun onlyAStayInTheHotelIsPaidAndOnlyByReceptionOrAnAdministrator() = runTest {
        val confirmed = stay.copy(state = ReservationState.CONFIRMED)
        assertEquals(ReservationError.Changed, pay()(confirmed, 1_000, PaymentMethod.CASH).exceptionOrNull())
        assertEquals(ReservationError.NotAllowed, pay("waiter")(stay, 1_000, PaymentMethod.CASH).exceptionOrNull())
    }

    @Test
    fun aPaymentRegisteredMeanwhileOnAnotherDeviceStopsThisOne() = runTest {
        pay()(stay, 100_000, PaymentMethod.CASH).getOrThrow()

        assertEquals(ReservationError.Changed, pay()(stay, 100_000, PaymentMethod.CASH).exceptionOrNull(), "the balance it saw is gone")
    }

    // ---- RF-BAL-08

    private val beerAtTable = payment("order_a", "2026-11-16T20:00:00Z", lines = listOf(beer), tipAmount = 500)
    private val lodging = lodgingPayment("reservation_ana_e1", "2026-11-16T21:00:00Z", amount = 238_000, taxAmount = 38_000)
    private val report = BalanceReport(
        period = BalancePeriod(CalendarDate(2026, 11, 1), CalendarDate(2026, 11, 30)),
        dayStartMinutes = 6 * 60,
        payments = listOf(beerAtTable, lodging),
    )

    @Test
    fun theLodgingIsOneConceptNextToTheProducts() {
        val summary = report.summary(BalanceFilter(), emptyMap())

        assertEquals(BalanceTotals(paymentCount = 1, salesAmount = 238_000, taxAmount = 38_000), summary.lodging)
        assertEquals(listOf("beer"), summary.byProduct.map { it.productId })
        assertEquals(2, summary.totals.paymentCount)
    }

    @Test
    fun theOriginSeparatesConsumptionFromLodging() {
        val consumption = report.summary(BalanceFilter(origin = PaymentSource.ORDER), emptyMap())
        val onlyLodging = report.summary(BalanceFilter(origin = PaymentSource.RESERVATION), emptyMap())

        assertEquals(1, consumption.totals.paymentCount)
        assertNull(consumption.lodging)
        assertEquals(238_000, onlyLodging.totals.salesAmount)
    }

    @Test
    fun aDestinationOrAProductLeavesTheLodgingOut() {
        val atTables = report.summary(BalanceFilter(destination = DestinationKind.TABLE), emptyMap())
        val inRooms = report.summary(BalanceFilter(destination = DestinationKind.ROOM), emptyMap())
        val beerOnly = report.summary(BalanceFilter(productId = "beer"), emptyMap())

        assertNull(atTables.lodging)
        assertEquals(0, inRooms.totals.paymentCount, "a stay is not an order to a room")
        assertNull(beerOnly.lodging)
    }

    @Test
    fun theCashOfTheLodgingIsInTheCashClosing() {
        val transfer = lodgingPayment("reservation_luis_e1", "2026-11-16T22:00:00Z", amount = 100_000, taxAmount = 0, method = PaymentMethod.TRANSFER)
        val toRoom = payment("order_b", "2026-11-16T23:00:00Z", destination = OrderDestination.Room(204))

        val draft = CashClosingDraft(null, listOf(beerAtTable, lodging, transfer, toRoom))

        assertEquals(beerAtTable.amount + beerAtTable.tipAmount + lodging.amount + toRoom.amount, draft.expectedCash)
    }
}
