package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.Order
import com.peakdevcol.project.hotelmanagement.domain.model.OrderActionError
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError

/**
 * RF-EST-09 with the decision of 2026-12-29: charges the lodging and the orders to the room with
 * the same method, during the stay or as part of the check-out. Several transactions, one after the
 * other, so the rules and the balance stay as they are: each order keeps its own payment, without a
 * tip. If something fails once a payment is in, what was charged stays charged.
 */
class ChargeStayUseCase(
    private val registerStayPayment: RegisterStayPaymentUseCase,
    private val chargeOrder: ChargeOrderUseCase,
) {
    /**
     * [original] is the reservation as the employee saw it, [lodgingAmount] what is paid of its
     * balance, zero to charge only the [orders]. Returns the reservation with the payment added.
     */
    suspend operator fun invoke(original: Reservation, lodgingAmount: Long, orders: List<Order>, method: PaymentMethod): Result<Reservation> {
        if (lodgingAmount < 0 || (lodgingAmount == 0L && orders.isEmpty())) return Result.failure(ReservationError.InvalidPaymentAmount)
        // The stay goes first: it checks who charges and that the reservation is still as they saw it.
        val paid = if (lodgingAmount > 0) registerStayPayment(original, lodgingAmount, method).getOrElse { return Result.failure(it) } else original
        var charged = lodgingAmount
        orders.forEach { order ->
            chargeOrder(order, method, expectedAmount = order.totalAmount).onFailure { return Result.failure(it.toReservationError().afterCharging(charged)) }
            charged += order.totalAmount
        }
        return Result.success(paid)
    }

    private fun ReservationError.afterCharging(amount: Long): ReservationError =
        if (amount > 0) ReservationError.PartlyCharged(amount, chargeError = this) else this

    private fun Throwable.toReservationError(): ReservationError = when (this) {
        OrderActionError.NoConnection -> ReservationError.NoConnection
        OrderActionError.NoSession -> ReservationError.NoSession
        // The rules also deny an order that another device changed first (V9).
        is OrderActionError.StateChanged, OrderActionError.AmountChanged, OrderActionError.NotFound, OrderActionError.NotAllowed -> ReservationError.OrdersChanged
        else -> ReservationError.Unknown
    }
}
