package com.peakdevcol.project.hotelmanagement.domain.model

import kotlin.time.Instant

/** Section 6.11: who does a task. Maintenance comes with M14; cleaning joins with M15. */
enum class TaskKind(val area: UserArea) {
    MAINTENANCE(UserArea.MAINTENANCE),
}

/** Section 8: why a task exists. A damage report is corrective (RF-MAN-01). */
enum class TaskType(val kind: TaskKind) {
    CORRECTIVE(TaskKind.MAINTENANCE),
}

/** Section 6.13, from the most to the least urgent: the lists show them in this order (RF-TAR-01). */
enum class TaskPriority {
    URGENT,
    HIGH,
    NORMAL,
    LOW,
}

/**
 * RF-MAN-01: what broke, in the order of the PRD. Decision 4A of M14: each one suggests the priority
 * of the table of section 6.13, and whoever reports can change it.
 */
enum class DamageCategory(val suggestedPriority: TaskPriority) {
    ELECTRICITY(TaskPriority.URGENT),
    PLUMBING(TaskPriority.URGENT),
    AIR_CONDITIONING(TaskPriority.HIGH),
    TV_OR_INTERNET(TaskPriority.HIGH),
    LOCKSMITH(TaskPriority.URGENT),
    FURNITURE(TaskPriority.NORMAL),
    OTHER(TaskPriority.NORMAL),
}

/** Section 6.11. "No realizada" is only for cleaning, so it comes with M15. */
enum class TaskState {
    PENDING,
    IN_PROGRESS,
    DONE,
    CANCELLED,
}

/** RF-MAN-05: what was done to finish a maintenance task. The cost is optional. */
data class TaskResolution(
    val work: String,
    val materials: String = "",
    val cost: Long? = null,
    val minutes: Int,
)

/**
 * A task on a room (section 6.11), stored at `RoomTasks/{id}`. A pending task without [assignedTo]
 * is free for anyone of its area to take (RF-TAR-03). [notes] is the note of the last time it was
 * given back (decision 5A of M14); every change stays in its history.
 */
data class RoomTask(
    val id: String,
    val roomId: String,
    val type: TaskType,
    val priority: TaskPriority,
    val category: DamageCategory?,
    val description: String,
    val state: TaskState,
    val createdBy: String,
    val createdAt: Instant? = null,
    val assignedTo: String? = null,
    val takenAt: Instant? = null,
    /** The first time it was started, so a task given back keeps when the work began. */
    val startedAt: Instant? = null,
    val finishedAt: Instant? = null,
    val notes: String? = null,
    val resolution: TaskResolution? = null,
    val cancelReason: String? = null,
    /** RF-TAR-05: saved on the device and still waiting for the connection to reach the server. */
    val isPendingToSend: Boolean = false,
) {
    val kind: TaskKind get() = type.kind

    val isOpen: Boolean get() = state == TaskState.PENDING || state == TaskState.IN_PROGRESS
}

const val MAX_TASK_TEXT_LENGTH = 500
const val MAX_TASK_WORK_LENGTH = 1_000

/** A week of work: a longer time is a typing mistake. */
const val MAX_TASK_MINUTES = 7 * 24 * 60

/** Section 3: an administrator, or a basic employee of the area of the task. Reception assigns tasks but does not do them. */
fun User.doesTasksOf(kind: TaskKind): Boolean =
    type == UserType.ADMIN || (type == UserType.BASIC && area == kind.area)

/** RF-TAR-01: reception and the administrators see every task. */
val User.seesEveryTask: Boolean get() = type == UserType.RECEPTION || type == UserType.ADMIN

/** RF-TAR-01: the tasks of the area of the employee that are free or theirs, or all of them for reception and the administrators. */
fun User.sees(task: RoomTask): Boolean =
    seesEveryTask || (doesTasksOf(task.kind) && (task.assignedTo == null || task.assignedTo == id))

/** What can be done with a task, in the order the detail offers it. */
enum class TaskAction {
    TAKE,
    START,
    FINISH,

    /** Decision 5A: back to pending with a note, still in the hands of who had it. */
    RETURN,
    CANCEL,
}

/** The transitions of section 6.11 that [user] may make now. The Firestore rules apply the same ones. */
fun RoomTask.actionsFor(user: User): List<TaskAction> = buildList {
    val holder = assignedTo == user.id
    if (state == TaskState.PENDING && assignedTo == null && user.doesTasksOf(kind)) add(TaskAction.TAKE)
    if (state == TaskState.PENDING && holder) add(TaskAction.START)
    if (state == TaskState.IN_PROGRESS && holder) {
        add(TaskAction.FINISH)
        add(TaskAction.RETURN)
    }
    if (isOpen && user.type == UserType.ADMIN) add(TaskAction.CANCEL)
}

/** RF-TAR-01: the most urgent first and, within a priority, the oldest. */
val TASK_ORDER: Comparator<RoomTask> = compareBy<RoomTask>({ it.priority.ordinal }, { it.createdAt ?: Instant.DISTANT_FUTURE })

/** Why a task was not reported or changed. */
sealed class TaskError(message: String) : Exception(message) {
    data object MissingRoom : TaskError("There is no active room with that number")
    data object MissingCategory : TaskError("The category is required")
    data object BlankDescription : TaskError("The description is required")
    data object BlankNote : TaskError("The note is required")
    data object BlankWork : TaskError("What was done is required")
    data object InvalidMinutes : TaskError("The time must be from 1 minute to a week")
    data object BlankReason : TaskError("The reason is required")

    /** The task is no longer as the employee saw it: someone else took it, or it was cancelled. */
    data object Changed : TaskError("The task changed in the meantime")
    data object NoConnection : TaskError("Taking a task needs connection")
    data object NotAllowed : TaskError("Not allowed")
    data object NoSession : TaskError("There is no session")
    data object Unknown : TaskError("Unknown error")
}
