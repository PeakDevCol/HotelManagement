package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.DepartureCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.HousekeepingChange
import com.peakdevcol.project.hotelmanagement.domain.model.NotDoneReason
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskStep
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.model.dailyCleaningOf
import com.peakdevcol.project.hotelmanagement.domain.model.departureCleaningOf
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.CleaningDayRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomNightRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTaskRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

/**
 * RF-LIM-03 with decision 3A of the first PR of M15: finishing a cleaning is one touch and leaves
 * its room clean; a deep one restarts its days (5A of M15). It works without connection (RNF-04).
 */
class FinishCleaningUseCase(
    private val stepRunner: TaskStepRunner,
    private val hotelToday: HotelToday,
) {
    suspend operator fun invoke(task: RoomTask): Result<Unit> {
        if (task.kind != TaskKind.CLEANING) return Result.failure(TaskError.Changed)
        val deepCleanedOn = if (task.type == TaskType.DEEP) hotelToday.date() else null
        val room = HousekeepingChange(task.roomId, Housekeeping.CLEAN, deepCleanedOn)
        return stepRunner.run(task, TaskAction.FINISH) { event -> TaskStep.Finish(event, resolution = null, photoId = task.photoId, room = room) }
    }
}

/**
 * RF-LIM-05: who has the cleaning says it was not done, for "no molestar" or because the guest
 * refused it. Decision 8A of M15: with "no molestar" it shows again after the hours of the parameter.
 */
class MarkNotDoneUseCase(private val stepRunner: TaskStepRunner) {
    suspend operator fun invoke(task: RoomTask, reason: NotDoneReason): Result<Unit> {
        if (reason == NotDoneReason.GUEST_LEFT) return Result.failure(TaskError.NotAllowed)
        val room = task.housekeepingChange(Housekeeping.DIRTY)?.takeIf { task.state == TaskState.IN_PROGRESS }
        return stepRunner.run(task, TaskAction.NOT_DONE) { event -> TaskStep.NotDone(event.copy(notDoneReason = reason), reason, room) }
    }
}

/** RF-LIM-02 with decision 7A of M15: reception puts a cleaning first. */
class PrioritizeTaskUseCase(private val stepRunner: TaskStepRunner) {
    suspend operator fun invoke(task: RoomTask): Result<Unit> = stepRunner.run(task, TaskAction.PRIORITIZE) { event -> TaskStep.Prioritize(event) }
}

/**
 * RF-LIM-01 with decision 3A of M15: the first device that opens "Tareas" in the operational day
 * creates its stayovers and deep cleanings. Once created, the rest of the day reads only one
 * document; without connection it waits for the next time. Returns how many it created.
 */
class CreateDailyCleaningTasksUseCase(
    private val authRepository: AuthRepository,
    private val cleaningDayRepository: CleaningDayRepository,
    private val roomRepository: RoomRepository,
    private val roomTaskRepository: RoomTaskRepository,
    private val roomNightRepository: RoomNightRepository,
    private val settingsRepository: SettingsRepository,
    private val hotelToday: HotelToday,
) {
    suspend operator fun invoke(): Result<Int> {
        val userId = authRepository.currentUserId() ?: return Result.failure(TaskError.NoSession)
        val today = runCatching { hotelToday.date() }.getOrElse { return Result.failure(TaskError.NoConnection) }
        if (cleaningDayRepository.isCreated(today).getOrElse { return Result.failure(it) }) return Result.success(0)
        val heldTonight = roomNightRepository.nightsBetween(today, today.plusDays(1)).getOrElse { return Result.failure(it) }.map { it.roomId }.toSet()
        val day = runCatching {
            dailyCleaningOf(
                today = today,
                rooms = roomRepository.observeRooms().first(),
                openTasks = roomTaskRepository.observeOpenTasks().first(),
                heldTonight = heldTonight,
                settings = settingsRepository.observeSettings().first(),
                createdBy = userId,
            )
        }.getOrElse { return Result.failure(TaskError.NoConnection) }
        return cleaningDayRepository.create(day)
    }
}

/** RF-LIM-01 with decision 6A of M15: the cleaning of a room that a stay leaves, from the open tasks of the device. */
class DepartureCleaningPlanner(private val roomTaskRepository: RoomTaskRepository) {
    // Without the open tasks the departure is still created; only its stayover stays open.
    suspend fun forRoomLeft(roomId: String, reservationId: String, by: String): DepartureCleaning =
        departureCleaningOf(roomId, reservationId, runCatching { roomTaskRepository.observeOpenTasks().first() }.getOrDefault(emptyList()), by)
}
