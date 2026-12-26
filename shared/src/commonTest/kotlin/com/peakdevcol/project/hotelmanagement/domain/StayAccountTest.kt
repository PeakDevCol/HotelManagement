package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationHistory
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationHistoryEntry
import com.peakdevcol.project.hotelmanagement.domain.model.StayAccount
import com.peakdevcol.project.hotelmanagement.domain.model.StayAccountPayment
import com.peakdevcol.project.hotelmanagement.domain.model.accountPayments
import com.peakdevcol.project.hotelmanagement.fakes.day
import com.peakdevcol.project.hotelmanagement.fakes.order
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** RF-EST-09: the account of a stay, with its payments taken from its history. */
class StayAccountTest {
    private val pedro = reservation("pedro", roomId = "r-101", checkIn = "2026-11-21", checkOut = "2026-11-23", rate = 100_000)

    private fun history(vararg events: ReservationEvent) = ReservationHistory(createdByName = null, entries = events.map { ReservationHistoryEntry(it, byName = null) })

    private val checkIn = ReservationEvent("e1", ReservationEventType.CHECKED_IN, by = "reception")

    // 11 p. m. in Colombia is already the next day in UTC.
    private val payment = ReservationEvent("e2", ReservationEventType.PAYMENT, by = "reception", at = Instant.parse("2026-11-22T04:00:00Z"), amount = 150_000, method = PaymentMethod.TRANSFER)
    private val refund = ReservationEvent("e3", ReservationEventType.REFUND, by = "admin", at = Instant.parse("2026-11-22T15:00:00Z"), amount = 50_000, method = PaymentMethod.CASH)

    @Test
    fun eachPaymentAndRefundGoesWithItsDay() {
        assertEquals(
            listOf(StayAccountPayment(150_000, PaymentMethod.TRANSFER, day("2026-11-21")), StayAccountPayment(-50_000, PaymentMethod.CASH, day("2026-11-22"))),
            pedro.copy(paidAmount = 100_000).accountPayments(history(checkIn, payment, refund)),
        )
    }

    @Test
    fun aHistoryThatDoesNotAddUpShowsOnlyWhatWasPaid() {
        val paidMore = pedro.copy(paidAmount = 180_000)

        assertEquals(listOf(StayAccountPayment(180_000)), paidMore.accountPayments(history(payment)))
        assertEquals(listOf(StayAccountPayment(180_000)), paidMore.accountPayments(history = null))
        assertEquals(emptyList(), pedro.accountPayments(history = null))
    }

    @Test
    fun theTaxIsTheOneOfTheStayAndTheOrdersInTheAccount() {
        val lodging = pedro.copy(taxAmount = 31_932)
        val dinner = order("dinner").let { dinner -> dinner.copy(products = dinner.products.map { it.copy(taxRate = 800) }) }

        assertEquals(31_932 + dinner.taxAmount, StayAccount(lodging, listOf(dinner), payments = emptyList()).taxAmount)
    }
}
