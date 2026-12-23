package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistTemplates
import com.peakdevcol.project.hotelmanagement.domain.model.DepartureCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.changesSheets
import com.peakdevcol.project.hotelmanagement.domain.model.hasRequiredPending
import com.peakdevcol.project.hotelmanagement.domain.repository.ChecklistProgressRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ChecklistTemplateRepository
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
import com.peakdevcol.project.hotelmanagement.domain.model.User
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
 * RF-LIM-03 and RF-TAR-03 with the decision of 2026-12-23: housekeeping takes a free cleaning and
 * starts it in one step. Two changes, one after the other, so the rules and the history stay as
 * they are: taking still needs connection, and if starting fails once it is taken, the cleaning is
 * theirs and only its start is missing.
 */
class BeginCleaningUseCase(
    private val stepRunner: TaskStepRunner,
    private val takeTask: TakeTaskUseCase,
    private val startTask: StartTaskUseCase,
) {
    suspend operator fun invoke(task: RoomTask): Result<Unit> {
        if (task.kind != TaskKind.CLEANING) return Result.failure(TaskError.Changed)
        val user = stepRunner.currentEmployee().getOrElse { return Result.failure(it) }
        takeTask(task).onFailure { return Result.failure(it) }
        return startTask(task.copy(assignedTo = user.id))
    }
}

/**
 * RF-LIM-03 with decision 3A of the first PR of M15: finishing a cleaning is one touch, once the
 * required points of its list are checked (RF-LIM-04), and leaves its room clean. A deep one
 * restarts its days (5A of M15), and the ones that change the sheets restart their nights (3A of
 * the second PR). It works without connection (RNF-04).
 */
class FinishCleaningUseCase(
    private val stepRunner: TaskStepRunner,
    private val hotelToday: HotelToday,
) {
    suspend operator fun invoke(task: RoomTask): Result<Unit> {
        if (task.kind != TaskKind.CLEANING) return Result.failure(TaskError.Changed)
        if (task.hasRequiredPending) return Result.failure(TaskError.ChecklistIncomplete)
        val today = hotelToday.date()
        val room = HousekeepingChange(
            roomId = task.roomId,
            housekeeping = Housekeeping.CLEAN,
            deepCleanedOn = today.takeIf { task.type == TaskType.DEEP },
            sheetsChangedOn = today.takeIf { task.changesSheets },
        )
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

/**
 * RF-LIM-04 with decision 4A of the second PR of M15: who has the cleaning in progress checks or
 * unchecks a point of its list, saved at once and also without connection. It is not a change of
 * the cleaning, so it leaves no event in its history.
 */
class CheckItemUseCase(
    private val stepRunner: TaskStepRunner,
    private val checklistProgressRepository: ChecklistProgressRepository,
) {
    suspend operator fun invoke(task: RoomTask, index: Int): Result<Unit> {
        val user = stepRunner.currentEmployee().getOrElse { return Result.failure(it) }
        val item = task.checklist.getOrNull(index) ?: return Result.failure(TaskError.Changed)
        if (!task.hasItsListCheckedBy(user)) return Result.failure(TaskError.Changed)
        val checklist = task.checklist.toMutableList().apply { set(index, item.copy(done = !item.done)) }
        return checklistProgressRepository.saveChecklist(task.id, checklist)
    }
}

/**
 * RF-LIM-04 with the decision of 2026-12-23: who has the cleaning in progress checks its whole
 * list at once, the optional points too. Each one can still be unchecked. Like a single point, it
 * is saved also without connection and leaves no event in the history.
 */
class CheckAllItemsUseCase(
    private val stepRunner: TaskStepRunner,
    private val checklistProgressRepository: ChecklistProgressRepository,
) {
    suspend operator fun invoke(task: RoomTask): Result<Unit> {
        val user = stepRunner.currentEmployee().getOrElse { return Result.failure(it) }
        if (!task.hasItsListCheckedBy(user)) return Result.failure(TaskError.Changed)
        if (task.checklist.all { it.done }) return Result.success(Unit)
        return checklistProgressRepository.saveChecklist(task.id, task.checklist.map { it.copy(done = true) })
    }
}

private fun RoomTask.hasItsListCheckedBy(user: User): Boolean =
    kind == TaskKind.CLEANING && state == TaskState.IN_PROGRESS && assignedTo == user.id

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
    private val checklistTemplateRepository: ChecklistTemplateRepository,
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
                templates = ChecklistTemplates(checklistTemplateRepository.observeTemplates().first()),
                createdBy = userId,
            )
        }.getOrElse { return Result.failure(TaskError.NoConnection) }
        return cleaningDayRepository.create(day)
    }
}

/** RF-LIM-01 with decision 6A of M15: the cleaning of a room that a stay leaves, from the open tasks of the device. */
class DepartureCleaningPlanner(
    private val roomTaskRepository: RoomTaskRepository,
    private val checklistTemplateRepository: ChecklistTemplateRepository,
) {
    // Without the open tasks the departure is still created and only its stayover stays open;
    // without the saved lists it takes the basic one.
    suspend fun forRoomLeft(roomId: String, reservationId: String, by: String): DepartureCleaning {
        val openTasks = runCatching { roomTaskRepository.observeOpenTasks().first() }.getOrDefault(emptyList())
        val templates = ChecklistTemplates(runCatching { checklistTemplateRepository.observeTemplates().first() }.getOrDefault(emptyMap()))
        return departureCleaningOf(roomId, reservationId, openTasks, by, templates)
    }
}
