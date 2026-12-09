package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.CheckInDetails
import com.peakdevcol.project.hotelmanagement.domain.model.StayCompanion
import com.peakdevcol.project.hotelmanagement.domain.model.Guest
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.GuestError
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_RESERVATION_NOTES_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.isReceptionOrAdmin
import com.peakdevcol.project.hotelmanagement.domain.model.checkInBlocker
import com.peakdevcol.project.hotelmanagement.domain.model.checkedCompanions
import com.peakdevcol.project.hotelmanagement.domain.model.completedFor
import com.peakdevcol.project.hotelmanagement.domain.model.newId
import com.peakdevcol.project.hotelmanagement.domain.model.snapshot
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.CheckInRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.GuestRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ReservationRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.UserRepository
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

/** What the check-in writes, once checked: the guest with their document, who stays with them and why a room that was not ready was handed over. */
data class PreparedCheckIn(val guest: Guest, val companions: List<StayCompanion>, val handoverReason: String?)

/**
 * RF-EST-01 and RF-EST-03: the checks the check-in with and without a reservation share. The
 * guest has a document nobody else has, every companion is complete (decision 5A), the data is
 * authorized (decision 6A), and the room is Disponible or an administrator gives a reason.
 */
class CheckInPreparer(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val guestRepository: GuestRepository,
) {
    /** The employee who receives the guest: reception or an administrator, with a session. */
    suspend fun receiver(): Result<User> {
        val user = authRepository.currentUserId()?.let { userRepository.observeUser(it).first() } ?: return Result.failure(ReservationError.NoSession)
        return if (!user.isReceptionOrAdmin) Result.failure(ReservationError.NotAllowed) else Result.success(user)
    }

    suspend fun prepare(guest: Guest, details: CheckInDetails, adults: Int, children: Int, room: Room, byAdministrator: Boolean): Result<PreparedCheckIn> {
        val completed = guest.completedFor(details).getOrElse { return Result.failure(it.asReservationError()) }
        val documentTaken = guestRepository.hasDocumentOfAnother(completed).getOrElse { return Result.failure(it.asReservationError()) }
        if (documentTaken) return Result.failure(ReservationError.DuplicateDocument)
        val companions = details.checkedCompanions(adults, children).getOrElse { return Result.failure(it) }
        if (!details.dataConsent) return Result.failure(ReservationError.NoDataConsent)
        room.checkInBlocker(byAdministrator, details.handoverReason)?.let { return Result.failure(it) }
        val reason = details.handoverReason.trim().take(MAX_RESERVATION_NOTES_LENGTH).takeIf { room.housekeeping != Housekeeping.CLEAN }
        return Result.success(PreparedCheckIn(completed, companions, reason))
    }

    private fun Throwable.asReservationError(): ReservationError = when (this) {
        is ReservationError -> this
        GuestError.DuplicateDocument -> ReservationError.DuplicateDocument
        GuestError.NoConnection -> ReservationError.NoConnection
        GuestError.NotAllowed -> ReservationError.NotAllowed
        else -> ReservationError.Unknown
    }
}

/** What the check-in of a reservation starts from: the reservation, its guest, its room and the day. */
data class CheckInStart(
    val reservation: Reservation,
    val guest: Guest,
    /** Null when the room no longer exists. */
    val room: Room?,
    val today: CalendarDate,
    /** RF-EST-03: only an administrator hands over a room that is not ready. */
    val byAdministrator: Boolean,
)

/** RF-EST-01: reads the reservation and its guest as the server has them, so the check-in starts from what they are. */
class LoadCheckInUseCase(
    private val checkInPreparer: CheckInPreparer,
    private val reservationRepository: ReservationRepository,
    private val guestRepository: GuestRepository,
    private val roomRepository: RoomRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(reservationId: String): Result<CheckInStart> {
        val user = checkInPreparer.receiver().getOrElse { return Result.failure(it) }
        val reservation = reservationRepository.reservation(reservationId).getOrElse { return Result.failure(it) }
            ?.takeIf { it.state == ReservationState.CONFIRMED }
            ?: return Result.failure(ReservationError.Changed)
        val today = settingsRepository.reservationToday(clock)
        if (reservation.stay.checkIn != today) return Result.failure(ReservationError.NotArrivalDay)
        val guest = guestRepository.guest(reservation.guestId).getOrElse { return Result.failure(ReservationError.NoConnection) }
            ?: return Result.failure(ReservationError.MissingGuest)
        val room = roomRepository.observeRooms().first().firstOrNull { it.id == reservation.roomId }
        return Result.success(CheckInStart(reservation, guest, room, today, byAdministrator = user.type == UserType.ADMIN))
    }
}

/**
 * RF-EST-01 and RF-EST-03: the guest of a confirmed reservation arrives. It is made on the
 * operational day of the arrival (decision 4A). If the room is not ready, the reception moves
 * the reservation to a Disponible one in the same check-in, with the checks of RF-RES-05 and the
 * rate of decision 3A of M11; an administrator may hand it over anyway, with a reason.
 */
class CheckInUseCase(
    private val checkInPreparer: CheckInPreparer,
    private val guestRepository: GuestRepository,
    private val roomRepository: RoomRepository,
    private val stayPlanner: StayPlanner,
    private val settingsRepository: SettingsRepository,
    private val checkInRepository: CheckInRepository,
    private val clock: Clock = Clock.System,
) {
    /** [original] is the reservation as the employee saw it, and [roomId] the room the guest gets. */
    suspend operator fun invoke(original: Reservation, roomId: String, details: CheckInDetails): Result<Reservation> {
        val user = checkInPreparer.receiver().getOrElse { return Result.failure(it) }
        val byAdministrator = user.type == UserType.ADMIN
        if (original.state != ReservationState.CONFIRMED) return Result.failure(ReservationError.Changed)
        if (original.stay.checkIn != settingsRepository.reservationToday(clock)) return Result.failure(ReservationError.NotArrivalDay)
        val guest = guestRepository.guest(original.guestId).getOrElse { return Result.failure(ReservationError.NoConnection) }
            ?: return Result.failure(ReservationError.MissingGuest)
        val inRoom = movedTo(original, roomId, byAdministrator).getOrElse { return Result.failure(it) }
        val room = roomRepository.observeRooms().first().firstOrNull { it.id == inRoom.roomId } ?: return Result.failure(ReservationError.MissingRoom)
        val prepared = checkInPreparer.prepare(guest, details, original.adults, original.children, room, byAdministrator)
            .getOrElse { return Result.failure(it) }
        val checkedIn = inRoom.copy(state = ReservationState.CHECKED_IN, companions = prepared.companions, checkedInBy = user.id)
        val moved = inRoom.roomId != original.roomId
        val event = ReservationEvent(
            id = newId(),
            type = ReservationEventType.CHECKED_IN,
            by = user.id,
            reason = prepared.handoverReason,
            before = original.snapshot().takeIf { moved },
            after = inRoom.snapshot().takeIf { moved },
        )
        return checkInRepository.checkIn(original, checkedIn, prepared.guest, room, event).fold(
            onSuccess = { Result.success(checkedIn) },
            onFailure = { error -> Result.failure(stayPlanner.nightsTaken(inRoom.roomId, inRoom.stay, changing = original).getOrNull() ?: error) },
        )
    }

    // The same reservation in another room, priced as a modification (decision 3A of M11).
    private suspend fun movedTo(original: Reservation, roomId: String, byAdministrator: Boolean): Result<Reservation> {
        if (roomId == original.roomId) return Result.success(original)
        val request = StayRequest(roomId, original.stay, original.adults, original.children, nightlyRate = null)
        val planned = stayPlanner.plan(request, byAdministrator, changing = original).getOrElse { return Result.failure(it) }
        return Result.success(
            original.copy(
                roomId = planned.room.id,
                roomNumber = planned.room.number,
                nightlyRates = List(planned.price.nights) { planned.price.nightlyRate },
                taxAmount = planned.price.taxAmount,
            ),
        )
    }
}

/**
 * RF-EST-02 with decision 3A: a guest who arrives without a reservation. The reservation is
 * created already checked in, with its nights, in one transaction and with the checks of
 * RF-RES-03, so the room cannot be taken by someone else in the meantime.
 */
class WalkInUseCase(
    private val checkInPreparer: CheckInPreparer,
    private val stayPlanner: StayPlanner,
    private val settingsRepository: SettingsRepository,
    private val checkInRepository: CheckInRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(request: ReservationRequest, details: CheckInDetails): Result<Reservation> {
        val user = checkInPreparer.receiver().getOrElse { return Result.failure(it) }
        val byAdministrator = user.type == UserType.ADMIN
        val guest = request.guest ?: return Result.failure(ReservationError.MissingGuest)
        if (request.stay.checkIn != settingsRepository.reservationToday(clock)) return Result.failure(ReservationError.NotArrivalDay)
        val stayRequest = StayRequest(request.roomId, request.stay, request.adults, request.children, request.nightlyRate)
        val planned = stayPlanner.plan(stayRequest, byAdministrator).getOrElse { return Result.failure(it) }
        val prepared = checkInPreparer.prepare(guest, details, request.adults, request.children, planned.room, byAdministrator)
            .getOrElse { return Result.failure(it) }
        val reservation = newReservation(request, prepared.guest, planned, user.id)
            .copy(state = ReservationState.CHECKED_IN, companions = prepared.companions, checkedInBy = user.id)
        val event = ReservationEvent(id = newId(), type = ReservationEventType.CHECKED_IN, by = user.id, reason = prepared.handoverReason)
        return checkInRepository.walkIn(reservation, prepared.guest, planned.room, event).fold(
            onSuccess = { Result.success(reservation) },
            onFailure = { error -> Result.failure(stayPlanner.nightsTaken(planned.room.id, request.stay).getOrNull() ?: error) },
        )
    }
}
