package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.departingOn
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import kotlin.time.Clock

/** The stay checked out and what was charged for it. */
data class ChargedCheckOut(val checkedOut: Reservation, val amount: Long)

/**
 * RF-EST-07 and RF-EST-09 with decisions 1A and 4A of 2026-12-12: reception charges what is left of
 * the stay as it ends today and checks the guest out in one step. The orders to the room are still
 * charged apart (P16). Two transactions, one after the other, so the rules stay as they are: if the
 * check-out fails once the payment is in, the stay is left paid and only its check-out is missing.
 */
class ChargeAndCheckOutUseCase(
    private val settingsRepository: SettingsRepository,
    private val registerStayPayment: RegisterStayPaymentUseCase,
    private val checkOut: CheckOutUseCase,
    private val clock: Clock = Clock.System,
) {
    /** [original] is the reservation as the employee saw it. */
    suspend operator fun invoke(original: Reservation, method: PaymentMethod): Result<ChargedCheckOut> {
        val amount = original.departingOn(settingsRepository.reservationToday(clock)).balance
        if (amount <= 0) return Result.failure(ReservationError.InvalidPaymentAmount)
        val paid = registerStayPayment(original, amount, method).getOrElse { return Result.failure(it) }
        return checkOut(paid).fold(
            onSuccess = { checkedOut -> Result.success(ChargedCheckOut(checkedOut, amount)) },
            onFailure = { error -> Result.failure(ReservationError.PaidButNotCheckedOut(amount, checkOutError = error as? ReservationError ?: ReservationError.Unknown)) },
        )
    }
}
