package com.peakdevcol.project.hotelmanagement.domain.model

/**
 * RF-EST-07 with decision 9A of M12 and the one of 2026-12-25: the stay as it ends when the guest
 * leaves on [today], or on [leftOn] when the check-out is registered after the expected day. Before
 * the expected day it is shortened, with one night at least, and its total and its tax follow; on
 * that day or later it stays as it is, since a later day is extended first.
 */
fun Reservation.departingOn(today: CalendarDate, leftOn: CalendarDate? = null): Reservation {
    val day = leftOn ?: today
    if (day >= stay.checkOut) return this
    return withCheckOut(maxOf(day, stay.checkIn.plusDays(1)))
}

/** The stay the guest pays when leaving: as [departingOn], and with the nights up to [leftOn] if they stayed longer. */
fun Reservation.leavingOn(today: CalendarDate, leftOn: CalendarDate? = null): Reservation =
    if (leftOn != null) withCheckOut(leftOn) else departingOn(today)

/** RF-EST-07: what the guest pays to leave, the balance of the stay as it ends and [orders] to the room. */
fun Reservation.amountToLeave(orders: List<Order>, today: CalendarDate, leftOn: CalendarDate? = null): Long =
    leavingOn(today, leftOn).balance.coerceAtLeast(0) + orders.sumOf { it.totalAmount }

/**
 * Decision of 2026-12-25: once the expected day has passed, the check-out asks which day the guest
 * left, from the morning after the first night to today. Null while the expected day has not passed.
 */
fun Reservation.departureDaysOn(today: CalendarDate): ClosedRange<CalendarDate>? =
    if (state == ReservationState.CHECKED_IN && today > stay.checkOut) stay.checkIn.plusDays(1)..today else null

/** Whether a check-out on [today] can say the guest left on [leftOn]: also after the stay was extended up to that day. */
fun Reservation.canLeaveOn(leftOn: CalendarDate, today: CalendarDate): Boolean =
    today >= stay.checkOut && leftOn in stay.checkIn.plusDays(1)..today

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
 * paid, which the check-out charges with it, the operational day and whether the employee is an administrator.
 */
data class StayView(
    val reservation: Reservation,
    val unpaidOrders: List<Order>,
    val today: CalendarDate,
    val byAdministrator: Boolean,
) {
    /** Redesign of 2026-12-26: the guest leaves today or should have left, so the stay shows ready to charge. */
    val isLeaving: Boolean get() = today >= reservation.stay.checkOut

    /** What the stay would be if the guest left now (decision 9A). */
    val departure: Reservation get() = reservation.departingOn(today)
}
