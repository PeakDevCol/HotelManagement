package com.peakdevcol.project.hotelmanagement.domain.model

import kotlin.time.Instant

/** The life of a reservation (section 6.9). */
enum class ReservationState {
    CONFIRMED,
    CHECKED_IN,
    CHECKED_OUT,
    CANCELLED,
    NO_SHOW,
}

/** RF-RES-02: how the reservation reached the hotel. */
enum class ReservationSource {
    DIRECT,
    PHONE,
    WHATSAPP,
    AGENCY,
}

/** Decision 4A of M11: a longer stay is made as two reservations. */
const val MAX_RESERVATION_NIGHTS = 30
const val MAX_RESERVATION_NOTES_LENGTH = 500

/**
 * The days of a stay, as days of Colombia: the guest arrives on [checkIn], which is the first
 * night, and leaves on the morning of [checkOut], so that day is not a night of the stay.
 */
data class Stay(val checkIn: CalendarDate, val checkOut: CalendarDate) {
    val nightCount: Int get() = (checkOut.epochDay - checkIn.epochDay).toInt()

    val nights: List<CalendarDate> get() = (0 until nightCount.coerceAtLeast(0)).map { checkIn.plusDays(it.toLong()) }
}

/**
 * RF-RES-02: one room for one guest between two days (P35). Each night keeps its own rate, so
 * seasons (RF-HAB-05) will not change the model. [guestName] and [roomNumber] are copies, so the
 * lists do not read the guest or the room.
 */
data class Reservation(
    val id: String,
    val guestId: String,
    val guestName: String,
    val roomId: String,
    val roomNumber: Int,
    val stay: Stay,
    val adults: Int,
    val children: Int,
    /** One rate per night, in pesos, with the tax included (decision 3A of M10). */
    val nightlyRates: List<Long>,
    /** The part of [total] that is tax. */
    val taxAmount: Long,
    val source: ReservationSource,
    val state: ReservationState = ReservationState.CONFIRMED,
    val notes: String = "",
    /** RF-EST-09: what the guest has paid, and the part of it that is tax (decision 8A of M12). */
    val paidAmount: Long = 0,
    val paidTaxAmount: Long = 0,
    /** Decision 5A of M12: who stays with the guest, registered at the check-in. */
    val companions: List<StayCompanion> = emptyList(),
    /** RF-EST-01: the real time of the arrival, from the server, and who received the guest. */
    val checkedInAt: Instant? = null,
    val checkedInBy: String? = null,
    /** RF-EST-07: the real time of the departure, from the server, and who checked the guest out. */
    val checkedOutAt: Instant? = null,
    val checkedOutBy: String? = null,
    val createdBy: String? = null,
    val createdAt: Instant? = null,
) {
    val total: Long get() = nightlyRates.sum()

    val people: Int get() = adults + children

    /** RF-EST-09: what is left to pay. */
    val balance: Long get() = total - paidAmount

    /**
     * Decision 8A of M12: the tax of a payment of [amount] is its share of the tax of the stay,
     * rounded down, and the payment that leaves nothing to pay takes the rest, so they add up exactly.
     */
    fun taxOfPayment(amount: Long): Long =
        if (paidAmount + amount == total) taxAmount - paidTaxAmount else if (total == 0L) 0 else amount * taxAmount / total

    /** RF-RES-03: the nights this reservation holds in `RoomNights`, the first one marked as the arrival. */
    val roomNights: List<RoomNight>
        get() = stay.nights.map { night -> RoomNight(roomId = roomId, date = night, reservationId = id, arrival = night == stay.checkIn) }

    // S9: the name of the guest never reaches a log through the text of the object.
    override fun toString(): String = "Reservation(id=$id, room=$roomNumber, stay=$stay, state=$state)"
}

/**
 * RF-RES-03: one night of one room, held by a reservation. Its id is the room and the day, and
 * the rules only create it when it does not exist, so two reservations never share a night.
 */
data class RoomNight(
    val roomId: String,
    val date: CalendarDate,
    /** Blank for a night held by a block (RF-MAN-03). */
    val reservationId: String = "",
    /** The first night of a reservation: housekeeping knows the arrivals of the day by it (RF-LIM-02). */
    val arrival: Boolean = false,
    /** RF-MAN-03: the block that holds the night instead of a reservation. */
    val blockId: String? = null,
) {
    val id: String get() = "${roomId}_${date.isoText}"
}

/** RF-RES-03: a room free for every night of a stay, with what the stay costs in it. */
data class AvailableRoom(
    val room: Room,
    val type: RoomType,
    /** Each night at the base rate of the type, with the tax included. */
    val nightlyRate: Long,
    /** The rate of the tax of the type, if it is active, in hundredths of a point. */
    val taxRate: Int,
)

/** What the reservation would cost at [nightlyRate] for [nights] nights, and the tax it includes. */
data class StayPrice(val nightlyRate: Long, val nights: Int, val taxRate: Int) {
    val total: Long get() = nightlyRate * nights
    val taxAmount: Long get() = taxIncludedIn(total, taxRate)
}

/** Why a reservation was not made, or the free rooms were not found. */
sealed class ReservationError(message: String) : Exception(message) {
    data object CheckOutNotAfterCheckIn : ReservationError("The check-out must be after the check-in")
    data object TooManyNights : ReservationError("A reservation has at most $MAX_RESERVATION_NIGHTS nights")
    data object ArrivalInThePast : ReservationError("The arrival cannot be before today")
    data object NoAdults : ReservationError("At least one adult")
    data object OverCapacity : ReservationError("More people than the room takes")
    data object MissingGuest : ReservationError("The reservation needs a guest")
    data object MissingRoom : ReservationError("The reservation needs a free room")
    data object InvalidRate : ReservationError("The rate must be greater than zero")

    /** RF-RES-02: only an administrator changes the base rate of the type. */
    data object RateNotAllowed : ReservationError("Only an administrator changes the rate")

    /** RF-RES-03: someone else reserved one of these nights in the meantime. */
    data class NightsTaken(val nights: List<CalendarDate>) : ReservationError("Some nights are no longer free")

    /** RF-MAN-03: the room is out of service from [since], with no end date. */
    data class RoomOutOfService(val since: CalendarDate) : ReservationError("The room is out of service")

    /** The chosen room cannot take the stay any more: the screen looks for another. */
    val takesAnotherRoom: Boolean get() = this is NightsTaken || this is RoomOutOfService

    /** Someone else changed, cancelled or checked in the reservation in the meantime. */
    data object Changed : ReservationError("The reservation changed in the meantime")

    /** RF-RES-06: a cancellation keeps its reason. */
    data object BlankReason : ReservationError("The reason is required")

    /** RF-RES-07: a guest is marked as not arrived only once the operational day of the arrival is over. */
    data object NotOverdue : ReservationError("The day of the arrival is not over yet")
    data object NoSession : ReservationError("There is no session")
    data object NotAllowed : ReservationError("Only reception and the administrators make reservations")

    /** Decision 4A of M12: the check-in is made on the operational day of the arrival. */
    data object NotArrivalDay : ReservationError("The check-in is made on the day of the arrival")

    /** RF-EST-01: the check-in needs the document of the guest (decision 5A of M11). */
    data object GuestWithoutDocument : ReservationError("The guest needs a document")
    data object DuplicateDocument : ReservationError("Another guest has that document")

    /** Decision 5A of M12: the companion at [index] has no name, or is an adult without a document. */
    data class IncompleteCompanion(val index: Int) : ReservationError("A companion is incomplete")

    /** Decision 6A of M12: every check-in records that the guest authorized the treatment of their data. */
    data object NoDataConsent : ReservationError("The authorization of the data is required")

    /** RF-EST-03: only a Disponible room is handed over; an administrator hands over one being cleaned with a reason. */
    data class RoomNotReady(val status: RoomStatus) : ReservationError("The room is not ready")

    /** Decision 1A of the second PR of M12: from $1 up to what is left to pay. */
    data object InvalidPaymentAmount : ReservationError("The payment must be from 1 peso up to the balance")

    /** Decision 4A of the third PR of M12: a refund is from $1 up to what was paid, with its reason. */
    data object InvalidRefundAmount : ReservationError("The refund must be from 1 peso up to what was paid")

    /** RF-EST-07: the check-out needs the balance at zero, unless an administrator gives a reason. */
    data class BalanceNotSettled(val balance: Long) : ReservationError("Something is left to pay")

    /** Decisions 9A and 10A of M12: leaving early, the guest paid more than the shorter stay costs; an administrator refunds it first. */
    data class CreditToRefund(val credit: Long) : ReservationError("The guest paid more than the stay costs")

    /** Decision 4A of 2026-12-12: [amount] was charged, of the stay or its orders, but what followed failed with [checkOutError]. */
    data class PaidButNotCheckedOut(val amount: Long, val checkOutError: ReservationError) : ReservationError("The payment went in, the check-out did not")

    /** Decision of 2026-12-29: [amount] was charged, of the stay or its orders, but the next order failed with [chargeError]. */
    data class PartlyCharged(val amount: Long, val chargeError: ReservationError) : ReservationError("Part of the payment went in, the rest did not")

    /** RF-EST-07 and RF-EST-09: an order to the room was charged, reopened or cancelled on another device before it was charged here. */
    data object OrdersChanged : ReservationError("The orders to the room changed in the meantime")

    /** Redesign of 2026-12-26: what is owed is no longer what the button said, so nothing was charged. */
    data object ChargeChanged : ReservationError("The amount to charge changed in the meantime")

    /** RF-EST-05: the new check-out is tomorrow at least; leaving today is the check-out. */
    data object CheckOutNotAfterToday : ReservationError("The new check-out must be tomorrow or later")

    /** Decision of 2026-12-25: the day the guest left is asked only once the expected day passed, up to today. */
    data object InvalidDepartureDay : ReservationError("The guest cannot have left on that day")

    /** RF-EST-06: the stay has no nights left to move; it is extended first. */
    data object NoNightsLeft : ReservationError("The stay has no nights left")

    /** RNF-04: reservations need connection, so two devices never hold the same night. */
    data object NoConnection : ReservationError("There is no connection")
    data object Unknown : ReservationError("Unknown error")
}

/** Decision 2A of M11: whether the guest has words that start with what was typed, or the room is the number typed. */
fun Reservation.matches(query: String): Boolean {
    val typed = query.trim()
    if (typed.isEmpty()) return true
    if (typed.all(Char::isDigit)) return roomNumber.toString().startsWith(typed)
    val nameWords = guestName.searchable().split(' ')
    return typed.searchable().split(Regex("\\s+")).all { word -> nameWords.any { it.startsWith(word) } }
}

/** RF-RES-07: confirmed, and the operational day of its arrival is over without a check-in. */
fun Reservation.isOverdue(today: CalendarDate): Boolean = state == ReservationState.CONFIRMED && stay.checkIn < today

/**
 * Decision 3A of M11: the rate of each night in a room of [type]. A reservation being changed
 * keeps its rate while its room is of the same type as before; otherwise, the base rate of the type.
 */
fun nightlyRateIn(type: RoomType, changing: Reservation?, typeBefore: String?): Long =
    if (changing != null && type.id == typeBefore) changing.nightlyRates.first() else type.baseRate

/** RF-RES-02 and decision 4A: a stay that starts today or later and lasts from 1 to 30 nights. */
fun Stay.check(today: CalendarDate): ReservationError? = when {
    checkOut <= checkIn -> ReservationError.CheckOutNotAfterCheckIn
    nightCount > MAX_RESERVATION_NIGHTS -> ReservationError.TooManyNights
    checkIn < today -> ReservationError.ArrivalInThePast
    else -> null
}

/** RF-RES-02: at least one adult, and no more people than the room takes. Children count. */
fun checkPeople(adults: Int, children: Int, capacity: Int): ReservationError? = when {
    adults < 1 -> ReservationError.NoAdults
    children < 0 || adults + children > capacity -> ReservationError.OverCapacity
    else -> null
}

/** RF-RES-03: the rooms whose type takes [adults] and [children]. */
fun List<AvailableRoom>.takingPeople(adults: Int, children: Int): List<AvailableRoom> =
    filter { checkPeople(adults, children, it.type.capacity) == null }
