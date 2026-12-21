package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewDto
import com.peakdevcol.project.hotelmanagement.domain.model.GuestError
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import dev.gitlive.firebase.firestore.CollectionReference
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.Transaction
import dev.gitlive.firebase.firestore.FirestoreExceptionCode
import dev.gitlive.firebase.firestore.code
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal const val GUEST_FULL_NAME_FIELD = "fullName"
internal const val GUEST_PHONE_FIELD = "phone"
internal const val GUEST_DOCUMENT_TYPE_FIELD = "documentType"
internal const val GUEST_DOCUMENT_NUMBER_FIELD = "documentNumber"
internal const val GUEST_NATIONALITY_FIELD = "nationality"
internal const val GUEST_EMAIL_FIELD = "email"
internal const val GUEST_SEARCH_KEYS_FIELD = "searchKeys"
internal const val GUEST_DATA_CONSENT_AT_FIELD = "dataConsentAt"
internal const val GUEST_CREATED_AT_FIELD = "createdAt"
internal const val GUEST_UPDATED_BY_FIELD = "updatedBy"
internal const val GUEST_UPDATED_AT_FIELD = "updatedAt"
internal const val RESERVATION_STATE_FIELD = "state"
internal const val RESERVATION_CHECK_IN_FIELD = "checkInDate"
internal const val RESERVATION_CHECK_OUT_FIELD = "checkOutDate"
internal const val ROOM_NIGHT_DATE_FIELD = "date"
internal const val ROOM_NIGHT_ROOM_FIELD = "roomId"
internal const val ROOM_NIGHT_ARRIVAL_FIELD = "arrival"
internal const val RESERVATION_EVENTS = "events"

/** How long a reservation waits for the server: it needs connection (RNF-04), so it never stays waiting. */
internal val RESERVATION_SERVER_WAIT: Duration = 15.seconds

internal fun Exception.toReservationError(): ReservationError = when ((this as? FirebaseFirestoreException)?.code) {
    FirestoreExceptionCode.UNAVAILABLE, FirestoreExceptionCode.DEADLINE_EXCEEDED -> ReservationError.NoConnection
    FirestoreExceptionCode.PERMISSION_DENIED -> ReservationError.NotAllowed
    else -> ReservationError.Unknown
}

internal fun Exception.toGuestError(): GuestError = when ((this as? FirebaseFirestoreException)?.code) {
    FirestoreExceptionCode.UNAVAILABLE, FirestoreExceptionCode.DEADLINE_EXCEEDED -> GuestError.NoConnection
    FirestoreExceptionCode.PERMISSION_DENIED -> GuestError.NotAllowed
    else -> GuestError.Unknown
}

/** Writes [event] in the history of the reservation, in the same transaction as the change it explains (decision 1A of M11). */
internal fun Transaction.setEvent(reservations: CollectionReference, reservationId: String, event: ReservationEvent) {
    set(reservations.document(reservationId).collection(RESERVATION_EVENTS).document(event.id), event.toNewDto())
}

/** RF-RES-05: moves the nights of [original] to those of [updated]. Only what differs: the nights both hold stay, with the mark of the arrival corrected. */
internal fun Transaction.moveNights(nights: CollectionReference, original: Reservation, updated: Reservation) {
    val before = original.roomNights.associateBy { it.id }
    val after = updated.roomNights.associateBy { it.id }
    (before.keys - after.keys).forEach { id -> delete(nights.document(id)) }
    (after.keys - before.keys).forEach { id -> set(nights.document(id), after.getValue(id).toDto()) }
    (after.keys intersect before.keys)
        .filter { id -> after.getValue(id).arrival != before.getValue(id).arrival }
        .forEach { id -> update(nights.document(id), ROOM_NIGHT_ARRIVAL_FIELD to after.getValue(id).arrival) }
}

/** A stay still in the hotel, in the same room, with the same days and the same balance as the employee saw it. */
internal fun Reservation.isStayAsSeen(seen: Reservation): Boolean =
    state == ReservationState.CHECKED_IN && roomId == seen.roomId && stay == seen.stay &&
        total == seen.total && paidAmount == seen.paidAmount && paidTaxAmount == seen.paidTaxAmount
