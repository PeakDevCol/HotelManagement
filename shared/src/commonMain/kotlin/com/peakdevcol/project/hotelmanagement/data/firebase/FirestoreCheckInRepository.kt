package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.ReservationDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.RoomDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toFields
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toReservation
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toRoom
import com.peakdevcol.project.hotelmanagement.domain.model.Guest
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.searchKeys
import com.peakdevcol.project.hotelmanagement.domain.repository.CheckInRepository
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import dev.gitlive.firebase.firestore.Transaction
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration

/**
 * RF-EST-01 and RF-EST-02. The check-in reads the reservation and the room inside the transaction,
 * so a change made meanwhile on another device, like someone checking in the same room, makes it
 * fail instead of overwriting it. The rules check that the room, the guest and the history change
 * together with the reservation.
 */
internal class FirestoreCheckInRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = RESERVATION_SERVER_WAIT,
) : CheckInRepository {

    private val reservations get() = firestore.value.collection(FirestorePaths.RESERVATIONS)
    private val nights get() = firestore.value.collection(FirestorePaths.ROOM_NIGHTS)
    private val rooms get() = firestore.value.collection(FirestorePaths.ROOMS)
    private val guests get() = firestore.value.collection(FirestorePaths.GUESTS)

    override suspend fun checkIn(original: Reservation, checkedIn: Reservation, guest: Guest, room: Room, event: ReservationEvent): Result<Unit> =
        transaction {
            val stored = get(reservations.document(original.id))
            val current = if (stored.exists) stored.data<ReservationDto>(ServerTimestampBehavior.ESTIMATE).toReservation(original.id) else null
            if (current == null || current.state != ReservationState.CONFIRMED || current.copy(createdAt = original.createdAt) != original) {
                return@transaction Result.failure(ReservationError.Changed)
            }
            if (!isAsSeen(room)) return@transaction Result.failure(ReservationError.Changed)
            update(
                reservations.document(original.id),
                RESERVATION_STATE_FIELD to ReservationState.CHECKED_IN.code(),
                "roomId" to checkedIn.roomId,
                "roomNumber" to checkedIn.roomNumber,
                "nightlyRates" to checkedIn.nightlyRates,
                "taxAmount" to checkedIn.taxAmount,
                "total" to checkedIn.total,
                "companions" to checkedIn.companions.map { it.toFields() },
                "checkedInAt" to FieldValue.serverTimestamp,
                "checkedInBy" to checkedIn.checkedInBy,
                "updatedBy" to event.by,
                "updatedAt" to FieldValue.serverTimestamp,
                "lastEventId" to event.id,
            )
            setEvent(reservations, original.id, event)
            moveNights(nights, original, checkedIn)
            writeGuestAndRoom(checkedIn, guest, event.by)
            Result.success(Unit)
        }

    // The rules reject a night that already exists, which undoes all.
    override suspend fun walkIn(reservation: Reservation, guest: Guest, room: Room, event: ReservationEvent): Result<Unit> = transaction {
        if (!isAsSeen(room)) return@transaction Result.failure(ReservationError.Changed)
        set(reservations.document(reservation.id), reservation.toNewDto().copy(lastEventId = event.id))
        reservation.roomNights.forEach { night -> set(nights.document(night.id), night.toDto()) }
        setEvent(reservations, reservation.id, event)
        writeGuestAndRoom(reservation, guest, event.by)
        Result.success(Unit)
    }

    private suspend fun Transaction.isAsSeen(seen: Room): Boolean {
        val stored = get(rooms.document(seen.id))
        if (!stored.exists) return false
        val current = stored.data<RoomDto>(ServerTimestampBehavior.ESTIMATE).toRoom(seen.id)
        return current.active && current.occupancy == Occupancy.VACANT && current.housekeeping == seen.housekeeping
    }

    // Decision 6A: the authorization of the data, with the time of the server, and the document the check-in asked for.
    private fun Transaction.writeGuestAndRoom(reservation: Reservation, guest: Guest, by: String) {
        update(
            guests.document(guest.id),
            GUEST_DOCUMENT_TYPE_FIELD to guest.documentType?.code(),
            GUEST_DOCUMENT_NUMBER_FIELD to guest.documentNumber,
            GUEST_NATIONALITY_FIELD to guest.nationality,
            GUEST_SEARCH_KEYS_FIELD to guest.searchKeys,
            GUEST_DATA_CONSENT_AT_FIELD to FieldValue.serverTimestamp,
            GUEST_UPDATED_BY_FIELD to by,
            GUEST_UPDATED_AT_FIELD to FieldValue.serverTimestamp,
        )
        update(
            rooms.document(reservation.roomId),
            ROOM_OCCUPANCY_FIELD to Occupancy.OCCUPIED.code(),
            ROOM_EXPECTED_CHECK_OUT_FIELD to reservation.stay.checkOut.isoText,
            ROOM_STAY_RESERVATION_FIELD to reservation.id,
        )
    }

    // A transaction, and not a batch, because a transaction fails without connection instead of
    // waiting on the device (RNF-04).
    private suspend fun transaction(writes: suspend Transaction.() -> Result<Unit>): Result<Unit> = guarded {
        withTimeoutOrNull(serverWait) { firestore.value.runTransaction { writes() } } ?: Result.failure(ReservationError.NoConnection)
    }
}
