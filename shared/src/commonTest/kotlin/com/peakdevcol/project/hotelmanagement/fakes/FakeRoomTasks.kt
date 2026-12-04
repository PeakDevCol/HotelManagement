package com.peakdevcol.project.hotelmanagement.fakes

import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAssignee
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEvent
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskStep
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTaskRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TaskProgressRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

/** A basic employee of maintenance, the area that does the damages (section 3). */
fun technician(id: String, fullName: String) =
    User(id = id, fullName = fullName, email = "$id@hotel.co", type = UserType.BASIC, area = UserArea.MAINTENANCE, active = true)

fun damageTask(
    id: String,
    roomId: String = "r-305",
    priority: TaskPriority = TaskPriority.NORMAL,
    category: DamageCategory = DamageCategory.AIR_CONDITIONING,
    state: TaskState = TaskState.PENDING,
    assignedTo: String? = null,
    createdBy: String = "ana",
    createdAt: Instant = Instant.parse("2026-12-02T13:00:00Z"),
    startedAt: Instant? = null,
) = RoomTask(
    id = id,
    roomId = roomId,
    type = TaskType.CORRECTIVE,
    priority = priority,
    category = category,
    description = "El aire gotea sobre la cama",
    state = state,
    createdBy = createdBy,
    createdAt = createdAt,
    assignedTo = assignedTo,
    startedAt = startedAt,
)

/**
 * The tasks of the rooms and their history. Like Firestore, a step changes the same task the list
 * listens to and adds its event, signed with the time of [now]; finished and cancelled tasks leave
 * the open ones.
 */
class FakeRoomTaskRepository(vararg tasks: RoomTask, private val now: Instant = Instant.parse("2026-12-02T15:00:00Z")) :
    RoomTaskRepository, TaskProgressRepository {
    val tasks = MutableStateFlow(tasks.toList())
    val events = MutableStateFlow<Map<String, List<TaskEvent>>>(emptyMap())
    var readFailure: Throwable? = null
    var reportFailure: TaskError? = null
    var stepFailure: TaskError? = null
    val reported = mutableListOf<RoomTask>()
    val steps = mutableListOf<Pair<String, TaskStep>>()

    override fun observeOpenTasks(): Flow<List<RoomTask>> =
        readFailure?.let { error -> flow { throw error } } ?: this.tasks.map { all -> all.filter(RoomTask::isOpen) }

    override fun observeEvents(taskId: String): Flow<List<TaskEvent>> = events.map { it[taskId].orEmpty() }

    override suspend fun report(task: RoomTask): Result<Unit> {
        reportFailure?.let { return Result.failure(it) }
        reported += task
        tasks.value += task.copy(createdAt = now)
        return Result.success(Unit)
    }

    override suspend fun apply(taskId: String, step: TaskStep): Result<Unit> {
        stepFailure?.let { return Result.failure(it) }
        steps += taskId to step
        tasks.value = tasks.value.map { task -> if (task.id == taskId) task.after(step) else task }
        events.value += taskId to events.value[taskId].orEmpty() + step.event.copy(at = now)
        return Result.success(Unit)
    }

    private fun RoomTask.after(step: TaskStep): RoomTask = when (step) {
        is TaskStep.Take -> copy(assignedTo = step.event.by, takenAt = now)
        is TaskStep.Start -> copy(state = TaskState.IN_PROGRESS, startedAt = if (step.firstStart) now else startedAt)
        is TaskStep.Return -> copy(state = TaskState.PENDING, notes = step.event.note)
        is TaskStep.Finish -> copy(state = TaskState.DONE, finishedAt = now, resolution = step.resolution)
        is TaskStep.Cancel -> copy(state = TaskState.CANCELLED, cancelReason = step.event.note)
        is TaskStep.Assign -> when (val assignee = step.assignee) {
            is TaskAssignee.Employee -> copy(state = TaskState.PENDING, assignedTo = assignee.employeeId, provider = null, takenAt = now)
            is TaskAssignee.Provider -> copy(state = TaskState.PENDING, assignedTo = null, provider = assignee.provider, takenAt = now)
            TaskAssignee.Nobody -> copy(state = TaskState.PENDING, assignedTo = null, provider = null, takenAt = null)
        }
    }
}
