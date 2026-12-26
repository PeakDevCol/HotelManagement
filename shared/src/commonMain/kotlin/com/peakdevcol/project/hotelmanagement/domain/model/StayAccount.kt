package com.peakdevcol.project.hotelmanagement.domain.model

/** What the guest paid once, or got back when [amount] is negative. Without [method], it is all that was paid. */
data class StayAccountPayment(val amount: Long, val method: PaymentMethod? = null, val day: CalendarDate? = null)

/**
 * RF-EST-09: the account of a stay: the [lodging] with the nights the guest pays, the [orders] to
 * the room that are charged with it and each payment. What is left aside is not in it.
 */
data class StayAccount(val lodging: Reservation, val orders: List<Order>, val payments: List<StayAccountPayment>) {
    /** The tax the prices already include. */
    val taxAmount: Long get() = lodging.taxAmount + orders.sumOf { it.taxAmount }
}

/**
 * Each payment of the stay, from its history, which is read once: when it does not add up to what
 * the reservation says was paid, as after a payment on another device, only the total is shown.
 */
fun Reservation.accountPayments(history: ReservationHistory?): List<StayAccountPayment> {
    val payments = history?.entries.orEmpty().mapNotNull { it.event.accountPayment() }
    return when {
        payments.sumOf { it.amount } == paidAmount -> payments
        paidAmount == 0L -> emptyList()
        else -> listOf(StayAccountPayment(paidAmount))
    }
}

private fun ReservationEvent.accountPayment(): StayAccountPayment? {
    val amount = amount ?: return null
    val signed = when (type) {
        ReservationEventType.PAYMENT -> amount
        ReservationEventType.REFUND -> -amount
        else -> return null
    }
    return StayAccountPayment(signed, method, at?.let { operationalDateOf(it, dayStartMinutes = 0) })
}
