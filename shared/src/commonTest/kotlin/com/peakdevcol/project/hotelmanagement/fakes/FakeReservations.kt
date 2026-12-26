package com.peakdevcol.project.hotelmanagement.fakes

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.DepartureCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.Guest
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.Payment
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationSource
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.RoomNight
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.searchKeys
import com.peakdevcol.project.hotelmanagement.domain.repository.CheckInRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.CheckOutRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.GuestRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ReservationChangeRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ReservationHistoryRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ReservationRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomNightRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.StayChangeRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.StayPaymentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Instant

fun day(text: String): CalendarDate = CalendarDate.parse(text)!!

/** A clock stopped at [text], an instant like `2026-11-22T15:00:00Z`. */
fun clockAt(text: String): Clock = object : Clock {
    override fun now(): Instant = Instant.parse(text)
}

fun guest(id: String, fullName: String, phone: String = "3001234567") = Guest(id = id, fullName = fullName, phone = phone)

fun reservation(
    id: String,
    roomId: String,
    checkIn: String,
    checkOut: String,
    roomNumber: Int = 204,
    guestName: String = "Ana Rojas",
    rate: Long = 250_000,
) = Reservation(
    id = id,
    guestId = "guest-$id",
    guestName = guestName,
    roomId = roomId,
    roomNumber = roomNumber,
    stay = Stay(day(checkIn), day(checkOut)),
    adults = 2,
    children = 0,
    nightlyRates = List(Stay(day(checkIn), day(checkOut)).nightCount) { rate },
    taxAmount = 0,
    source = ReservationSource.PHONE,
)

/** The guests, found like Firestore finds them: by one of their search keys. */
class FakeGuestRepository(vararg guests: Guest) : GuestRepository {
    val guests = MutableStateFlow(guests.toList())
    var failure: Throwable? = null
    val searchedKeys = mutableListOf<String>()

    override suspend fun search(key: String, limit: Int): Result<List<Guest>> {
        failure?.let { return Result.failure(it) }
        searchedKeys += key
        return Result.success(guests.value.filter { key in it.searchKeys }.take(limit))
    }

    override suspend fun guest(guestId: String): Result<Guest?> {
        failure?.let { return Result.failure(it) }
        return Result.success(guests.value.firstOrNull { it.id == guestId })
    }

    // The guests are kept in the order they were created.
    override suspend fun recent(limit: Int): Result<List<Guest>> {
        failure?.let { return Result.failure(it) }
        return Result.success(guests.value.reversed().take(limit))
    }

    override suspend fun create(guest: Guest, createdBy: String): Result<Unit> {
        failure?.let { return Result.failure(it) }
        guests.value += guest
        return Result.success(Unit)
    }

    override suspend fun update(guest: Guest, updatedBy: String): Result<Unit> {
        failure?.let { return Result.failure(it) }
        guests.value = guests.value.map { if (it.id == guest.id) guest else it }
        return Result.success(Unit)
    }
}

/**
 * The reservations, the nights they hold and their history. Like the rules of Firestore, a
 * reservation is not created or moved onto a night another one holds, and then nothing of it is
 * stored; like the transaction, a change fails when the reservation is no longer as it was seen.
 */
class FakeReservationRepository(vararg reservations: Reservation) :
    ReservationRepository, RoomNightRepository, ReservationChangeRepository, ReservationHistoryRepository {
    val reservations = MutableStateFlow(reservations.toList())
    val nights = MutableStateFlow(reservations.flatMap { it.roomNights })
    val events = mutableMapOf<String, List<ReservationEvent>>()
    var readFailure: Throwable? = null
    var createFailure: Throwable? = null
    var changeFailure: Throwable? = null
    /** How many times the nights of a range were read from the server. */
    var nightReads = 0

    /** Another device that reserves [night] right before this one creates its reservation. */
    var nightTakenMeanwhile: RoomNight? = null

    override fun observeConfirmedBetween(from: CalendarDate, until: CalendarDate): Flow<List<Reservation>> =
        readFailure?.let { error -> flow { throw error } }
            ?: reservations.map { all -> all.filter { it.state == ReservationState.CONFIRMED && it.stay.checkIn >= from && it.stay.checkIn < until } }

    /** The pages read from the server, as (first day, the reservation they start after). */
    val confirmedPageReads = mutableListOf<Pair<CalendarDate, String?>>()

    override suspend fun confirmedFrom(from: CalendarDate, after: Reservation?, limit: Int): Result<List<Reservation>> {
        readFailure?.let { return Result.failure(it) }
        confirmedPageReads += from to after?.id
        val byArrival = reservations.value
            .filter { it.state == ReservationState.CONFIRMED && it.stay.checkIn >= from }
            .sortedWith(compareBy({ it.stay.checkIn }, { it.id }))
        val afterCursor = byArrival.filter { reservation ->
            after == null || compareValuesBy(reservation, after, { it.stay.checkIn }, { it.id }) > 0
        }
        return Result.success(afterCursor.take(limit))
    }

    override fun observeConfirmedUntil(date: CalendarDate): Flow<List<Reservation>> =
        readFailure?.let { error -> flow { throw error } }
            ?: reservations.map { all -> all.filter { it.state == ReservationState.CONFIRMED && it.stay.checkIn <= date } }

    /** The first day of each range of arrivals listened to for the calendar. */
    val arrivingReads = mutableListOf<CalendarDate>()

    override fun observeArrivingBetween(from: CalendarDate, until: CalendarDate): Flow<List<Reservation>> {
        arrivingReads += from
        return readFailure?.let { error -> flow { throw error } }
            ?: reservations.map { all -> all.filter { it.stay.checkIn >= from && it.stay.checkIn < until } }
    }

    override fun observeCheckedIn(): Flow<List<Reservation>> = reservations.map { all -> all.filter { it.state == ReservationState.CHECKED_IN } }

    override suspend fun reservation(reservationId: String): Result<Reservation?> {
        readFailure?.let { return Result.failure(it) }
        return Result.success(reservations.value.firstOrNull { it.id == reservationId })
    }

    override suspend fun modify(original: Reservation, updated: Reservation, event: ReservationEvent): Result<Unit> {
        changeFailure?.let { return Result.failure(it) }
        nightTakenMeanwhile?.let { nights.value += it }
        if (!isAsStored(original)) return Result.failure(ReservationError.Changed)
        val heldByOthers = nights.value.filter { it.reservationId != original.id }.map { it.id }.toSet()
        if (updated.roomNights.any { it.id in heldByOthers }) return Result.failure(ReservationError.NotAllowed)
        replace(updated)
        nights.value = nights.value.filter { it.reservationId != original.id } + updated.roomNights
        events[original.id] = events[original.id].orEmpty() + event
        return Result.success(Unit)
    }

    override suspend fun close(original: Reservation, event: ReservationEvent): Result<Unit> {
        changeFailure?.let { return Result.failure(it) }
        if (!isAsStored(original)) return Result.failure(ReservationError.Changed)
        val state = if (event.type == ReservationEventType.NO_SHOW) ReservationState.NO_SHOW else ReservationState.CANCELLED
        replace(original.copy(state = state))
        nights.value = nights.value.filter { it.reservationId != original.id }
        events[original.id] = events[original.id].orEmpty() + event
        return Result.success(Unit)
    }

    override suspend fun events(reservationId: String): Result<List<ReservationEvent>> {
        readFailure?.let { return Result.failure(it) }
        return Result.success(events[reservationId].orEmpty())
    }

    private fun isAsStored(seen: Reservation): Boolean = reservations.value.firstOrNull { it.id == seen.id } == seen

    private fun replace(reservation: Reservation) {
        reservations.value = reservations.value.map { if (it.id == reservation.id) reservation else it }
    }

    override suspend fun create(reservation: Reservation): Result<Unit> {
        createFailure?.let { return Result.failure(it) }
        nightTakenMeanwhile?.let { nights.value += it }
        val held = nights.value.map { it.id }.toSet()
        if (reservation.roomNights.any { it.id in held }) return Result.failure(ReservationError.NotAllowed)
        reservations.value += reservation
        nights.value += reservation.roomNights
        return Result.success(Unit)
    }

    override suspend fun nightsBetween(from: CalendarDate, until: CalendarDate): Result<List<RoomNight>> {
        nightReads++
        readFailure?.let { return Result.failure(it) }
        return Result.success(nights.value.filter { it.date >= from && it.date < until })
    }

    override suspend fun nightsOfRoomBetween(roomId: String, from: CalendarDate, until: CalendarDate): Result<List<RoomNight>> =
        nightsBetween(from, until).map { nights -> nights.filter { it.roomId == roomId } }

    override suspend fun nightsOfRoomFrom(roomId: String, from: CalendarDate): Result<List<RoomNight>> =
        nightsBetween(from, CalendarDate.fromEpochDay(Long.MAX_VALUE / 2)).map { nights -> nights.filter { it.roomId == roomId } }

    override fun observeArrivals(date: CalendarDate): Flow<List<RoomNight>> = nights.map { all -> all.filter { it.date == date && it.arrival } }
}

/**
 * RF-EST-01 and RF-EST-02: the check-in over the same fakes the board and the reservations read.
 * Like the transaction, it fails when the reservation or the room are no longer as seen, and like
 * the rules, when a night is held by another reservation; then nothing of it is stored.
 */
class FakeCheckInRepository(
    private val reservations: FakeReservationRepository,
    private val rooms: FakeRoomRepository,
    private val guests: FakeGuestRepository,
    private val now: Instant = Instant.parse("2026-11-22T15:00:00Z"),
) : CheckInRepository {
    var failure: Throwable? = null
    val checkedInGuests = mutableListOf<Guest>()

    override suspend fun checkIn(original: Reservation, checkedIn: Reservation, guest: Guest, room: Room, event: ReservationEvent): Result<Unit> {
        failure?.let { return Result.failure(it) }
        reservations.nightTakenMeanwhile?.let { reservations.nights.value += it }
        if (reservations.reservations.value.firstOrNull { it.id == original.id } != original || !isAsSeen(room)) return Result.failure(ReservationError.Changed)
        if (heldByOthers(checkedIn)) return Result.failure(ReservationError.NotAllowed)
        val stored = checkedIn.copy(checkedInAt = now)
        reservations.reservations.value = reservations.reservations.value.map { if (it.id == original.id) stored else it }
        reservations.nights.value = reservations.nights.value.filter { it.reservationId != original.id } + checkedIn.roomNights
        writeRest(stored, guest, event)
        return Result.success(Unit)
    }

    override suspend fun walkIn(reservation: Reservation, guest: Guest, room: Room, event: ReservationEvent): Result<Unit> {
        failure?.let { return Result.failure(it) }
        reservations.nightTakenMeanwhile?.let { reservations.nights.value += it }
        if (!isAsSeen(room)) return Result.failure(ReservationError.Changed)
        if (heldByOthers(reservation)) return Result.failure(ReservationError.NotAllowed)
        val stored = reservation.copy(checkedInAt = now, createdAt = now)
        reservations.reservations.value += stored
        reservations.nights.value += reservation.roomNights
        writeRest(stored, guest, event)
        return Result.success(Unit)
    }

    private fun isAsSeen(seen: Room): Boolean {
        val current = rooms.rooms.value.firstOrNull { it.id == seen.id } ?: return false
        return current.active && current.occupancy == Occupancy.VACANT && current.housekeeping == seen.housekeeping
    }

    private fun heldByOthers(reservation: Reservation): Boolean {
        val held = reservations.nights.value.filter { it.reservationId != reservation.id }.map { it.id }.toSet()
        return reservation.roomNights.any { it.id in held }
    }

    private fun writeRest(reservation: Reservation, guest: Guest, event: ReservationEvent) {
        val consented = guest.copy(dataConsentAt = now)
        checkedInGuests += consented
        guests.guests.value = guests.guests.value.map { if (it.id == guest.id) consented else it }
        reservations.events[reservation.id] = reservations.events[reservation.id].orEmpty() + event.copy(at = now)
        rooms.rooms.value = rooms.rooms.value.map { stored ->
            if (stored.id == reservation.roomId) {
                stored.copy(occupancy = Occupancy.OCCUPIED, expectedCheckOutDate = reservation.stay.checkOut, stayReservationId = reservation.id)
            } else {
                stored
            }
        }
    }
}

/**
 * RF-EST-09: the payments of the stays, over the same reservations the screens read. Like the
 * transaction, a payment fails when the reservation is no longer as it was seen.
 */
class FakeStayPaymentRepository(private val reservations: FakeReservationRepository) : StayPaymentRepository {
    val payments = mutableListOf<Payment>()
    var failure: Throwable? = null

    override suspend fun register(original: Reservation, payment: Payment, event: ReservationEvent): Result<Unit> {
        failure?.let { return Result.failure(it) }
        if (reservations.reservations.value.firstOrNull { it.id == original.id } != original) return Result.failure(ReservationError.Changed)
        val paid = original.copy(paidAmount = original.paidAmount + payment.amount, paidTaxAmount = original.paidTaxAmount + payment.taxAmount)
        reservations.reservations.value = reservations.reservations.value.map { if (it.id == original.id) paid else it }
        reservations.events[original.id] = reservations.events[original.id].orEmpty() + event
        payments += payment
        return Result.success(Unit)
    }
}

/**
 * RF-EST-07: the check-out over the same reservations and rooms the screens read. Like the
 * transaction, it fails when the reservation is no longer as it was seen.
 */
class FakeCheckOutRepository(
    private val reservations: FakeReservationRepository,
    private val rooms: FakeRoomRepository,
    private val now: Instant = Instant.parse("2026-11-22T15:00:00Z"),
) : CheckOutRepository {
    var failure: Throwable? = null

    /** RF-LIM-01: the cleaning of each room a check-out left, as the transaction got it. */
    val cleanings = mutableListOf<DepartureCleaning>()

    override suspend fun checkOut(original: Reservation, departed: Reservation, event: ReservationEvent, cleaning: DepartureCleaning): Result<Unit> {
        failure?.let { return Result.failure(it) }
        cleanings += cleaning
        if (reservations.reservations.value.firstOrNull { it.id == original.id } != original) return Result.failure(ReservationError.Changed)
        val stored = departed.copy(checkedOutAt = now)
        reservations.reservations.value = reservations.reservations.value.map { if (it.id == original.id) stored else it }
        reservations.nights.value = reservations.nights.value.filter { it.reservationId != original.id } + departed.roomNights
        reservations.events[original.id] = reservations.events[original.id].orEmpty() + event
        rooms.rooms.value = rooms.rooms.value.map { room ->
            if (room.id == original.roomId) {
                room.copy(occupancy = Occupancy.VACANT, housekeeping = Housekeeping.DIRTY, expectedCheckOutDate = null, stayReservationId = null)
            } else {
                room
            }
        }
        return Result.success(Unit)
    }
}

/** RF-EST-05 and RF-EST-06: like Firestore, a night held by another reservation undoes the whole change. */
class FakeStayChangeRepository(
    private val reservations: FakeReservationRepository,
    private val rooms: FakeRoomRepository,
) : StayChangeRepository {
    var failure: Throwable? = null

    override suspend fun changeCheckOut(original: Reservation, updated: Reservation, event: ReservationEvent): Result<Unit> {
        check(original)?.let { return Result.failure(it) }
        val kept = reservations.nights.value.filterNot { it.reservationId == original.id && it.date >= updated.stay.checkOut }
        val added = updated.roomNights.filter { it.date >= original.stay.checkOut }
        if (added.any { night -> kept.any { it.id == night.id } }) return Result.failure(ReservationError.NotAllowed)
        save(original, updated, event, kept + added)
        rooms.rooms.value = rooms.rooms.value.map { if (it.id == original.roomId) it.copy(expectedCheckOutDate = updated.stay.checkOut) else it }
        return Result.success(Unit)
    }

    /** RF-LIM-01: the cleaning of each room a stay left, as the transaction got it. */
    val cleanings = mutableListOf<DepartureCleaning>()

    override suspend fun changeRoom(original: Reservation, updated: Reservation, room: Room, from: CalendarDate, event: ReservationEvent, cleaning: DepartureCleaning): Result<Unit> {
        check(original)?.let { return Result.failure(it) }
        cleanings += cleaning
        val kept = reservations.nights.value.filterNot { it.reservationId == original.id && it.date >= from }
        val added = updated.roomNights.filter { it.date >= from }
        if (added.any { night -> kept.any { it.id == night.id } }) return Result.failure(ReservationError.NotAllowed)
        save(original, updated, event, kept + added)
        rooms.rooms.value = rooms.rooms.value.map {
            when (it.id) {
                original.roomId -> it.copy(occupancy = Occupancy.VACANT, housekeeping = Housekeeping.DIRTY, expectedCheckOutDate = null, stayReservationId = null)
                updated.roomId -> it.copy(occupancy = Occupancy.OCCUPIED, expectedCheckOutDate = updated.stay.checkOut, stayReservationId = updated.id)
                else -> it
            }
        }
        return Result.success(Unit)
    }

    private fun check(original: Reservation): Throwable? =
        failure ?: ReservationError.Changed.takeIf { reservations.reservations.value.firstOrNull { it.id == original.id } != original }

    private fun save(original: Reservation, updated: Reservation, event: ReservationEvent, nights: List<RoomNight>) {
        reservations.reservations.value = reservations.reservations.value.map { if (it.id == original.id) updated else it }
        reservations.nights.value = nights
        reservations.events[original.id] = reservations.events[original.id].orEmpty() + event
    }
}
