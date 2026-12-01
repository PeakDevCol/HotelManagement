package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.ReservationDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toReservation
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.repository.CheckOutRepository
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration

/**
 * RF-EST-07. The check-out reads the reservation inside the transaction, so a payment or a refund
 * registered meanwhile on another device makes it fail instead of leaving with the wrong balance.
 * The rules check that the room is freed in the same transaction.
 */
internal class FirestoreCheckOutRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = RESERVATION_SERVER_WAIT,
) : CheckOutRepository {

    private val reservations get() = firestore.value.collection(FirestorePaths.RESERVATIONS)
    private val nights get() = firestore.value.collection(FirestorePaths.ROOM_NIGHTS)
    private val rooms get() = firestore.value.collection(FirestorePaths.ROOMS)

    override suspend fun checkOut(original: Reservation, departed: Reservation, event: ReservationEvent): Result<Unit> = guarded {
        withTimeoutOrNull(serverWait) {
            firestore.value.runTransaction {
                val stored = get(reservations.document(original.id))
                val current = if (stored.exists) stored.data<ReservationDto>(ServerTimestampBehavior.ESTIMATE).toReservation(original.id) else null
                if (current == null || !current.isAsSeen(original)) {
                    Result.failure(ReservationError.Changed)
                } else {
                    update(
                        reservations.document(original.id),
                        RESERVATION_STATE_FIELD to ReservationState.CHECKED_OUT.code(),
                        RESERVATION_CHECK_OUT_FIELD to departed.stay.checkOut.isoText,
                        "nightlyRates" to departed.nightlyRates,
                        "total" to departed.total,
                        "taxAmount" to departed.taxAmount,
                        "checkedOutAt" to FieldValue.serverTimestamp,
                        "checkedOutBy" to departed.checkedOutBy,
                        "updatedBy" to event.by,
                        "updatedAt" to FieldValue.serverTimestamp,
                        "lastEventId" to event.id,
                    )
                    setEvent(reservations, original.id, event)
                    // Decision 9A: leaving early releases the nights the stay no longer holds.
                    (original.roomNights.map { it.id } - departed.roomNights.map { it.id }.toSet()).forEach { id -> delete(nights.document(id)) }
                    update(
                        rooms.document(original.roomId),
                        ROOM_OCCUPANCY_FIELD to Occupancy.VACANT.code(),
                        HOUSEKEEPING_FIELD to Housekeeping.DIRTY.code(),
                        ROOM_EXPECTED_CHECK_OUT_FIELD to null,
                        ROOM_STAY_RESERVATION_FIELD to null,
                    )
                    Result.success(Unit)
                }
            }
        } ?: Result.failure(ReservationError.NoConnection)
    }

    /** Still in the hotel, in the same room, with the same days and the same balance. */
    private fun Reservation.isAsSeen(seen: Reservation): Boolean =
        state == ReservationState.CHECKED_IN && roomId == seen.roomId && stay == seen.stay &&
            total == seen.total && paidAmount == seen.paidAmount && paidTaxAmount == seen.paidTaxAmount
}
