package com.peakdevcol.project.hotelmanagement.domain.repository

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.DepartureCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.Guest
import com.peakdevcol.project.hotelmanagement.domain.model.Payment
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.RoomNight
import kotlinx.coroutines.flow.Flow

/** RF-RES-01: the guests at `Guests`. Their data is personal: only reception and the administrators reach it (S9). */
interface GuestRepository {
    /** Up to [limit] guests that have [key] among their search keys, in no particular order. */
    suspend fun search(key: String, limit: Int): Result<List<Guest>>

    /** The guest with [guestId], or null when it does not exist. */
    suspend fun guest(guestId: String): Result<Guest?>

    /** The last [limit] guests created, the newest first. */
    suspend fun recent(limit: Int): Result<List<Guest>>

    suspend fun create(guest: Guest, createdBy: String): Result<Unit>

    /** Changes what the reception types, never the authorization of the data, which the check-in records. */
    suspend fun update(guest: Guest, updatedBy: String): Result<Unit>
}

/** RF-RES-02: the reservations at `Reservations`. They need connection (RNF-04). */
interface ReservationRepository {
    /** The confirmed reservations that arrive from [from] until the day before [until], and their changes. */
    fun observeConfirmedBetween(from: CalendarDate, until: CalendarDate): Flow<List<Reservation>>

    /**
     * Up to [limit] confirmed reservations that arrive on [from] or later, by arrival, the ones
     * after [after] when given, read once from the server.
     */
    suspend fun confirmedFrom(from: CalendarDate, after: Reservation?, limit: Int): Result<List<Reservation>>

    /** RF-RES-07 and RF-RES-09: the confirmed reservations that arrive on [date] or before, and their changes. */
    fun observeConfirmedUntil(date: CalendarDate): Flow<List<Reservation>>

    /**
     * RF-RES-04: every reservation, in any state, that arrives from [from] until the day before
     * [until], and their changes.
     */
    fun observeArrivingBetween(from: CalendarDate, until: CalendarDate): Flow<List<Reservation>>

    /** RF-RES-09: the guests in the hotel, whose check-in comes with M12, and their changes. */
    fun observeCheckedIn(): Flow<List<Reservation>>

    /** The reservation with [reservationId] as the server has it, or null when it does not exist. */
    suspend fun reservation(reservationId: String): Result<Reservation?>

    /**
     * RF-RES-03: creates the reservation and holds each of its nights in one transaction, with the
     * time of the server. If another reservation holds a night, nothing is created.
     */
    suspend fun create(reservation: Reservation): Result<Unit>
}

/**
 * RF-RES-05 to RF-RES-07: the changes of a confirmed reservation, each with its [ReservationEvent]
 * in the history and its nights moved or released in the same transaction. They need connection
 * (RNF-04) and fail with `ReservationError.Changed` when the reservation is no longer as [original].
 */
interface ReservationChangeRepository {
    /** Moves the reservation to [updated]: releases the nights it no longer holds and holds the new ones. */
    suspend fun modify(original: Reservation, updated: Reservation, event: ReservationEvent): Result<Unit>

    /** Cancels it or marks it as not arrived, as [event] says, and releases all its nights. */
    suspend fun close(original: Reservation, event: ReservationEvent): Result<Unit>
}

/**
 * RF-EST-01 to RF-EST-03: the check-in. The reservation, its event, the guest with the
 * authorization of their data (decision 6A of M12) and the room, which becomes occupied, are
 * written in one transaction with the time of the server. They need connection (RNF-04) and fail
 * with `ReservationError.Changed` when the reservation or [room] are no longer as they were seen.
 */
interface CheckInRepository {
    /** Checks in [original] as [checkedIn], which may be in another room: then its nights move there too. */
    suspend fun checkIn(original: Reservation, checkedIn: Reservation, guest: Guest, room: Room, event: ReservationEvent): Result<Unit>

    /** RF-EST-02: creates [reservation] already checked in, with its nights, in [room]. */
    suspend fun walkIn(reservation: Reservation, guest: Guest, room: Room, event: ReservationEvent): Result<Unit>
}

/**
 * RF-EST-09: the payments of a stay. The payment, what the reservation has paid and its event are
 * written in one transaction with the time of the server. It needs connection (RNF-04) and fails
 * with `ReservationError.Changed` when the reservation is no longer as [original].
 */
interface StayPaymentRepository {
    suspend fun register(original: Reservation, payment: Payment, event: ReservationEvent): Result<Unit>
}

/**
 * RF-EST-07: the check-out. The reservation as it ends ([departed]), its event, the nights it no
 * longer holds and its room, which becomes free and to be cleaned, are written in one transaction
 * with the time of the server. It needs connection (RNF-04) and fails with
 * `ReservationError.Changed` when the reservation is no longer as [original].
 */
interface CheckOutRepository {
    /** RF-LIM-01: the [cleaning] of the room it leaves goes in the same transaction (decision 6A of M15). */
    suspend fun checkOut(original: Reservation, departed: Reservation, event: ReservationEvent, cleaning: DepartureCleaning): Result<Unit>
}

/**
 * RF-EST-05 and RF-EST-06: the changes of a stay in the hotel. The reservation, its event, its
 * nights and its rooms are written in one transaction with the time of the server. They need
 * connection (RNF-04) and fail with `ReservationError.Changed` when the reservation is no longer as [original].
 */
interface StayChangeRepository {
    /** RF-EST-05: [updated] leaves on another day; its nights and the expected check-out of its room follow. */
    suspend fun changeCheckOut(original: Reservation, updated: Reservation, event: ReservationEvent): Result<Unit>

    /**
     * RF-EST-06: [updated] is in another room, which becomes occupied by it, from the night of
     * [from]: those nights move there and the room it leaves becomes free and to be cleaned. The
     * nights before stay in the room it leaves. Fails with `ReservationError.RoomNotReady` when the
     * new room is no longer as [room] was seen.
     */
    suspend fun changeRoom(original: Reservation, updated: Reservation, room: Room, from: CalendarDate, event: ReservationEvent, cleaning: DepartureCleaning): Result<Unit>
}

/** Decision 1A of the second PR of M11: the history of a reservation, read when its detail opens. */
interface ReservationHistoryRepository {
    /** Its events, from the oldest. */
    suspend fun events(reservationId: String): Result<List<ReservationEvent>>
}

/** RF-RES-03: the nights the reservations hold, at `RoomNights`. They carry no personal data. */
interface RoomNightRepository {
    /** The nights held from [from] until the night before [until], of every room, read from the server. */
    suspend fun nightsBetween(from: CalendarDate, until: CalendarDate): Result<List<RoomNight>>

    /** The nights of [roomId] held from [from] until the night before [until], read from the server. */
    suspend fun nightsOfRoomBetween(roomId: String, from: CalendarDate, until: CalendarDate): Result<List<RoomNight>>

    /** Item 8 of the review of 2026-12-21: every night of [roomId] held from [from] on, read from the server. */
    suspend fun nightsOfRoomFrom(roomId: String, from: CalendarDate): Result<List<RoomNight>>

    /** RF-LIM-02: the first nights of the stays that arrive on [date], live: few, and only that day. */
    fun observeArrivals(date: CalendarDate): Flow<List<RoomNight>>
}
