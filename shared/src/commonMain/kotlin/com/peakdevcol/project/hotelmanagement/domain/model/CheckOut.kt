package com.peakdevcol.project.hotelmanagement.domain.model

/**
 * RF-EST-07 with decision 9A of M12: the stay as it ends when the guest leaves on [today]. Before
 * the expected day it is shortened to today, with one night at least, and its total and its tax
 * follow; on the expected day or later it stays as it is (decision 3A of the third PR).
 */
fun Reservation.departingOn(today: CalendarDate): Reservation {
    if (today >= stay.checkOut) return this
    val checkOut = maxOf(today, stay.checkIn.plusDays(1))
    val nights = (checkOut.epochDay - stay.checkIn.epochDay).toInt()
    val rates = nightlyRates.take(nights)
    return copy(stay = stay.copy(checkOut = checkOut), nightlyRates = rates, taxAmount = shareOfTax(rates.sum()))
}

/** The tax of [amount] of this stay, rounded down, as the rules compute it. */
private fun Reservation.shareOfTax(amount: Long): Long = if (total == 0L) 0 else amount * taxAmount / total

/**
 * Decision 10A of M12: the tax a refund of [amount] gives back, rounded up and never more than the
 * tax paid. Rounded up, a refund that leaves what was paid equal to a shorter stay leaves its tax too.
 */
fun Reservation.taxOfRefund(amount: Long): Long {
    if (amount == paidAmount || total == 0L) return paidTaxAmount
    val share = (amount * taxAmount + total - 1) / total
    return minOf(share, paidTaxAmount)
}

/** RF-EST-07: what the check-out finds, for the screen to say before leaving. */
sealed interface CheckOutBlocker {
    /** Decisions 9A and 10A: the shorter stay costs less than what was paid. */
    data class Credit(val amount: Long) : CheckOutBlocker

    /** Something is left to pay: only an administrator lets the guest leave, with a reason. */
    data class Balance(val amount: Long) : CheckOutBlocker
}

/** Why [departed] cannot be checked out as it is, or null when its balance is at zero. */
fun checkOutBlockerOf(departed: Reservation): CheckOutBlocker? = when {
    departed.paidAmount > departed.total -> CheckOutBlocker.Credit(departed.paidAmount - departed.total)
    departed.balance > 0 -> CheckOutBlocker.Balance(departed.balance)
    else -> null
}

/**
 * RF-EST-07: a stay in the hotel with what its screen needs: the orders to its room still to be
 * paid, which are charged apart (P16), the operational day and whether the employee is an administrator.
 */
data class StayView(
    val reservation: Reservation,
    val unpaidOrders: List<Order>,
    val today: CalendarDate,
    val byAdministrator: Boolean,
) {
    /** What the stay would be if the guest left now (decision 9A). */
    val departure: Reservation get() = reservation.departingOn(today)
}
