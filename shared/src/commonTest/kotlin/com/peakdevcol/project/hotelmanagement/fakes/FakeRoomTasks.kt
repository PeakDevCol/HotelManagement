package com.peakdevcol.project.hotelmanagement.fakes

import com.peakdevcol.project.hotelmanagement.domain.repository.ChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ChecklistProgressRepository
import com.peakdevcol.project.hotelmanagement.domain.model.TaskChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.repository.TouchUpRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.CleaningDayRepository
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.DailyCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.BlockDays
import com.peakdevcol.project.hotelmanagement.domain.model.BlockLift
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoError
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.RoomNight
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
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
import com.peakdevcol.project.hotelmanagement.domain.repository.PhotoCompressor
import com.peakdevcol.project.hotelmanagement.domain.repository.PhotoRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomBlockRepository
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

/** A basic employee of housekeeping, the area that does the cleanings (section 3). */
fun housekeeper(id: String, fullName: String) =
    User(id = id, fullName = fullName, email = "$id@hotel.co", type = UserType.BASIC, area = UserArea.HOUSEKEEPING, active = true)

/** A cleaning of [type], pending and free unless said otherwise (RF-LIM-01). */
fun cleaning(
    id: String,
    type: TaskType = TaskType.DEPARTURE,
    roomId: String = "r-305",
    state: TaskState = TaskState.PENDING,
    assignedTo: String? = null,
    createdAt: Instant = Instant.parse("2026-12-02T11:00:00Z"),
    dueDate: CalendarDate? = null,
) = RoomTask(
    id = id,
    roomId = roomId,
    type = type,
    priority = TaskPriority.NORMAL,
    category = null,
    description = "",
    state = state,
    createdBy = "app",
    createdAt = createdAt,
    assignedTo = assignedTo,
    dueDate = dueDate,
)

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
class FakeRoomTaskRepository(
    vararg tasks: RoomTask,
    private val now: Instant = Instant.parse("2026-12-02T15:00:00Z"),
    /** The nights of the hotel, shared with the reservations, so a block holds them like Firestore does. */
    val nights: MutableStateFlow<List<RoomNight>> = MutableStateFlow(emptyList()),
) : RoomTaskRepository, TaskProgressRepository, RoomBlockRepository, PhotoRepository, ChecklistProgressRepository {
    val tasks = MutableStateFlow(tasks.toList())
    val photos = MutableStateFlow<Map<String, Photo>>(emptyMap())
    var photoFailure: Throwable? = null
    val blocks = MutableStateFlow<List<RoomBlock>>(emptyList())
    val events = MutableStateFlow<Map<String, List<TaskEvent>>>(emptyMap())
    var readFailure: Throwable? = null
    var reportFailure: TaskError? = null
    var stepFailure: TaskError? = null
    val reported = mutableListOf<RoomTask>()
    val steps = mutableListOf<Pair<String, TaskStep>>()

    override fun observeOpenTasks(): Flow<List<RoomTask>> =
        readFailure?.let { error -> flow { throw error } } ?: this.tasks.map { all -> all.filter(RoomTask::isOpen) }

    override fun observeWaitingTasks(since: Instant): Flow<List<RoomTask>> =
        tasks.map { all -> all.filter { task -> task.isWaitingToRetry && task.notDoneAt?.let { it >= since } == true } }

    override fun observeEvents(taskId: String): Flow<List<TaskEvent>> = events.map { it[taskId].orEmpty() }

    override suspend fun report(task: RoomTask, photo: Photo?): Result<Unit> {
        reportFailure?.let { return Result.failure(it) }
        reported += task
        tasks.value += task.copy(createdAt = now)
        photo?.let { photos.value += it.id to it.copy(createdAt = now) }
        return Result.success(Unit)
    }

    override suspend fun photo(photoId: String): Result<Photo?> {
        photoFailure?.let { return Result.failure(it) }
        return Result.success(photos.value[photoId])
    }

    override suspend fun deleteClosedBefore(closedBefore: Instant): Result<Int> {
        val expired = photos.value.values.filter { photo -> photo.ownerClosedAt?.let { it < closedBefore } == true }
        photos.value -= expired.map { it.id }.toSet()
        return Result.success(expired.size)
    }

    override suspend fun apply(taskId: String, step: TaskStep): Result<Unit> {
        stepFailure?.let { return Result.failure(it) }
        steps += taskId to step
        tasks.value = tasks.value.map { task -> if (task.id == taskId) task.after(step) else task }
        events.value += taskId to events.value[taskId].orEmpty() + step.event.copy(at = now)
        holdNights(step)
        keepPhotos(step)
        return Result.success(Unit)
    }

    override suspend fun saveChecklist(taskId: String, checklist: List<TaskChecklistItem>): Result<Unit> {
        stepFailure?.let { return Result.failure(it) }
        tasks.value = tasks.value.map { if (it.id == taskId) it.copy(checklist = checklist) else it }
        return Result.success(Unit)
    }

    override fun observeActiveBlocks(): Flow<List<RoomBlock>> = blocks.map { all -> all.filter { it.active } }

    override fun observeBlocksStartingBetween(from: CalendarDate, until: CalendarDate): Flow<List<RoomBlock>> =
        blocks.map { all -> all.filter { it.days.from >= from && it.days.from < until } }

    private fun holdNights(step: TaskStep) {
        when (step) {
            is TaskStep.Block -> {
                blocks.value += step.block
                nights.value += step.block.roomNights
            }
            is TaskStep.ExtendBlock -> {
                blocks.value = blocks.value.map { if (it.id == step.block.id) it.copy(days = BlockDays(it.days.from, step.until)) else it }
                nights.value += step.block.copy(days = BlockDays(step.block.days.until ?: step.until, step.until)).roomNights
            }
            is TaskStep.Unblock -> lift(step.lift)
            is TaskStep.Finish -> step.lift?.let(::lift)
            is TaskStep.Cancel -> step.lift?.let(::lift)
            else -> Unit
        }
    }

    private fun keepPhotos(step: TaskStep) {
        val closing = when (step) {
            is TaskStep.Finish -> step.photoId
            is TaskStep.Cancel -> step.photoId
            else -> null
        }
        closing?.let { id -> photos.value[id]?.let { photos.value += id to it.copy(ownerClosedAt = now) } }
        if (step is TaskStep.AttachPhoto) {
            photos.value += step.photo.id to step.photo.copy(createdAt = now)
            step.replacedPhotoId?.let { photos.value -= it }
        }
    }

    private fun lift(lift: BlockLift) {
        blocks.value = blocks.value.map { if (it.id == lift.block.id) it.copy(active = false, days = BlockDays(it.days.from, lift.from)) else it }
        val freed = lift.freedNights.map { it.id }.toSet()
        nights.value = nights.value.filterNot { it.id in freed }
    }

    private fun RoomTask.after(step: TaskStep): RoomTask = when (step) {
        is TaskStep.Take -> copy(assignedTo = step.event.by, takenAt = now)
        is TaskStep.Start -> copy(
            state = TaskState.IN_PROGRESS,
            startedAt = if (step.firstStart) now else startedAt,
            restartedAt = if (step.retry) now else restartedAt,
            notDoneReason = notDoneReason.takeUnless { step.retry },
            notDoneAt = notDoneAt.takeUnless { step.retry },
        )
        is TaskStep.Return -> copy(state = TaskState.PENDING, notes = step.event.note)
        is TaskStep.Finish -> copy(state = TaskState.DONE, finishedAt = now, resolution = step.resolution, blockId = if (step.lift != null) null else blockId)
        is TaskStep.Cancel -> copy(state = TaskState.CANCELLED, cancelReason = step.event.note, cancelledAt = now, blockId = if (step.lift != null) null else blockId)
        is TaskStep.Block -> copy(blockId = step.block.id, blockRequest = null)
        is TaskStep.ExtendBlock -> this
        is TaskStep.Unblock -> copy(blockId = null)
        is TaskStep.RequestBlock -> copy(blockRequest = step.stay)
        is TaskStep.AttachPhoto -> copy(photoId = step.photo.id)
        is TaskStep.NotDone -> copy(state = TaskState.NOT_DONE, notDoneReason = step.reason, notDoneAt = now)
        is TaskStep.Prioritize -> copy(priority = TaskPriority.URGENT)
        is TaskStep.Assign -> when (val assignee = step.assignee) {
            is TaskAssignee.Employee -> copy(state = TaskState.PENDING, assignedTo = assignee.employeeId, provider = null, takenAt = now)
            is TaskAssignee.Provider -> copy(state = TaskState.PENDING, assignedTo = null, provider = assignee.provider, takenAt = now)
            TaskAssignee.Nobody -> copy(state = TaskState.PENDING, assignedTo = null, provider = null, takenAt = null)
        }
    }
}

/** The blocks of the rooms, for the tests of the board and the calendar that do not do tasks. */
class FakeRoomBlockRepository(vararg blocks: RoomBlock) : RoomBlockRepository {
    val blocks = MutableStateFlow(blocks.toList())

    override fun observeActiveBlocks(): Flow<List<RoomBlock>> = this.blocks.map { all -> all.filter { it.active } }

    override fun observeBlocksStartingBetween(from: CalendarDate, until: CalendarDate): Flow<List<RoomBlock>> =
        this.blocks.map { all -> all.filter { it.days.from >= from && it.days.from < until } }
}

/** Keeps the first [maxBytes] of what it gets, so the tests can see the size was respected; an empty image cannot be read. */
class FakePhotoCompressor : PhotoCompressor {
    val sizes = mutableListOf<Int>()

    override suspend fun compress(image: ByteArray, maxBytes: Int): Result<ByteArray> {
        sizes += maxBytes
        if (image.isEmpty()) return Result.failure(PhotoError.Unreadable)
        return Result.success(image.copyOf(minOf(image.size, maxBytes)))
    }
}

/**
 * The cleanings the app creates by itself, over the same tasks and rooms the screens read. Like the
 * transaction, a day already marked creates nothing; a touch-up leaves its room to be cleaned.
 */
class FakeCleaningRepository(
    private val tasks: FakeRoomTaskRepository,
    private val rooms: FakeRoomRepository? = null,
    private val now: Instant = Instant.parse("2026-12-02T11:00:00Z"),
) : CleaningDayRepository, TouchUpRepository {
    val days = MutableStateFlow<Set<CalendarDate>>(emptySet())
    var failure: Throwable? = null
    val touchUps = mutableListOf<RoomTask>()

    override suspend fun isCreated(date: CalendarDate): Result<Boolean> {
        failure?.let { return Result.failure(it) }
        return Result.success(date in days.value)
    }

    override suspend fun create(day: DailyCleaning): Result<Int> {
        failure?.let { return Result.failure(it) }
        if (day.date in days.value) return Result.success(0)
        days.value += day.date
        tasks.tasks.value += day.tasks.map { it.copy(createdAt = now) }
        rooms?.let { repository ->
            val starts = day.startingToCount.associateBy { it.roomId }
            repository.rooms.value = repository.rooms.value.map { room ->
                val start = starts[room.id] ?: return@map room
                room.copy(
                    deepCleaningSince = if (start.deepCleaning) day.date else room.deepCleaningSince,
                    sheetsChangedOn = if (start.sheets) day.date else room.sheetsChangedOn,
                )
            }
        }
        return Result.success(day.tasks.size)
    }

    override suspend fun createTouchUp(task: RoomTask): Result<Unit> {
        failure?.let { return Result.failure(it) }
        touchUps += task
        tasks.tasks.value += task.copy(createdAt = now)
        rooms?.let { repository ->
            repository.rooms.value = repository.rooms.value.map {
                if (it.id == task.roomId) it.copy(housekeeping = Housekeeping.DIRTY, housekeepingChangedBy = task.createdBy, housekeepingChangedAt = now) else it
            }
        }
        return Result.success(Unit)
    }
}

/** The lists an administrator saved, live; a kind without one uses the basic list. */
class FakeChecklistTemplateRepository(vararg saved: Pair<TaskType, List<ChecklistItem>>) : ChecklistTemplateRepository {
    val templates = MutableStateFlow(saved.toMap())
    var saveFailure: Throwable? = null

    override fun observeTemplates(): Flow<Map<TaskType, List<ChecklistItem>>> = templates

    override suspend fun save(type: TaskType, items: List<ChecklistItem>, updatedBy: String): Result<Unit> {
        saveFailure?.let { return Result.failure(it) }
        templates.value += type to items
        return Result.success(Unit)
    }
}
