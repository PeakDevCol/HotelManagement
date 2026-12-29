package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.repository.EmployeeDirectoryRepository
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
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomBlockRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTaskRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TaskProgressRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.UserRepository
import com.peakdevcol.project.hotelmanagement.domain.model.HousekeepingChange
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.cleaningTask
import com.peakdevcol.project.hotelmanagement.domain.model.touchUpTaskId
import com.peakdevcol.project.hotelmanagement.domain.model.operationalDateOf
import com.peakdevcol.project.hotelmanagement.domain.model.startOfOperationalDay
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomNightRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TouchUpRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistTemplates
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn

/**
 * RF-TAR-01: the open tasks the employee sees, with the number of their room and who has each one,
 * the cleanings left today for "no molestar" (decision 8A of M15) and the rooms with an arrival
 * today (RF-LIM-02).
 */
class ObserveTaskBoardUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val employeeDirectoryRepository: EmployeeDirectoryRepository,
    private val roomRepository: RoomRepository,
    private val roomTaskRepository: RoomTaskRepository,
    private val settingsRepository: SettingsRepository,
    private val roomBlockRepository: RoomBlockRepository,
    private val roomNightRepository: RoomNightRepository,
    private val clock: Clock = Clock.System,
    private val background: CoroutineContext = EmptyCoroutineContext,
) {
    operator fun invoke(): Flow<TaskBoard> = flow {
        val userId = authRepository.currentUserId()
        val dayStart = settingsRepository.observeSettings().first().operationalDayStartMinutes
        val today = operationalDateOf(clock.now(), dayStart)
        val viewer = userId?.let(userRepository::observeUser) ?: flowOf(null)
        val tasks = combine(
            roomTaskRepository.observeOpenTasks(),
            roomTaskRepository.observeWaitingTasks(startOfOperationalDay(today, dayStart)),
            viewer,
        ) { open, waiting, user -> Triple(open, waiting, user?.takeIf { it.active }) }
        val board = combine(
            tasks,
            roomRepository.observeRooms(),
            employeeDirectoryRepository.observeDirectory(),
            settingsRepository.observeSettings(),
            roomBlockRepository.observeActiveBlocks(),
        ) { (open, waiting, user), rooms, employees, settings, blocks ->
            val roomsById = rooms.associateBy { it.id }
            val blocksById = blocks.associateBy { it.id }
            val names = employees.associate { it.id to it.fullName }
            fun listingOf(task: RoomTask): TaskListing {
                val room = roomsById[task.roomId]
                return TaskListing(task, room?.number, task.assignedTo?.let(names::get), names[task.createdBy], room, task.blockId?.let(blocksById::get))
            }
            fun visible(all: List<RoomTask>, keep: (RoomTask) -> Boolean) = if (user == null) emptyList() else all.filter { keep(it) && user.sees(it) }.map(::listingOf)
            TaskBoard(user = user, tasks = visible(open) { it.isOpen }, settings = settings, waiting = visible(waiting) { it.isWaitingToRetry })
        }
        emitAll(combine(board, roomNightRepository.observeArrivals(today)) { current, arrivals -> current.copy(arrivalsToday = arrivals.map { it.roomId }.toSet()) })
    }.flowOn(background)
}

/** The history of a task, with the name of who made each change (RNF-11). */
class ObserveTaskHistoryUseCase(
    private val roomTaskRepository: RoomTaskRepository,
    private val employeeDirectoryRepository: EmployeeDirectoryRepository,
) {
    operator fun invoke(taskId: String): Flow<TaskHistory> =
        combine(roomTaskRepository.observeEvents(taskId), employeeDirectoryRepository.observeDirectory()) { events, employees ->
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
        TaskAction.NOT_DONE -> TaskEventType.NOT_DONE
        TaskAction.PRIORITIZE -> TaskEventType.PRIORITIZED
    }
}

/** RF-TAR-03: an employee of the area takes a free task. It needs connection, so two people never take the same one. */
class TakeTaskUseCase(private val stepRunner: TaskStepRunner) {
    suspend operator fun invoke(task: RoomTask): Result<Unit> =
        stepRunner.run(task, TaskAction.TAKE) { event -> TaskStep.Take(event) }
}

/**
 * Section 6.11: who has the task starts it, also without connection (RF-TAR-05). A cleaning puts
 * its room in cleaning (RF-LIM-03), also when it starts again after "no molestar" (decision 8A of M15).
 */
class StartTaskUseCase(private val stepRunner: TaskStepRunner) {
    suspend operator fun invoke(task: RoomTask): Result<Unit> =
        stepRunner.run(task, TaskAction.START) { event ->
            TaskStep.Start(event, firstStart = task.startedAt == null, room = task.housekeepingChange(Housekeeping.CLEANING), retry = task.isWaitingToRetry)
        }
}

/**
 * Decision 5A of M14: a task in progress goes back to pending with a note, still in the hands of
 * who had it. A cleaning leaves its room to be cleaned.
 */
class ReturnTaskUseCase(private val stepRunner: TaskStepRunner) {
    suspend operator fun invoke(task: RoomTask, note: String): Result<Unit> {
        val trimmed = note.trim().take(MAX_TASK_TEXT_LENGTH)
        if (trimmed.isEmpty()) return Result.failure(TaskError.BlankNote)
        return stepRunner.run(task, TaskAction.RETURN, note = trimmed) { event -> TaskStep.Return(event, room = task.housekeepingChange(Housekeeping.DIRTY)) }
    }
}

/** RF-LIM-03: the housekeeping a step of a cleaning leaves its room in; nothing for a maintenance. */
internal fun RoomTask.housekeepingChange(housekeeping: Housekeeping): HousekeepingChange? =
    HousekeepingChange(roomId, housekeeping).takeIf { kind == TaskKind.CLEANING }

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
 * third PR of M14). A free [room] that was clean gets a touch-up when asked (5B, and 7A of M14); an
 * occupied one is cleaned with its guest.
 */
class FinishTaskUseCase(
    private val stepRunner: TaskStepRunner,
    private val hotelToday: HotelToday,
    private val touchUpRepository: TouchUpRepository,
    private val checklistTemplateRepository: ChecklistTemplateRepository,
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
        if (toClean != null) {
            stepRunner.currentEmployee().onSuccess { employee ->
                val templates = ChecklistTemplates(runCatching { checklistTemplateRepository.observeTemplates().first() }.getOrDefault(emptyMap()))
                val touchUp = cleaningTask(
                    touchUpTaskId(task.id),
                    toClean.id,
                    TaskType.TOUCH_UP,
                    employee.id,
                    sourceTaskId = task.id,
                    checklist = templates.forNewTask(TaskType.TOUCH_UP),
                )
                touchUpRepository.createTouchUp(touchUp)
            }
        }
        return Result.success(Unit)
    }
}

/** Decision 5B of the third PR of M14: a free, active and clean room; an occupied one is cleaned with its guest. */
val Room.canBeLeftToClean: Boolean
    get() = active && occupancy == Occupancy.VACANT && housekeeping == Housekeeping.CLEAN

/**
 * RF-TAR-06: only an administrator cancels a task, always with a reason. Its [block] is lifted in
 * the same change, and a cleaning already started leaves its room to be cleaned.
 */
class CancelTaskUseCase(
    private val stepRunner: TaskStepRunner,
    private val hotelToday: HotelToday,
) {
    suspend operator fun invoke(task: RoomTask, reason: String, block: RoomBlock? = null): Result<Unit> {
        val trimmed = reason.trim().take(MAX_TASK_TEXT_LENGTH)
        if (trimmed.isEmpty()) return Result.failure(TaskError.BlankReason)
        val lift = block?.takeIf { it.id == task.blockId }?.liftedOn(hotelToday.date())
        val room = task.housekeepingChange(Housekeeping.DIRTY)?.takeIf { task.state == TaskState.IN_PROGRESS }
        return stepRunner.run(task, TaskAction.CANCEL, note = trimmed) { event -> TaskStep.Cancel(event, lift, photoId = task.photoId, room = room) }
    }
}
