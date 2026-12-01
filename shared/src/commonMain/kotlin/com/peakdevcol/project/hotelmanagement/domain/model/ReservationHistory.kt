package com.peakdevcol.project.hotelmanagement.domain.model

import kotlin.time.Instant

/** What a reservation was like before or after a change, for its history (decision 1A, RNF-11). */
data class ReservationSnapshot(
    val stay: Stay,
    val roomNumber: Int,
    val adults: Int,
    val children: Int,
    val nightlyRate: Long,
    val total: Long,
    val source: ReservationSource,
    val notes: String,
)

fun Reservation.snapshot() = ReservationSnapshot(
    stay = stay,
    roomNumber = roomNumber,
    adults = adults,
    children = children,
    nightlyRate = nightlyRates.firstOrNull() ?: 0,
    total = total,
    source = source,
    notes = notes,
)

enum class ReservationEventType {
    /** RF-RES-05. */
    MODIFIED,

    /** RF-RES-06. */
    CANCELLED,

    /** RF-RES-07. */
    NO_SHOW,

    /** RF-EST-01 and RF-EST-02. Its reason is why an administrator handed over a room that was not ready (RF-EST-03). */
    CHECKED_IN,

    /** RF-EST-09: reception sees the payments of the stay here, since only an administrator reads `Payments`. */
    PAYMENT,

    /** RF-EST-07. Its reason is why an administrator let the guest leave with something to pay. */
    CHECKED_OUT,

    /** Decision 10A of M12: money given back by an administrator, with its reason. */
    REFUND,
}

/**
 * One change of a reservation, signed with who made it and the time of the server. The creation is
 * not an event: the reservation itself says who created it and when.
 */
data class ReservationEvent(
    val id: String,
    val type: ReservationEventType,
    val by: String,
    val at: Instant? = null,
    /** Why it was cancelled (RF-RES-06), or why a room that was not ready was handed over (RF-EST-03). */
    val reason: String? = null,
    /** What the reservation was and became, when it was modified. */
    val before: ReservationSnapshot? = null,
    val after: ReservationSnapshot? = null,
    /** RF-EST-09: what a payment was and how it came. */
    val amount: Long? = null,
    val method: PaymentMethod? = null,
)

/** What a modification changed, so the history names only that (decision 1A). */
enum class ReservationField {
    DAYS,
    ROOM,
    PEOPLE,
    RATE,
    TOTAL,
    SOURCE,
    NOTES,
}

/** The parts of the reservation that differ between [before] and [after]. */
val ReservationEvent.changedFields: List<ReservationField>
    get() {
        val old = before ?: return emptyList()
        val new = after ?: return emptyList()
        return listOfNotNull(
            ReservationField.DAYS.takeIf { old.stay != new.stay },
            ReservationField.ROOM.takeIf { old.roomNumber != new.roomNumber },
            ReservationField.PEOPLE.takeIf { old.adults != new.adults || old.children != new.children },
            ReservationField.RATE.takeIf { old.nightlyRate != new.nightlyRate },
            ReservationField.TOTAL.takeIf { old.total != new.total },
            ReservationField.SOURCE.takeIf { old.source != new.source },
            ReservationField.NOTES.takeIf { old.notes != new.notes },
        )
    }

/** An event of the history with the name of who made it, null when the employee is unknown. */
data class ReservationHistoryEntry(val event: ReservationEvent, val byName: String?)

/** Decision 1A: who created the reservation and when, and then each change, from the oldest. */
data class ReservationHistory(
    val createdByName: String?,
    val entries: List<ReservationHistoryEntry>,
)

/** RF-RES-09: an arrival of today, with how its room is now. */
data class TodayArrival(val reservation: Reservation, val roomStatus: RoomStatus?)

/**
 * RF-RES-07 and RF-RES-09: what reception has to do today. [overdue] are the confirmed reservations
 * whose day of arrival is over, to be marked as not arrived. [inHouse] are the guests in the hotel
 * (RF-EST-04), by room.
 */
data class TodayReservations(
    val today: CalendarDate,
    val arrivals: List<TodayArrival> = emptyList(),
    val departures: List<Reservation> = emptyList(),
    val overdue: List<Reservation> = emptyList(),
    val inHouse: List<Reservation> = emptyList(),
) {
    val isEmpty: Boolean get() = arrivals.isEmpty() && departures.isEmpty() && overdue.isEmpty()

    fun reservationOf(reservationId: String): Reservation? =
        (arrivals.map { it.reservation } + departures + overdue + inHouse).firstOrNull { it.id == reservationId }
}
