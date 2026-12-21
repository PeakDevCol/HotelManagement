package com.peakdevcol.project.hotelmanagement.data.firebase.dto

import com.peakdevcol.project.hotelmanagement.domain.model.BlockDays
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.NotDoneReason
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.TaskChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEvent
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEventType
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskProvider
import com.peakdevcol.project.hotelmanagement.domain.model.TaskResolution
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import dev.gitlive.firebase.firestore.BaseTimestamp
import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable

/** A task of a room as reported (RF-MAN-01): only what the rules let a report carry. */
@Serializable
internal data class NewRoomTaskDto(
    val roomId: String,
    val kind: String,
    val type: String,
    val priority: String,
    val category: String,
    val description: String,
    val state: String,
    val createdBy: String,
    val createdAt: BaseTimestamp,
    /** RF-TAR-07: the photo created in the same write, if any. */
    val photoId: String? = null,
)

/** RF-MAN-06: a preventive task as its plan creates it, with the fixed id of the room, the day and the plan. */
@Serializable
internal data class NewPreventiveTaskDto(
    val roomId: String,
    val kind: String,
    val type: String,
    val priority: String,
    val description: String,
    val state: String,
    val createdBy: String,
    val createdAt: BaseTimestamp,
    val planId: String,
    val dueDate: String,
)

/** RF-LIM-01: a stayover or a deep cleaning of the day, with the fixed id of the room, the day and the type. */
@Serializable
internal data class NewDailyCleaningDto(
    val roomId: String,
    val kind: String,
    val type: String,
    val priority: String,
    val description: String,
    val state: String,
    val createdBy: String,
    val createdAt: BaseTimestamp,
    val dueDate: String,
    val checklist: List<TaskChecklistItemDto>,
)

/** RF-LIM-01 with decision 6A of M15: the departure of the room a stay leaves. */
@Serializable
internal data class NewDepartureDto(
    val roomId: String,
    val kind: String,
    val type: String,
    val priority: String,
    val description: String,
    val state: String,
    val createdBy: String,
    val createdAt: BaseTimestamp,
    val reservationId: String,
    val checklist: List<TaskChecklistItemDto>,
)

/** Item 1 of the review of 2026-12-21: the cleaning of a free room an administrator leaves to be cleaned by hand. */
@Serializable
internal data class NewManualCleaningDto(
    val roomId: String,
    val kind: String,
    val type: String,
    val priority: String,
    val description: String,
    val state: String,
    val createdBy: String,
    val createdAt: BaseTimestamp,
    val checklist: List<TaskChecklistItemDto>,
)

/** RF-MAN-05 with decision 7A of M14: the touch-up of a free room after a maintenance. */
@Serializable
internal data class NewTouchUpDto(
    val roomId: String,
    val kind: String,
    val type: String,
    val priority: String,
    val description: String,
    val state: String,
    val createdBy: String,
    val createdAt: BaseTimestamp,
    val sourceTaskId: String,
    val checklist: List<TaskChecklistItemDto>,
)

/** RF-LIM-04: a point of the list of a cleaning. */
@Serializable
internal data class TaskChecklistItemDto(
    val text: String = "",
    val required: Boolean = false,
    val done: Boolean = false,
)

internal fun TaskChecklistItem.toDto() = TaskChecklistItemDto(text = text, required = required, done = done)

internal fun TaskChecklistItemDto.toItem() = TaskChecklistItem(text = text, required = required, done = done)

/** RF-MAN-04: the provider that has the task. */
@Serializable
internal data class TaskProviderDto(
    val name: String = "",
    val phone: String = "",
)

/** RF-MAN-05: what was done. The cost is left out when there was none. */
@Serializable
internal data class TaskResolutionDto(
    val work: String = "",
    val materials: String = "",
    val cost: Long? = null,
    val minutes: Int = 0,
)

/** A task of a room stored at `RoomTasks/{id}` (section 8). */
@Serializable
internal data class RoomTaskDto(
    val roomId: String = "",
    val kind: String = "",
    val type: String = "",
    val priority: String = "",
    val category: String? = null,
    val description: String = "",
    val state: String = "",
    val assignedTo: String? = null,
    val provider: TaskProviderDto? = null,
    val takenAt: BaseTimestamp? = null,
    val startedAt: BaseTimestamp? = null,
    val restartedAt: BaseTimestamp? = null,
    val finishedAt: BaseTimestamp? = null,
    val notes: String? = null,
    val resolution: TaskResolutionDto? = null,
    val cancelReason: String? = null,
    val blockId: String? = null,
    val blockRequest: BlockDaysDto? = null,
    val photoId: String? = null,
    val planId: String? = null,
    val dueDate: String? = null,
    val reservationId: String? = null,
    val sourceTaskId: String? = null,
    val notDoneReason: String? = null,
    val notDoneAt: BaseTimestamp? = null,
    val checklist: List<TaskChecklistItemDto> = emptyList(),
    val createdBy: String = "",
    val createdAt: BaseTimestamp? = null,
    val updatedAt: BaseTimestamp? = null,
)

/** Decision 3A of the third PR of M14: the days asked for a block, of Colombia, written as `2026-12-03`. */
@Serializable
internal data class BlockDaysDto(
    val from: String = "",
    val until: String = "",
)

/** An event of the history at `RoomTasks/{id}/events/{id}`, signed with the time of the server (RNF-11). */
@Serializable
internal data class TaskEventDto(
    val type: String = "",
    val by: String = "",
    val at: BaseTimestamp? = null,
    val note: String? = null,
    val assignedTo: String? = null,
    val providerName: String? = null,
    /** RF-MAN-03: the days blocked, extended, freed or asked for. */
    val from: String? = null,
    val until: String? = null,
)

internal fun RoomTask.toNewDto() = NewRoomTaskDto(
    roomId = roomId,
    kind = kind.code(),
    type = type.code(),
    priority = priority.code(),
    category = category?.code().orEmpty(),
    description = description,
    state = state.code(),
    createdBy = createdBy,
    createdAt = Timestamp.ServerTimestamp,
    photoId = photoId,
)

internal fun RoomTask.toNewPreventiveDto() = NewPreventiveTaskDto(
    roomId = roomId,
    kind = kind.code(),
    type = type.code(),
    priority = priority.code(),
    description = description,
    state = state.code(),
    createdBy = createdBy,
    createdAt = Timestamp.ServerTimestamp,
    planId = planId.orEmpty(),
    dueDate = dueDate?.isoText.orEmpty(),
)

internal fun RoomTask.toNewDailyCleaningDto() = NewDailyCleaningDto(
    roomId = roomId,
    kind = kind.code(),
    type = type.code(),
    priority = priority.code(),
    description = description,
    state = state.code(),
    createdBy = createdBy,
    createdAt = Timestamp.ServerTimestamp,
    dueDate = dueDate?.isoText.orEmpty(),
    checklist = checklist.map { it.toDto() },
)

internal fun RoomTask.toNewDepartureDto() = NewDepartureDto(
    roomId = roomId,
    kind = kind.code(),
    type = type.code(),
    priority = priority.code(),
    description = description,
    state = state.code(),
    createdBy = createdBy,
    createdAt = Timestamp.ServerTimestamp,
    reservationId = reservationId.orEmpty(),
    checklist = checklist.map { it.toDto() },
)

internal fun RoomTask.toNewManualCleaningDto() = NewManualCleaningDto(
    roomId = roomId,
    kind = kind.code(),
    type = type.code(),
    priority = priority.code(),
    description = description,
    state = state.code(),
    createdBy = createdBy,
    createdAt = Timestamp.ServerTimestamp,
    checklist = checklist.map { it.toDto() },
)

internal fun RoomTask.toNewTouchUpDto() = NewTouchUpDto(
    roomId = roomId,
    kind = kind.code(),
    type = type.code(),
    priority = priority.code(),
    description = description,
    state = state.code(),
    createdBy = createdBy,
    createdAt = Timestamp.ServerTimestamp,
    sourceTaskId = sourceTaskId.orEmpty(),
    checklist = checklist.map { it.toDto() },
)

/** Null when a code is unknown, so the list never shows a task the app cannot handle. */
internal fun RoomTaskDto.toRoomTask(id: String, isPendingToSend: Boolean = false): RoomTask? {
    val taskType = TaskType.entries.firstOrNull { it.code() == type } ?: return null
    return RoomTask(
        id = id,
        roomId = roomId,
        type = taskType,
        priority = TaskPriority.entries.firstOrNull { it.code() == priority } ?: return null,
        category = category?.let { code -> DamageCategory.entries.firstOrNull { it.code() == code } },
        description = description,
        state = TaskState.entries.firstOrNull { it.code() == state } ?: return null,
        createdBy = createdBy,
        createdAt = (createdAt as? Timestamp)?.toInstant(),
        assignedTo = assignedTo,
        provider = provider?.let { TaskProvider(name = it.name, phone = it.phone) },
        takenAt = (takenAt as? Timestamp)?.toInstant(),
        startedAt = (startedAt as? Timestamp)?.toInstant(),
        restartedAt = (restartedAt as? Timestamp)?.toInstant(),
        finishedAt = (finishedAt as? Timestamp)?.toInstant(),
        cancelledAt = (updatedAt as? Timestamp)?.toInstant()?.takeIf { state == TaskState.CANCELLED.code() },
        notes = notes,
        resolution = resolution?.let { TaskResolution(work = it.work, materials = it.materials, cost = it.cost, minutes = it.minutes) },
        cancelReason = cancelReason,
        blockId = blockId,
        blockRequest = blockRequest?.toStay(),
        photoId = photoId,
        planId = planId,
        dueDate = dueDate?.let(CalendarDate::parse),
        reservationId = reservationId,
        sourceTaskId = sourceTaskId,
        notDoneReason = notDoneReason?.let { code -> NotDoneReason.entries.firstOrNull { it.code() == code } },
        notDoneAt = (notDoneAt as? Timestamp)?.toInstant(),
        checklist = checklist.map { it.toItem() },
        isPendingToSend = isPendingToSend,
    )
}

/** The resolution as Firestore stores it inside the task, without a cost when there was none. */
internal fun TaskResolution.toFirestoreMap(): Map<String, Any> = buildMap {
    put("work", work)
    put("materials", materials)
    cost?.let { put("cost", it) }
    put("minutes", minutes)
}

/** The provider as Firestore stores it inside the task. */
internal fun TaskProvider.toFirestoreMap(): Map<String, Any> = mapOf("name" to name, "phone" to phone)

// RF-LIM-05: the event of a cleaning not done keeps its reason in the note.
internal fun TaskEvent.toNewDto() = TaskEventDto(
    type = type.code(),
    by = by,
    at = Timestamp.ServerTimestamp,
    note = notDoneReason?.code() ?: note,
    assignedTo = assignedTo,
    providerName = providerName,
    from = block?.from?.isoText,
    until = block?.until?.isoText,
)

/** The days of a block as Firestore stores them inside the task. */
internal fun Stay.toBlockDaysMap(): Map<String, Any> = mapOf("from" to checkIn.isoText, "until" to checkOut.isoText)

private fun BlockDaysDto.toStay(): Stay? {
    val first = CalendarDate.parse(from) ?: return null
    val last = CalendarDate.parse(until) ?: return null
    return Stay(first, last)
}

/** Null when its type is unknown, so a history never shows a change the app cannot explain. */
internal fun TaskEventDto.toEvent(id: String): TaskEvent? {
    val eventType = TaskEventType.entries.firstOrNull { it.code() == type } ?: return null
    val reason = note?.takeIf { eventType == TaskEventType.NOT_DONE }?.let { code -> NotDoneReason.entries.firstOrNull { it.code() == code } }
    return TaskEvent(
        id = id,
        type = eventType,
        by = by,
        at = (at as? Timestamp)?.toInstant(),
        note = note.takeIf { reason == null },
        notDoneReason = reason,
        assignedTo = assignedTo,
        providerName = providerName,
        block = blockDays(),
    )
}

// Item 8 of the review of 2026-12-21: a block with no end date has no last day.
private fun TaskEventDto.blockDays(): BlockDays? {
    val first = from?.let(CalendarDate::parse) ?: return null
    val last = until?.let { CalendarDate.parse(it) ?: return null }
    return BlockDays(first, last)
}

internal fun TaskKind.code(): String = when (this) {
    TaskKind.MAINTENANCE -> "maintenance"
    TaskKind.CLEANING -> "cleaning"
}

internal fun TaskType.code(): String = when (this) {
    TaskType.CORRECTIVE -> "corrective"
    TaskType.PREVENTIVE -> "preventive"
    TaskType.DEPARTURE -> "departure"
    TaskType.DEEP -> "deep"
    TaskType.TOUCH_UP -> "touch_up"
    TaskType.STAYOVER -> "stayover"
}

internal fun NotDoneReason.code(): String = when (this) {
    NotDoneReason.DO_NOT_DISTURB -> "do_not_disturb"
    NotDoneReason.REFUSED -> "refused"
    NotDoneReason.GUEST_LEFT -> "guest_left"
}

internal fun TaskPriority.code(): String = when (this) {
    TaskPriority.URGENT -> "urgent"
    TaskPriority.HIGH -> "high"
    TaskPriority.NORMAL -> "normal"
    TaskPriority.LOW -> "low"
}

internal fun DamageCategory.code(): String = when (this) {
    DamageCategory.ELECTRICITY -> "electricity"
    DamageCategory.PLUMBING -> "plumbing"
    DamageCategory.AIR_CONDITIONING -> "air_conditioning"
    DamageCategory.TV_OR_INTERNET -> "tv_internet"
    DamageCategory.LOCKSMITH -> "locksmith"
    DamageCategory.FURNITURE -> "furniture"
    DamageCategory.OTHER -> "other"
}

internal fun TaskState.code(): String = when (this) {
    TaskState.PENDING -> "pending"
    TaskState.IN_PROGRESS -> "in_progress"
    TaskState.DONE -> "done"
    TaskState.NOT_DONE -> "not_done"
    TaskState.CANCELLED -> "cancelled"
}

internal fun TaskEventType.code(): String = when (this) {
    TaskEventType.TAKEN -> "taken"
    TaskEventType.STARTED -> "started"
    TaskEventType.RETURNED -> "returned"
    TaskEventType.FINISHED -> "finished"
    TaskEventType.CANCELLED -> "cancelled"
    TaskEventType.ASSIGNED -> "assigned"
    TaskEventType.BLOCKED -> "blocked"
    TaskEventType.BLOCK_EXTENDED -> "block_extended"
    TaskEventType.UNBLOCKED -> "unblocked"
    TaskEventType.BLOCK_REQUESTED -> "block_requested"
    TaskEventType.PHOTO_ADDED -> "photo_added"
    TaskEventType.NOT_DONE -> "not_done"
    TaskEventType.PRIORITIZED -> "prioritized"
}
