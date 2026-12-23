package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.CheckOutBlocker
import com.peakdevcol.project.hotelmanagement.domain.model.Order
import com.peakdevcol.project.hotelmanagement.domain.model.OrderActionError
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.checkOutBlockerOf
import com.peakdevcol.project.hotelmanagement.domain.model.departingOn
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import kotlin.time.Clock

/** The stay checked out and what was charged with it: its balance and the orders to its room. */
data class ChargedCheckOut(val checkedOut: Reservation, val amount: Long)

/**
 * RF-EST-07 and RF-EST-09 with decisions 1A and 4A of 2026-12-12 and the one of 2026-12-23:
 * reception charges what is left of the stay as it ends today and the orders to its room, with the
 * same method, and checks the guest out in one step. Several transactions, one after the other, so
 * the rules and the balance stay as they are: each order keeps its own payment, without a tip. If
 * something fails once a payment is in, what was charged stays charged and only the rest is missing.
 */
class ChargeAndCheckOutUseCase(
    private val settingsRepository: SettingsRepository,
    private val registerStayPayment: RegisterStayPaymentUseCase,
    private val chargeOrder: ChargeOrderUseCase,
    private val checkOut: CheckOutUseCase,
    private val clock: Clock = Clock.System,
) {
    /** [original] is the reservation as the employee saw it, and [orders] the ones of its room to charge with it. */
    suspend operator fun invoke(original: Reservation, method: PaymentMethod, orders: List<Order> = emptyList()): Result<ChargedCheckOut> {
        if (original.state != ReservationState.CHECKED_IN) return Result.failure(ReservationError.Changed)
        val departed = original.departingOn(settingsRepository.reservationToday(clock))
        // A credit stops the check-out, so nothing is charged before it is refunded.
        (checkOutBlockerOf(departed) as? CheckOutBlocker.Credit)?.let { return Result.failure(ReservationError.CreditToRefund(it.amount)) }
        val balance = departed.balance
        if (balance <= 0 && orders.isEmpty()) return Result.failure(ReservationError.InvalidPaymentAmount)

        // The stay goes first: it checks who charges and that the reservation is still as they saw it.
        val paid = if (balance > 0) registerStayPayment(original, balance, method).getOrElse { return Result.failure(it) } else original
        var charged = balance.coerceAtLeast(0)
        orders.forEach { order ->
            chargeOrder(order, method).onFailure { return Result.failure(it.toReservationError().afterCharging(charged)) }
            charged += order.totalAmount
        }
        return checkOut(paid).fold(
            onSuccess = { checkedOut -> Result.success(ChargedCheckOut(checkedOut, charged)) },
            onFailure = { error -> Result.failure(error.toReservationError().afterCharging(charged)) },
        )
    }

    private fun ReservationError.afterCharging(amount: Long): ReservationError =
        if (amount > 0) ReservationError.PaidButNotCheckedOut(amount, checkOutError = this) else this

    private fun Throwable.toReservationError(): ReservationError = when (this) {
        is ReservationError -> this
        OrderActionError.NoConnection -> ReservationError.NoConnection
        OrderActionError.NoSession -> ReservationError.NoSession
        // The rules also deny an order that another device changed first (V9).
        is OrderActionError.StateChanged, OrderActionError.NotFound, OrderActionError.NotAllowed -> ReservationError.OrdersChanged
        else -> ReservationError.Unknown
    }
}
