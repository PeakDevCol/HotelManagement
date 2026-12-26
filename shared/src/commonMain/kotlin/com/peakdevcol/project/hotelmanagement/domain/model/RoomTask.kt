package com.peakdevcol.project.hotelmanagement.domain.model

import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Section 6.11: who does a task. */
enum class TaskKind(val area: UserArea) {
    MAINTENANCE(UserArea.MAINTENANCE),

    /** M15: housekeeping. */
    CLEANING(UserArea.HOUSEKEEPING),
}

/** Section 8: why a task exists. A damage report is corrective (RF-MAN-01). */
enum class TaskType(val kind: TaskKind) {
    CORRECTIVE(TaskKind.MAINTENANCE),

    /** RF-MAN-06: created by a plan when it is due. */
    PREVENTIVE(TaskKind.MAINTENANCE),

    // RF-LIM-02 with decision 7A of M15: after the rooms with an arrival today, the cleanings go in this order.

    /** RF-LIM-01 with decision 6A of M15: the check-out, or a stay that moves, leaves its room to clean. */
    DEPARTURE(TaskKind.CLEANING),

    /** RF-LIM-01 with decision 5A of M15: every so many days, when the room is free. */
    DEEP(TaskKind.CLEANING),

    /** RF-MAN-05 with decision 7A of M14: a free room after a maintenance. */
    TOUCH_UP(TaskKind.CLEANING),

    /** RF-LIM-01 with decision 4A of M15: an occupied room that does not leave today. */
    STAYOVER(TaskKind.CLEANING),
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

/** Section 6.11. */
enum class TaskState {
    PENDING,
    IN_PROGRESS,
    DONE,

    /** RF-LIM-05: only for cleaning. */
    NOT_DONE,
    CANCELLED,
}

/** RF-LIM-05 and decision 1A of the first PR of M15: why a cleaning was not done. */
enum class NotDoneReason {
    /** Decision 8A of M15: the room shows again after the hours of the parameter. */
    DO_NOT_DISTURB,
    REFUSED,

    /** The check-out closes the stayover of the room the guest left. */
    GUEST_LEFT,
}

/** RF-MAN-04 with decision 3A of the second PR of M14: a company or person from outside, with a phone to call them. */
data class TaskProvider(val name: String, val phone: String)

/** RF-MAN-05: what was done to finish a maintenance task. The cost is optional. */
data class TaskResolution(
    val work: String,
    val materials: String = "",
    val cost: Long? = null,
    val minutes: Int,
)

/**
 * A task on a room (section 6.11), stored at `RoomTasks/{id}`. A pending task without [assignedTo]
 * nor [provider] is free for anyone of its area to take (RF-TAR-03). [notes] is the note of the
 * last time it was given back (decision 5A of M14); every change stays in its history.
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
    /** RF-MAN-04: an outside provider has it instead of an employee. */
    val provider: TaskProvider? = null,
    /** When it was taken or assigned. */
    val takenAt: Instant? = null,
    /** The first time it was started, so a task given back keeps when the work began. */
    val startedAt: Instant? = null,
    /**
     * Decision 4A of the fourth PR of M15: when a cleaning left for "no molestar" was started again,
     * so its time does not count the wait.
     */
    val restartedAt: Instant? = null,
    val finishedAt: Instant? = null,
    /** The server time of its cancellation, its last change: cancelled tasks never change again. */
    val cancelledAt: Instant? = null,
    val notes: String? = null,
    val resolution: TaskResolution? = null,
    val cancelReason: String? = null,
    /** RF-MAN-03: the block of its room in effect, if any. */
    val blockId: String? = null,
    /** RF-TAR-07: its photo, read only when its detail opens (V7). */
    val photoId: String? = null,
    /** RF-MAN-06: the plan that created it and the day it was due; also the day of a stayover or a deep cleaning (RF-LIM-01). */
    val planId: String? = null,
    val dueDate: CalendarDate? = null,
    /** RF-LIM-01 with decision 6A of M15: the stay that left the room of a departure. */
    val reservationId: String? = null,
    /** RF-MAN-05: the maintenance a touch-up comes from. */
    val sourceTaskId: String? = null,
    /** RF-LIM-05: why it was not done, and when, the server time. */
    val notDoneReason: NotDoneReason? = null,
    val notDoneAt: Instant? = null,
    /** RF-LIM-04: the list of a cleaning, as its kind had it when it was created. */
    val checklist: List<TaskChecklistItem> = emptyList(),
    /**
     * Decision 3A of the third PR of M14: the days someone wanted to block when other stays held
     * them. Reception sees it, moves the guests and blocks.
     */
    val blockRequest: Stay? = null,
    /** RF-TAR-05: saved on the device and still waiting for the connection to reach the server. */
    val isPendingToSend: Boolean = false,
) {
    val kind: TaskKind get() = type.kind

    val isOpen: Boolean get() = state == TaskState.PENDING || state == TaskState.IN_PROGRESS

    /** Nobody has it: neither an employee nor a provider. */
    val isFree: Boolean get() = assignedTo == null && provider == null

    /** RF-MAN-02: only maintenance warns of urgency; an urgent cleaning just goes first in its list. */
    val isUrgentNotStarted: Boolean
        get() = state == TaskState.PENDING && priority == TaskPriority.URGENT && kind == TaskKind.MAINTENANCE

    /** Decision 8A of M15: a cleaning left for "no molestar", which who had it starts again later. */
    val isWaitingToRetry: Boolean get() = state == TaskState.NOT_DONE && notDoneReason == NotDoneReason.DO_NOT_DISTURB
}

const val MAX_TASK_TEXT_LENGTH = 500
const val MAX_TASK_WORK_LENGTH = 1_000

/** A week of work: a longer time is a typing mistake. */
const val MAX_TASK_MINUTES = 7 * 24 * 60

const val MAX_PROVIDER_NAME_LENGTH = 100

/** Colombian phones have 7 (landlines) or 10 digits; a foreign one with its country code, up to 15. */
val PROVIDER_PHONE_DIGITS = 7..15

/** Section 3: an administrator, or a basic employee of the area of the task. Reception assigns tasks but does not do them. */
fun User.doesTasksOf(kind: TaskKind): Boolean =
    type == UserType.ADMIN || (type == UserType.BASIC && area == kind.area)

/** RF-TAR-01: reception and the administrators see every task. */
val User.seesEveryTask: Boolean get() = isReceptionOrAdmin

/** RF-TAR-01: the tasks of the area of the employee that are free or theirs, or all of them for reception and the administrators. */
fun User.sees(task: RoomTask): Boolean =
    seesEveryTask || (doesTasksOf(task.kind) && (task.isFree || task.assignedTo == id))

/** RF-TAR-02 with decision 1A of the second PR of M14: who a task of [kind] is assigned to, an active basic employee of its area. */
fun Employee.canBeAssigned(kind: TaskKind): Boolean = active && type == UserType.BASIC && area == kind.area

/** What can be done with a task, in the order the detail offers it. */
enum class TaskAction {
    TAKE,
    START,
    FINISH,

    /** Decision 5A: back to pending with a note, still in the hands of who had it. */
    RETURN,

    /** RF-LIM-05: "no molestar" or the guest refused the service. */
    NOT_DONE,

    /** RF-MAN-03 with decision 2A of the third PR of M14. */
    BLOCK,

    /** Decision 4A of the third PR of M14: more nights, or free the room before finishing. */
    EXTEND_BLOCK,
    UNBLOCK,

    /** RF-TAR-07 with decision 1A of the fourth PR of M14: add the photo, or change it. */
    ATTACH_PHOTO,

    /** RF-LIM-02 with decision 7A of M15: reception puts a cleaning first. */
    PRIORITIZE,

    /** RF-TAR-02 and RF-MAN-04: to an employee of the area, to a provider or to nobody. */
    ASSIGN,
    CANCEL,
}

/**
 * The transitions of section 6.11 that [user] may make now. The Firestore rules apply the same
 * ones. A task with a provider is moved by reception and the administrators (P36).
 */
fun RoomTask.actionsFor(user: User): List<TaskAction> = buildList {
    val holder = assignedTo == user.id || (provider != null && user.seesEveryTask)
    if (state == TaskState.PENDING && isFree && user.doesTasksOf(kind)) add(TaskAction.TAKE)
    if ((state == TaskState.PENDING || isWaitingToRetry) && holder) add(TaskAction.START)
    if (state == TaskState.IN_PROGRESS && holder) {
        add(TaskAction.FINISH)
        add(TaskAction.RETURN)
    }
    // Section 6.11: only who has the cleaning says it was not done.
    if (kind == TaskKind.CLEANING && isOpen && assignedTo == user.id) add(TaskAction.NOT_DONE)
    // Decision 2A of the third PR of M14: who has the task in maintenance, reception and the
    // administrators. Only maintenance blocks rooms (RF-MAN-03).
    val blocks = kind == TaskKind.MAINTENANCE && isOpen && (assignedTo == user.id || user.seesEveryTask)
    if (blocks && blockId == null) add(TaskAction.BLOCK)
    if (blocks && blockId != null) {
        add(TaskAction.EXTEND_BLOCK)
        add(TaskAction.UNBLOCK)
    }
    // Decision 1A of the fourth PR of M14: who reported it, who has it, reception and the administrators.
    if (isOpen && (createdBy == user.id || assignedTo == user.id || user.seesEveryTask)) add(TaskAction.ATTACH_PHOTO)
    if (kind == TaskKind.CLEANING && isOpen && user.seesEveryTask && priority != TaskPriority.URGENT) add(TaskAction.PRIORITIZE)
    if (isOpen && user.seesEveryTask) add(TaskAction.ASSIGN)
    if (isOpen && user.type == UserType.ADMIN) add(TaskAction.CANCEL)
}

/**
 * Section 6.13 with decision 6A of the second PR of M14: when the task should have started at the
 * latest. Urgent and normal ones count from the report; a high one has until the end of the
 * operational day it was reported in; a low one has no deadline.
 */
fun RoomTask.startDeadline(settings: HotelSettings): Instant? {
    val reportedAt = createdAt ?: return null
    return when (priority) {
        TaskPriority.URGENT -> reportedAt + settings.maintenanceUrgentHours.hours
        TaskPriority.HIGH -> {
            val dayStart = settings.operationalDayStartMinutes
            startOfOperationalDay(operationalDateOf(reportedAt, dayStart).plusDays(1), dayStart)
        }
        TaskPriority.NORMAL -> reportedAt + settings.maintenanceNormalDays.days
        TaskPriority.LOW -> null
    }
}

/**
 * Decision 5A of the second PR of M14: a pending maintenance that never started and is past its
 * deadline. The target times are of maintenance (section 6.13), so a cleaning is never late.
 */
fun RoomTask.isLate(now: Instant, settings: HotelSettings): Boolean {
    if (kind != TaskKind.MAINTENANCE || state != TaskState.PENDING || startedAt != null) return false
    val deadline = startDeadline(settings) ?: return false
    return now > deadline
}

/** Why a task was not reported or changed. */
sealed class TaskError(message: String) : Exception(message) {
    data object MissingRoom : TaskError("There is no active room with that number")
    data object MissingCategory : TaskError("The category is required")
    data object BlankDescription : TaskError("The description is required")
    data object BlankNote : TaskError("The note is required")
    data object BlankWork : TaskError("What was done is required")
    data object InvalidMinutes : TaskError("The time must be from 1 minute to a week")
    data object BlankReason : TaskError("The reason is required")

    /** RF-TAR-02 with decision 1A of the second PR: only an active basic employee of the area of the task. */
    data object InvalidAssignee : TaskError("The task goes to an active employee of its area")
    data object BlankProviderName : TaskError("The name of the provider is required")
    data object InvalidProviderPhone : TaskError("The phone of the provider has from 7 to 15 digits")

    /** Decision 1A of the third PR of M14. */
    data object InvalidBlockDates : TaskError("A block has from 1 to $MAX_BLOCK_NIGHTS nights and starts today or later")

    /** RF-LIM-04: the required points of the list are marked before finishing. */
    data object ChecklistIncomplete : TaskError("The required points of the list are not checked")

    /** Decision 3A of the third PR of M14: other stays hold these nights. [requested] when the block was left pending for reception. */
    data class NightsTaken(val nights: List<TakenNight>, val requested: Boolean) : TaskError("Other stays hold some of those nights")

    /** The task is no longer as the employee saw it: someone else took it, or it was cancelled. */
    data object Changed : TaskError("The task changed in the meantime")
    /** Taking, assigning and blocking need it (RF-TAR-05), and finishing or cancelling with a block too (decision 6A of the third PR). */
    data object NoConnection : TaskError("This change needs connection")
    data object NotAllowed : TaskError("Not allowed")
    data object NoSession : TaskError("There is no session")
    data object Unknown : TaskError("Unknown error")
}
