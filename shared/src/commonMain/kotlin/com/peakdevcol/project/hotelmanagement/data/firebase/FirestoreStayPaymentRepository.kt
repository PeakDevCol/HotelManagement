package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.ReservationDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toReservation
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toStayPaymentDto
import com.peakdevcol.project.hotelmanagement.domain.model.Payment
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.repository.StayPaymentRepository
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration

/**
 * RF-EST-09. The payment reads the reservation inside the transaction, so a payment registered
 * meanwhile on another device makes this one fail instead of charging the same balance twice.
 * [paidAmount] is written whole, never incremented: GitLive sends increments as doubles, which
 * the rules reject (section 13).
 */
internal class FirestoreStayPaymentRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = RESERVATION_SERVER_WAIT,
) : StayPaymentRepository {

    private val reservations get() = firestore.value.collection(FirestorePaths.RESERVATIONS)
    private val payments get() = firestore.value.collection(FirestorePaths.PAYMENTS)

    override suspend fun register(original: Reservation, payment: Payment, event: ReservationEvent): Result<Unit> = guarded {
        withTimeoutOrNull(serverWait) {
            firestore.value.runTransaction {
                val stored = get(reservations.document(original.id))
                val current = if (stored.exists) stored.data<ReservationDto>(ServerTimestampBehavior.ESTIMATE).toReservation(original.id) else null
                if (current == null || !current.hasTheBalanceOf(original)) {
                    Result.failure(ReservationError.Changed)
                } else {
                    update(
                        reservations.document(original.id),
                        "paidAmount" to original.paidAmount + payment.amount,
                        "paidTaxAmount" to original.paidTaxAmount + payment.taxAmount,
                        "updatedBy" to event.by,
                        "updatedAt" to FieldValue.serverTimestamp,
                        "lastEventId" to event.id,
                    )
                    setEvent(reservations, original.id, event)
                    set(payments.document(payment.id), payment.toStayPaymentDto())
                    Result.success(Unit)
                }
            }
        } ?: Result.failure(ReservationError.NoConnection)
    }

    private fun Reservation.hasTheBalanceOf(seen: Reservation): Boolean =
        state == ReservationState.CHECKED_IN && total == seen.total && paidAmount == seen.paidAmount && paidTaxAmount == seen.paidTaxAmount
}
