package com.peakdevcol.project.hotelmanagement.ui.reservations

import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError

/** RF-EST-09: a payment of the stay being typed. The method is chosen each time, so a transfer is never taken for cash. */
data class StayPaymentForm(
    val amountDigits: String,
    val method: PaymentMethod? = null,
    val error: ReservationError? = null,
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

/** RF-EST-07: the check-out being confirmed. The reason is only for an administrator who lets the guest leave owing. */
data class CheckOutForm(val reason: String = "", val error: ReservationError? = null)

/** RF-EST-05: the nights the stay will have, chosen with the stepper, and why the last change failed. */
data class StayDatesForm(val nights: Int, val error: ReservationError? = null)

/**
 * RF-EST-06: the rooms free for the nights left, the one chosen and, for an administrator who
 * hands over one that is not ready, the reason.
 */
data class RoomChangeForm(
    val search: RoomSearch = RoomSearch.Searching,
    val roomId: String? = null,
    val reason: String = "",
    val error: ReservationError? = null,
)
