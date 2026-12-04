package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_MINUTES
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_TEXT_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_WORK_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskBoard
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEvent
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEventType
import com.peakdevcol.project.hotelmanagement.domain.model.TaskHistory
import com.peakdevcol.project.hotelmanagement.domain.model.TaskHistoryEntry
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskResolution
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskStep
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.actionsFor
import com.peakdevcol.project.hotelmanagement.domain.model.newId
import com.peakdevcol.project.hotelmanagement.domain.model.sees
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.HousekeepingRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomBlockRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTaskRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TaskProgressRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

/** RF-TAR-01: the open tasks the employee sees, with the number of their room and who has each one. */
class ObserveTaskBoardUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val roomRepository: RoomRepository,
    private val roomTaskRepository: RoomTaskRepository,
    private val settingsRepository: SettingsRepository,
    private val roomBlockRepository: RoomBlockRepository,
) {
    operator fun invoke(): Flow<TaskBoard> = flow {
        val userId = authRepository.currentUserId()
        emitAll(
            combine(
                roomTaskRepository.observeOpenTasks(),
                roomRepository.observeRooms(),
                userRepository.observeEmployees(),
                settingsRepository.observeSettings(),
                roomBlockRepository.observeActiveBlocks(),
            ) { tasks, rooms, employees, settings, blocks ->
                val user = employees.firstOrNull { it.id == userId && it.active }
                val roomsById = rooms.associateBy { it.id }
                val blocksById = blocks.associateBy { it.id }
                val names = employees.associate { it.id to it.fullName }
                val visible = if (user == null) emptyList() else tasks.filter { it.isOpen && user.sees(it) }
                val listings = visible.map { task ->
                    val room = roomsById[task.roomId]
                    TaskListing(task, room?.number, task.assignedTo?.let(names::get), names[task.createdBy], room, task.blockId?.let(blocksById::get))
                }
                TaskBoard(user = user, tasks = listings, settings = settings)
            },
        )
    }
}

/** The history of a task, with the name of who made each change (RNF-11). */
class ObserveTaskHistoryUseCase(
    private val roomTaskRepository: RoomTaskRepository,
    private val userRepository: UserRepository,
) {
    operator fun invoke(taskId: String): Flow<TaskHistory> =
        combine(roomTaskRepository.observeEvents(taskId), userRepository.observeEmployees()) { events, employees ->
            val names = employees.associate { it.id to it.fullName }
            TaskHistory(entries = events.map { TaskHistoryEntry(it, names[it.by], it.assignedTo?.let(names::get)) })
        }
}

/** What an employee reports (RF-MAN-01). The room goes by its number, the one everybody knows. */
data class DamageReport(
    val roomNumber: Int?,
    val category: DamageCategory?,
    val priority: TaskPriority,
    val description: String,
    /** RF-TAR-07: the photo, already compressed to the size of the parameter. */
    val photo: ByteArray? = null,
)

/**
 * RF-MAN-01 with decision 3A of M14: any employee reports a damage of an active room. The task
 * starts pending and free for maintenance to take. It works without connection (RF-TAR-05).
 */
class ReportDamageUseCase(
    private val stepRunner: TaskStepRunner,
    private val roomRepository: RoomRepository,
    private val roomTaskRepository: RoomTaskRepository,
) {
    suspend operator fun invoke(report: DamageReport): Result<RoomTask> {
        val user = stepRunner.currentEmployee().getOrElse { return Result.failure(it) }
        val room = report.roomNumber?.let { number -> roomRepository.observeRooms().first().firstOrNull { it.number == number && it.active } }
            ?: return Result.failure(TaskError.MissingRoom)
        val category = report.category ?: return Result.failure(TaskError.MissingCategory)
        val description = report.description.trim().take(MAX_TASK_TEXT_LENGTH)
        if (description.isEmpty()) return Result.failure(TaskError.BlankDescription)
        val taskId = newId()
        val photo = report.photo?.takeIf { it.isNotEmpty() }?.let { Photo(id = newId(), ownerId = taskId, jpeg = it, createdBy = user.id) }
        val task = RoomTask(
            id = taskId,
            roomId = room.id,
            type = TaskType.CORRECTIVE,
            priority = report.priority,
            category = category,
            description = description,
            state = TaskState.PENDING,
            createdBy = user.id,
            photoId = photo?.id,
        )
        return roomTaskRepository.report(task, photo).map { task }
    }
}

/**
 * Runs a change of section 6.11 as the employee with the session, only if the task still allows it
 * for them, and signs its event (RNF-11).
 */
class TaskStepRunner(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val taskProgressRepository: TaskProgressRepository,
) {
    suspend fun currentEmployee(): Result<User> {
        val user = authRepository.currentUserId()?.let { userRepository.observeUser(it).first() } ?: return Result.failure(TaskError.NoSession)
        return if (user.active) Result.success(user) else Result.failure(TaskError.NotAllowed)
    }

    suspend fun run(
        task: RoomTask,
        action: TaskAction,
        note: String? = null,
        eventType: TaskEventType = action.eventType(),
        step: (TaskEvent) -> TaskStep,
    ): Result<Unit> {
        val user = currentEmployee().getOrElse { return Result.failure(it) }
        if (action !in task.actionsFor(user)) return Result.failure(TaskError.Changed)
        val event = TaskEvent(id = newId(), type = eventType, by = user.id, note = note)
        return taskProgressRepository.apply(task.id, step(event))
    }

    private fun TaskAction.eventType(): TaskEventType = when (this) {
        TaskAction.TAKE -> TaskEventType.TAKEN
        TaskAction.START -> TaskEventType.STARTED
        TaskAction.FINISH -> TaskEventType.FINISHED
        TaskAction.RETURN -> TaskEventType.RETURNED
        TaskAction.CANCEL -> TaskEventType.CANCELLED
        TaskAction.ASSIGN -> TaskEventType.ASSIGNED
        TaskAction.BLOCK -> TaskEventType.BLOCKED
        TaskAction.EXTEND_BLOCK -> TaskEventType.BLOCK_EXTENDED
        TaskAction.UNBLOCK -> TaskEventType.UNBLOCKED
        TaskAction.ATTACH_PHOTO -> TaskEventType.PHOTO_ADDED
    }
}

/** RF-TAR-03: an employee of the area takes a free task. It needs connection, so two people never take the same one. */
class TakeTaskUseCase(private val stepRunner: TaskStepRunner) {
    suspend operator fun invoke(task: RoomTask): Result<Unit> =
        stepRunner.run(task, TaskAction.TAKE) { event -> TaskStep.Take(event) }
}

/** Section 6.11: who has the task starts it, also without connection (RF-TAR-05). */
class StartTaskUseCase(private val stepRunner: TaskStepRunner) {
    suspend operator fun invoke(task: RoomTask): Result<Unit> =
        stepRunner.run(task, TaskAction.START) { event -> TaskStep.Start(event, firstStart = task.startedAt == null) }
}

/** Decision 5A of M14: a task in progress goes back to pending with a note, still in the hands of who had it. */
class ReturnTaskUseCase(private val stepRunner: TaskStepRunner) {
    suspend operator fun invoke(task: RoomTask, note: String): Result<Unit> {
        val trimmed = note.trim().take(MAX_TASK_TEXT_LENGTH)
        if (trimmed.isEmpty()) return Result.failure(TaskError.BlankNote)
        return stepRunner.run(task, TaskAction.RETURN, note = trimmed) { event -> TaskStep.Return(event) }
    }
}

/**
 * What the employee writes when finishing a maintenance task (RF-MAN-05). With decision 5B of the
 * third PR of M14, [roomNeedsCleaning] comes checked and can be unchecked.
 */
data class FinishDetails(
    val work: String,
    val materials: String,
    val cost: Long?,
    val minutes: Int?,
    val roomNeedsCleaning: Boolean = false,
)

/**
 * RF-MAN-05: who has the task records what was done, the materials, the optional cost and the
 * time. Its [block] is lifted in the same change, which then needs connection (decision 6A of the
 * third PR of M14). A free [room] that was clean is left to be cleaned when asked (5B); an
 * occupied one is cleaned with its guest.
 */
class FinishTaskUseCase(
    private val stepRunner: TaskStepRunner,
    private val hotelToday: HotelToday,
    private val housekeepingRepository: HousekeepingRepository,
) {
    suspend operator fun invoke(task: RoomTask, details: FinishDetails, block: RoomBlock? = null, room: Room? = null): Result<Unit> {
        val work = details.work.trim().take(MAX_TASK_WORK_LENGTH)
        if (work.isEmpty()) return Result.failure(TaskError.BlankWork)
        val minutes = details.minutes?.takeIf { it in 1..MAX_TASK_MINUTES } ?: return Result.failure(TaskError.InvalidMinutes)
        val resolution = TaskResolution(
            work = work,
            materials = details.materials.trim().take(MAX_TASK_TEXT_LENGTH),
            cost = details.cost?.takeIf { it > 0 },
            minutes = minutes,
        )
        val lift = block?.takeIf { it.id == task.blockId }?.liftedOn(hotelToday.date())
        stepRunner.run(task, TaskAction.FINISH) { event -> TaskStep.Finish(event, resolution, lift, photoId = task.photoId) }.onFailure { return Result.failure(it) }
        val toClean = room?.takeIf { details.roomNeedsCleaning && it.canBeLeftToClean }
        // Apart from the task, so a room that changed meanwhile never undoes the finished work.
        if (toClean != null) stepRunner.currentEmployee().onSuccess { housekeepingRepository.mark(toClean.id, Housekeeping.DIRTY, markedBy = it.id) }
        return Result.success(Unit)
    }
}

/** Decision 5B of the third PR of M14: a free, active and clean room; an occupied one is cleaned with its guest. */
val Room.canBeLeftToClean: Boolean
    get() = active && occupancy == Occupancy.VACANT && housekeeping == Housekeeping.CLEAN

/** RF-TAR-06: only an administrator cancels a task, always with a reason. Its [block] is lifted in the same change. */
class CancelTaskUseCase(
    private val stepRunner: TaskStepRunner,
    private val hotelToday: HotelToday,
) {
    suspend operator fun invoke(task: RoomTask, reason: String, block: RoomBlock? = null): Result<Unit> {
        val trimmed = reason.trim().take(MAX_TASK_TEXT_LENGTH)
        if (trimmed.isEmpty()) return Result.failure(TaskError.BlankReason)
        val lift = block?.takeIf { it.id == task.blockId }?.liftedOn(hotelToday.date())
        return stepRunner.run(task, TaskAction.CANCEL, note = trimmed) { event -> TaskStep.Cancel(event, lift, photoId = task.photoId) }
    }
}
