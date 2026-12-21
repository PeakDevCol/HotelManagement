package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_BLOCK_NIGHTS
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.RoomNight
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.TakenNight
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEventType
import com.peakdevcol.project.hotelmanagement.domain.model.TaskStep
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.isValidBlockDays
import com.peakdevcol.project.hotelmanagement.domain.model.newId
import com.peakdevcol.project.hotelmanagement.domain.model.operationalDateOf
import com.peakdevcol.project.hotelmanagement.domain.model.seesEveryTask
import com.peakdevcol.project.hotelmanagement.domain.model.BlockDays
import com.peakdevcol.project.hotelmanagement.domain.model.toBlockDays
import com.peakdevcol.project.hotelmanagement.domain.repository.ReservationRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomNightRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

/** The operational day of now (P17): a block starts on it at the earliest, and lifting frees from it. */
class HotelToday(
    private val settingsRepository: SettingsRepository,
    private val clock: Clock = Clock.System,
) {
    suspend fun date(): CalendarDate = operationalDateOf(clock.now(), settingsRepository.observeSettings().first().operationalDayStartMinutes)
}

/**
 * Decision 3A of the third PR of M14: the nights of [roomId] that other stays hold between the two
 * days, read from the server. Reception and the administrators see whose they are (RNF-14).
 */
class TakenNightsFinder(
    private val roomNightRepository: RoomNightRepository,
    private val reservationRepository: ReservationRepository,
) {
    suspend fun find(roomId: String, stay: Stay, viewer: User): Result<List<TakenNight>> = find(roomId, stay.toBlockDays(), viewer)

    /** Item 8 of the review of 2026-12-21: a block with no end date looks at every night from its first one. */
    suspend fun find(roomId: String, days: BlockDays, viewer: User): Result<List<TakenNight>> {
        val stay = days.stay
        val read = if (stay == null) {
            roomNightRepository.nightsOfRoomFrom(roomId, days.from)
        } else {
            roomNightRepository.nightsBetween(stay.checkIn, stay.checkOut)
        }
        val held = read.getOrElse { return Result.failure(TaskError.NoConnection) }
            .filter { it.roomId == roomId }
            .sortedBy { it.date }
        val guests = if (viewer.seesEveryTask) guestNames(held) else emptyMap()
        return Result.success(held.map { night -> TakenNight(night.date, byBlock = night.blockId != null, guestName = guests[night.reservationId]) })
    }

    private suspend fun guestNames(nights: List<RoomNight>): Map<String, String> =
        nights.map { it.reservationId }.filter { it.isNotBlank() }.distinct()
            .mapNotNull { id -> reservationRepository.reservation(id).getOrNull()?.let { id to it.guestName } }
            .toMap()
}

/**
 * RF-MAN-03 with decisions 1A to 3A of the third PR of M14: who has the task in maintenance,
 * reception or an administrator blocks its room from 1 to 30 nights, starting today or later, so
 * nobody reserves them. If other stays hold some of them, nothing is blocked: the days stay on the
 * task, for reception to move the guests and block. It needs connection.
 * Item 8 of the review of 2026-12-21: with no end date, every night from the first one; the stays
 * that hold some are shown, to move them first, and nothing is asked on the task.
 */
class BlockRoomUseCase(
    private val stepRunner: TaskStepRunner,
    private val takenNightsFinder: TakenNightsFinder,
    private val hotelToday: HotelToday,
) {
    suspend operator fun invoke(task: RoomTask, days: BlockDays): Result<Unit> {
        if (!isValidBlockDays(days, hotelToday.date())) return Result.failure(TaskError.InvalidBlockDates)
        val user = stepRunner.currentEmployee().getOrElse { return Result.failure(it) }
        val taken = takenNightsFinder.find(task.roomId, days, user).getOrElse { return Result.failure(it) }
        if (taken.isNotEmpty()) {
            val stay = days.stay ?: return Result.failure(TaskError.NightsTaken(taken, requested = false))
            val requested = stepRunner.run(task, TaskAction.BLOCK, eventType = TaskEventType.BLOCK_REQUESTED) { event ->
                TaskStep.RequestBlock(event.copy(block = days), stay)
            }
            return Result.failure(TaskError.NightsTaken(taken, requested = requested.isSuccess))
        }
        return stepRunner.run(task, TaskAction.BLOCK) { event ->
            val block = RoomBlock(id = newId(), roomId = task.roomId, days = days, reason = task.description, taskId = task.id, createdBy = event.by)
            TaskStep.Block(event.copy(block = days), block)
        }
    }
}

/** Decision 4A of the third PR of M14: the block holds [extraNights] more, up to 30 in all, if no other stay holds them. */
class ExtendBlockUseCase(
    private val stepRunner: TaskStepRunner,
    private val takenNightsFinder: TakenNightsFinder,
) {
    suspend operator fun invoke(task: RoomTask, block: RoomBlock, extraNights: Int): Result<Unit> {
        val current = block.days.stay ?: return Result.failure(TaskError.InvalidBlockDates)
        val until = current.checkOut.plusDays(extraNights.toLong())
        val extended = Stay(current.checkIn, until)
        if (extraNights < 1 || extended.nightCount > MAX_BLOCK_NIGHTS || block.id != task.blockId) return Result.failure(TaskError.InvalidBlockDates)
        val user = stepRunner.currentEmployee().getOrElse { return Result.failure(it) }
        val taken = takenNightsFinder.find(task.roomId, Stay(current.checkOut, until), user).getOrElse { return Result.failure(it) }
        if (taken.isNotEmpty()) return Result.failure(TaskError.NightsTaken(taken, requested = false))
        return stepRunner.run(task, TaskAction.EXTEND_BLOCK) { event -> TaskStep.ExtendBlock(event.copy(block = extended.toBlockDays()), block, until) }
    }
}

/** Decision 4A of the third PR of M14: the room is freed before the task ends, from today on. */
class UnblockRoomUseCase(
    private val stepRunner: TaskStepRunner,
    private val hotelToday: HotelToday,
) {
    suspend operator fun invoke(task: RoomTask, block: RoomBlock): Result<Unit> {
        if (block.id != task.blockId) return Result.failure(TaskError.Changed)
        val lift = block.liftedOn(hotelToday.date())
        return stepRunner.run(task, TaskAction.UNBLOCK) { event -> TaskStep.Unblock(event.copy(block = BlockDays(lift.from, block.days.until)), lift) }
    }
}
