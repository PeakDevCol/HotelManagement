package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.Payment
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentSource
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.newId
import com.peakdevcol.project.hotelmanagement.domain.repository.StayPaymentRepository
import kotlin.time.Clock

/**
 * RF-EST-09: a payment of the stay, in cash or by transfer, at any time between the check-in and
 * the check-out, without a tip (decision 7A of M12). It is from $1 up to what is left to pay
 * (decision 1A of the second PR), and its tax is its share of the tax of the stay (decision 8A).
 */
class RegisterStayPaymentUseCase(
    private val checkInPreparer: CheckInPreparer,
    private val stayPaymentRepository: StayPaymentRepository,
    private val clock: Clock = Clock.System,
) {
    /** [original] is the reservation as the employee saw it. Returns it with the payment added. */
    suspend operator fun invoke(original: Reservation, amount: Long, method: PaymentMethod): Result<Reservation> {
        val user = checkInPreparer.receiver().getOrElse { return Result.failure(it) }
        if (original.state != ReservationState.CHECKED_IN) return Result.failure(ReservationError.Changed)
        if (amount < 1 || amount > original.balance) return Result.failure(ReservationError.InvalidPaymentAmount)
        val event = ReservationEvent(id = newId(), type = ReservationEventType.PAYMENT, by = user.id, amount = amount, method = method)
        val taxAmount = original.taxOfPayment(amount)
        val payment = Payment(
            id = stayPaymentId(original.id, event.id),
            amount = amount,
            tipAmount = 0,
            taxAmount = taxAmount,
            method = method,
            sourceId = original.id,
            receivedBy = user.id,
            // The server puts its own time; this one is only for the copy the screen keeps.
            receivedAt = clock.now(),
            destination = null,
            lines = emptyList(),
            source = PaymentSource.RESERVATION,
        )
        return stayPaymentRepository.register(original, payment, event).map {
            original.copy(paidAmount = original.paidAmount + amount, paidTaxAmount = original.paidTaxAmount + taxAmount)
        }
    }
}

/** One id per payment of a stay, made of the reservation and the event of the payment, which the rules check. */
fun stayPaymentId(reservationId: String, eventId: String) = "reservation_${reservationId}_$eventId"
