package com.peakdevcol.project.hotelmanagement.domain.model

/** RF-RES-09: an arrival of today, with how its room is now and the open cleaning of that room. */
data class TodayArrival(val reservation: Reservation, val roomStatus: RoomStatus?, val cleaning: RoomTask? = null) {
    /** What reception does next with the arrival, from the redesign of 2026-12-26. */
    val step: ArrivalStep
        get() = when (roomStatus) {
            RoomStatus.DIRTY -> when {
                cleaning == null -> ArrivalStep.CheckIn
                cleaning.priority == TaskPriority.URGENT -> ArrivalStep.Prioritized
                else -> ArrivalStep.Prioritize(cleaning)
            }
            RoomStatus.CLEANING, RoomStatus.OCCUPIED -> ArrivalStep.Wait
            RoomStatus.MAINTENANCE -> ArrivalStep.ChangeRoom
            RoomStatus.AVAILABLE, null -> ArrivalStep.CheckIn
        }
}

/**
 * The step of an arrival. Opening its reservation always leads to the check-in too, where the
 * reception picks another room or an administrator hands over one that is not ready (RF-EST-03).
 */
sealed interface ArrivalStep {
    /** The room is ready, or it is to clean and no open cleaning can be put first. */
    data object CheckIn : ArrivalStep

    /** RF-LIM-02 with decision 7A of M15: [cleaning] goes first in its list. */
    data class Prioritize(val cleaning: RoomTask) : ArrivalStep
    data object Prioritized : ArrivalStep

    /** The room is being cleaned, or its guest has not left. */
    data object Wait : ArrivalStep
    data object ChangeRoom : ArrivalStep
}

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
    /** The orders to a room that are not paid yet, by the number of the room. */
    val unpaidOrders: Map<Int, List<Order>> = emptyMap(),
) {
    val isEmpty: Boolean get() = arrivals.isEmpty() && departures.isEmpty() && overdue.isEmpty()

    fun reservationOf(reservationId: String): Reservation? =
        (arrivals.map { it.reservation } + departures + overdue + inHouse).firstOrNull { it.id == reservationId }

    /** RF-EST-07: what [stay] owes, with the orders to its room. */
    fun accountOf(stay: Reservation): RoomAccount = stay.accountWith(unpaidOrders[stay.roomNumber].orEmpty())

    /** Only what has the guest or the room of [query]. */
    fun matching(query: String): TodayReservations = copy(
        arrivals = arrivals.filter { it.reservation.matches(query) },
        departures = departures.filter { it.matches(query) },
        overdue = overdue.filter { it.matches(query) },
        inHouse = inHouse.filter { it.matches(query) },
    )
}
