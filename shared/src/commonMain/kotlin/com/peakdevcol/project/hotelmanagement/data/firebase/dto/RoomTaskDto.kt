package com.peakdevcol.project.hotelmanagement.data.firebase.dto

import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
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
)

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
    val finishedAt: BaseTimestamp? = null,
    val notes: String? = null,
    val resolution: TaskResolutionDto? = null,
    val cancelReason: String? = null,
    val createdBy: String = "",
    val createdAt: BaseTimestamp? = null,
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
        finishedAt = (finishedAt as? Timestamp)?.toInstant(),
        notes = notes,
        resolution = resolution?.let { TaskResolution(work = it.work, materials = it.materials, cost = it.cost, minutes = it.minutes) },
        cancelReason = cancelReason,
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

internal fun TaskEvent.toNewDto() = TaskEventDto(
    type = type.code(),
    by = by,
    at = Timestamp.ServerTimestamp,
    note = note,
    assignedTo = assignedTo,
    providerName = providerName,
)

/** Null when its type is unknown, so a history never shows a change the app cannot explain. */
internal fun TaskEventDto.toEvent(id: String): TaskEvent? {
    val eventType = TaskEventType.entries.firstOrNull { it.code() == type } ?: return null
    return TaskEvent(
        id = id,
        type = eventType,
        by = by,
        at = (at as? Timestamp)?.toInstant(),
        note = note,
        assignedTo = assignedTo,
        providerName = providerName,
    )
}

internal fun TaskKind.code(): String = when (this) {
    TaskKind.MAINTENANCE -> "maintenance"
}

internal fun TaskType.code(): String = when (this) {
    TaskType.CORRECTIVE -> "corrective"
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
    TaskState.CANCELLED -> "cancelled"
}

internal fun TaskEventType.code(): String = when (this) {
    TaskEventType.TAKEN -> "taken"
    TaskEventType.STARTED -> "started"
    TaskEventType.RETURNED -> "returned"
    TaskEventType.FINISHED -> "finished"
    TaskEventType.CANCELLED -> "cancelled"
    TaskEventType.ASSIGNED -> "assigned"
}
