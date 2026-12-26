package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_RESERVATION_NIGHTS
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_RESERVATION_NOTES_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.checkInBlocker
import com.peakdevcol.project.hotelmanagement.domain.model.checkPeople
import com.peakdevcol.project.hotelmanagement.domain.model.newId
import com.peakdevcol.project.hotelmanagement.domain.model.nightsLeftOn
import com.peakdevcol.project.hotelmanagement.domain.model.snapshot
import com.peakdevcol.project.hotelmanagement.domain.model.withCheckOut
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTypeRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.StayChangeRepository
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

/**
 * RF-EST-05 with decision 3A of M11 and 2A of the fourth PR of M12: the guest stays more or fewer
 * nights. The new nights take the rate of the reservation and must be free in its room (RF-RES-03);
 * the new check-out is tomorrow at least, since leaving today is the check-out, and a stay is
 * never shortened below what was paid: an administrator refunds first (decision 10A). A stay whose
 * expected day has passed is extended up to a day already gone, the one the guest left on
 * (decision of 2026-12-26).
 */
class ChangeCheckOutUseCase(
    private val checkInPreparer: CheckInPreparer,
    private val stayPlanner: StayPlanner,
    private val settingsRepository: SettingsRepository,
    private val stayChangeRepository: StayChangeRepository,
    private val clock: Clock = Clock.System,
) {
    /** [original] is the reservation as the employee saw it. Returns it with the new check-out. */
    suspend operator fun invoke(original: Reservation, checkOut: CalendarDate): Result<Reservation> {
        val user = checkInPreparer.receiver().getOrElse { return Result.failure(it) }
        if (original.state != ReservationState.CHECKED_IN) return Result.failure(ReservationError.Changed)
        val today = settingsRepository.reservationToday(clock)
        val extendsAPassedStay = original.stay.checkOut < today && checkOut > original.stay.checkOut
        if (checkOut <= today && !extendsAPassedStay) return Result.failure(ReservationError.CheckOutNotAfterToday)
        if (checkOut.epochDay - original.stay.checkIn.epochDay > MAX_RESERVATION_NIGHTS) return Result.failure(ReservationError.TooManyNights)
        val updated = original.withCheckOut(checkOut)
        if (updated == original) return Result.success(original)
        if (updated.paidAmount > updated.total) return Result.failure(ReservationError.CreditToRefund(updated.paidAmount - updated.total))
        val added = Stay(original.stay.checkOut, checkOut).takeIf { it.nightCount > 0 }
        added?.let { nightsTaken(original, it)?.let { taken -> return Result.failure(taken) } }
        val event = ReservationEvent(id = newId(), type = ReservationEventType.MODIFIED, by = user.id, before = original.snapshot(), after = updated.snapshot())
        return stayChangeRepository.changeCheckOut(original, updated, event).fold(
            onSuccess = { Result.success(updated) },
            onFailure = { error -> Result.failure(added?.let { nightsTaken(original, it) } ?: error) },
        )
    }

    private suspend fun nightsTaken(original: Reservation, added: Stay): ReservationError? =
        stayPlanner.nightsTaken(original.roomId, added, changing = original).getOrElse { return it as? ReservationError ?: ReservationError.Unknown }
}

/**
 * RF-EST-06 with decision 11A of M12 and 2A and 3A of its third and fourth PR: the guest moves to
 * another room for the nights left, at the same rate. The room must be Disponible and free for
 * those nights; an administrator hands over one that is being cleaned, with a reason. The room
 * it leaves becomes free and to be cleaned, and the nights before stay in it.
 */
class ChangeRoomUseCase(
    private val checkInPreparer: CheckInPreparer,
    private val roomRepository: RoomRepository,
    private val roomTypeRepository: RoomTypeRepository,
    private val stayPlanner: StayPlanner,
    private val settingsRepository: SettingsRepository,
    private val stayChangeRepository: StayChangeRepository,
    private val departureCleaningPlanner: DepartureCleaningPlanner,
    private val clock: Clock = Clock.System,
) {
    /** [original] is the reservation as the employee saw it; [reason] only counts for a room that is not ready. */
    suspend operator fun invoke(original: Reservation, roomId: String, reason: String = ""): Result<Reservation> {
        val user = checkInPreparer.receiver().getOrElse { return Result.failure(it) }
        if (original.state != ReservationState.CHECKED_IN) return Result.failure(ReservationError.Changed)
        if (roomId == original.roomId) return Result.success(original)
        val nightsLeft = original.nightsLeftOn(settingsRepository.reservationToday(clock)) ?: return Result.failure(ReservationError.NoNightsLeft)
        val room = roomRepository.observeRooms().first().firstOrNull { it.id == roomId && it.active } ?: return Result.failure(ReservationError.MissingRoom)
        val type = roomTypeRepository.observeRoomTypes().first().firstOrNull { it.id == room.roomTypeId } ?: return Result.failure(ReservationError.MissingRoom)
        checkPeople(original.adults, original.children, type.capacity)?.let { return Result.failure(it) }
        room.checkInBlocker(byAdministrator = user.type == UserType.ADMIN, handoverReason = reason)?.let { return Result.failure(it) }
        stayPlanner.nightsTaken(room.id, nightsLeft, changing = original).getOrElse { return Result.failure(it) }?.let { return Result.failure(it) }
        val moved = original.copy(roomId = room.id, roomNumber = room.number)
        val event = ReservationEvent(
            id = newId(),
            type = ReservationEventType.MODIFIED,
            by = user.id,
            reason = reason.trim().take(MAX_RESERVATION_NOTES_LENGTH).takeIf { room.housekeeping != Housekeeping.CLEAN },
            before = original.snapshot(),
            after = moved.snapshot(),
        )
        // RF-LIM-01 with decision 6A of M15: the room it leaves gets its departure in the same transaction.
        val cleaning = departureCleaningPlanner.forRoomLeft(original.roomId, original.id, by = user.id)
        return stayChangeRepository.changeRoom(original, moved, room, nightsLeft.checkIn, event, cleaning).fold(
            onSuccess = { Result.success(moved) },
            onFailure = { error -> Result.failure(stayPlanner.nightsTaken(room.id, nightsLeft, changing = original).getOrNull() ?: error) },
        )
    }
}
