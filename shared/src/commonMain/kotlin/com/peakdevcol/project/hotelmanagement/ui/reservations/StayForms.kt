package com.peakdevcol.project.hotelmanagement.ui.reservations

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError

/**
 * RF-EST-09: a payment of the stay being typed. The method is chosen each time, so a transfer is
 * never taken for cash. The orders to the room are charged with it, except [ordersApart], as in the
 * check-out (decision of 2026-12-29). [atArrival] when it opens by itself right after the check-in (decision 5A of 2026-12-12).
 */
data class StayPaymentForm(
    val amountDigits: String,
    val method: PaymentMethod? = null,
    val error: ReservationError? = null,
    val atArrival: Boolean = false,
    val ordersApart: Set<String> = emptySet(),
) {
    val amount: Long? get() = amountDigits.toLongOrNull()
}

/** Decision 10A of M12: a refund being typed, with its reason. */
data class RefundForm(
    val amountDigits: String,
    val method: PaymentMethod? = null,
    val reason: String = "",
    val error: ReservationError? = null,
) {
    val amount: Long? get() = amountDigits.toLongOrNull()
}

/**
 * RF-EST-07: the check-out being confirmed. With a balance, the method it is charged with (decisions
 * 1A and 3A of 2026-12-12); or, [withoutCharge], the reason of an administrator who lets the guest
 * leave owing (decision 6A). Every order to the room is charged with it, except [ordersApart]. Once
 * the expected day has passed, [leftOn] is the day the guest left (decision of 2026-12-25).
 *
 * Since the redesign of 2026-12-26 it is part of the screen of a guest who leaves today or should
 * have left; with [early], of one who was expected to stay and leaves today.
 */
data class CheckOutForm(
    val leftOn: CalendarDate? = null,
    val early: Boolean = false,
    val method: PaymentMethod? = null,
    val withoutCharge: Boolean = false,
    val ordersApart: Set<String> = emptySet(),
    val reason: String = "",
    val error: ReservationError? = null,
)

/** RF-EST-05: the nights the stay will have, chosen with the stepper, and why the last change failed. */
data class StayDatesForm(val nights: Int, val error: ReservationError? = null)

/**
 * RF-EST-06: the rooms free for the nights left, the one chosen and why the last change failed.
 */
data class RoomChangeForm(
    val search: RoomSearch = RoomSearch.Searching,
    val roomId: String? = null,
    val error: ReservationError? = null,
)
