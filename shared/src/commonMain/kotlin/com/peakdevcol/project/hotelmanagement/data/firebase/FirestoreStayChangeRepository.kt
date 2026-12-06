package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.ReservationDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.RoomDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toReservation
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toRoom
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.DepartureCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.status
import com.peakdevcol.project.hotelmanagement.domain.repository.StayChangeRepository
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import dev.gitlive.firebase.firestore.Transaction
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration

/**
 * RF-EST-05 and RF-EST-06. Each change reads the reservation inside the transaction, so a payment
 * or another change made meanwhile on another device makes it fail instead of being overwritten.
 * The rules check that the rooms change together with the reservation.
 */
internal class FirestoreStayChangeRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = RESERVATION_SERVER_WAIT,
) : StayChangeRepository {

    private val reservations get() = firestore.value.collection(FirestorePaths.RESERVATIONS)
    private val nights get() = firestore.value.collection(FirestorePaths.ROOM_NIGHTS)
    private val rooms get() = firestore.value.collection(FirestorePaths.ROOMS)
    private val tasks get() = firestore.value.collection(FirestorePaths.ROOM_TASKS)

    // The rules reject a night that already exists, which undoes all.
    override suspend fun changeCheckOut(original: Reservation, updated: Reservation, event: ReservationEvent): Result<Unit> = change(original) {
        update(
            reservations.document(original.id),
            RESERVATION_CHECK_OUT_FIELD to updated.stay.checkOut.isoText,
            "nightlyRates" to updated.nightlyRates,
            "total" to updated.total,
            "taxAmount" to updated.taxAmount,
            *signedBy(event),
        )
        setEvent(reservations, original.id, event)
        moveNights(nights, original, updated)
        update(rooms.document(original.roomId), ROOM_EXPECTED_CHECK_OUT_FIELD to updated.stay.checkOut.isoText)
        Result.success(Unit)
    }

    override suspend fun changeRoom(original: Reservation, updated: Reservation, room: Room, from: CalendarDate, event: ReservationEvent, cleaning: DepartureCleaning): Result<Unit> =
        change(original) {
            val stored = get(rooms.document(room.id))
            val current = if (stored.exists) stored.data<RoomDto>(ServerTimestampBehavior.ESTIMATE).toRoom(room.id) else null
            val departure = readDeparture(tasks, cleaning)
            if (current == null || !current.active || current.occupancy != Occupancy.VACANT || current.housekeeping != room.housekeeping) {
                return@change Result.failure(ReservationError.RoomNotReady(current?.status ?: room.status))
            }
            update(reservations.document(original.id), "roomId" to updated.roomId, "roomNumber" to updated.roomNumber, *signedBy(event))
            setEvent(reservations, original.id, event)
            // Only the nights left move: the nights before were spent in the room it leaves.
            original.roomNights.filter { it.date >= from }.forEach { night -> delete(nights.document(night.id)) }
            updated.roomNights.filter { it.date >= from }.forEach { night -> set(nights.document(night.id), night.toDto()) }
            update(
                rooms.document(original.roomId),
                ROOM_OCCUPANCY_FIELD to Occupancy.VACANT.code(),
                HOUSEKEEPING_FIELD to Housekeeping.DIRTY.code(),
                ROOM_EXPECTED_CHECK_OUT_FIELD to null,
                ROOM_STAY_RESERVATION_FIELD to null,
            )
            update(
                rooms.document(updated.roomId),
                ROOM_OCCUPANCY_FIELD to Occupancy.OCCUPIED.code(),
                ROOM_EXPECTED_CHECK_OUT_FIELD to updated.stay.checkOut.isoText,
                ROOM_STAY_RESERVATION_FIELD to updated.id,
            )
            writeDeparture(tasks, cleaning, departure)
            Result.success(Unit)
        }

    private suspend fun change(original: Reservation, writes: suspend Transaction.() -> Result<Unit>): Result<Unit> = guarded {
        withTimeoutOrNull(serverWait) {
            firestore.value.runTransaction {
                val stored = get(reservations.document(original.id))
                val current = if (stored.exists) stored.data<ReservationDto>(ServerTimestampBehavior.ESTIMATE).toReservation(original.id) else null
                if (current == null || !current.isStayAsSeen(original)) Result.failure(ReservationError.Changed) else writes()
            }
        } ?: Result.failure(ReservationError.NoConnection)
    }

    private fun signedBy(event: ReservationEvent): Array<Pair<String, Any?>> = arrayOf(
        "updatedBy" to event.by,
        "updatedAt" to FieldValue.serverTimestamp,
        "lastEventId" to event.id,
    )
}
