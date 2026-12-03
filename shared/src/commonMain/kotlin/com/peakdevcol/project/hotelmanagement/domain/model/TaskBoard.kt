package com.peakdevcol.project.hotelmanagement.domain.model

import kotlin.time.Instant

enum class TaskEventType {
    /** RF-TAR-03. */
    TAKEN,
    STARTED,

    /** Decision 5A: its note says why, for example a missing spare part. */
    RETURNED,

    /** RF-MAN-05: what was done is in the task itself. */
    FINISHED,

    /** RF-TAR-06: its note is the reason. */
    CANCELLED,
}

/**
 * One change of a task, signed with who made it and the time of the server (RNF-11). The report is
 * not an event: the task itself says who reported it and when.
 */
data class TaskEvent(
    val id: String,
    val type: TaskEventType,
    val by: String,
    val at: Instant? = null,
    val note: String? = null,
)

/**
 * A change of a task, with the event that explains it. Taking needs connection (RF-TAR-03); the
 * rest are saved on the device and sent when there is connection (RF-TAR-05).
 */
sealed interface TaskStep {
    val event: TaskEvent

    data class Take(override val event: TaskEvent) : TaskStep

    /** [firstStart] keeps the time of the first start when a task given back is started again. */
    data class Start(override val event: TaskEvent, val firstStart: Boolean) : TaskStep

    /** Decision 5A: the note goes in the event and in the task. */
    data class Return(override val event: TaskEvent) : TaskStep
    data class Finish(override val event: TaskEvent, val resolution: TaskResolution) : TaskStep

    /** RF-TAR-06: the reason goes in the event and in the task. */
    data class Cancel(override val event: TaskEvent) : TaskStep
}

/** An event of the history with the name of who made it, null when the employee is unknown. */
data class TaskHistoryEntry(val event: TaskEvent, val byName: String?)

/** Each change of a task, from the oldest. */
data class TaskHistory(val entries: List<TaskHistoryEntry>)

/** A task of the list, with the number of its room and the names of who has it and who reported it. */
data class TaskListing(
    val task: RoomTask,
    val roomNumber: Int?,
    val assignedToName: String?,
    val reportedByName: String? = null,
)

/** How the list groups the tasks for the person who looks at it (RF-TAR-01). */
enum class TaskGroup {
    MINE,
    UNASSIGNED,

    /** Only reception and the administrators see the tasks someone else has. */
    OTHERS,
}

/** RF-TAR-01: the open tasks [user] sees, live. */
data class TaskBoard(
    val user: User? = null,
    val tasks: List<TaskListing> = emptyList(),
) {
    /**
     * The groups that have tasks, each by priority and age. The employee's own tasks put the ones
     * in progress first, since those are being done now.
     */
    val groups: List<Pair<TaskGroup, List<TaskListing>>>
        get() {
            val byListing = compareBy<TaskListing, RoomTask>(TASK_ORDER) { it.task }
            return TaskGroup.entries.mapNotNull { group ->
                val listings = tasks.filter { groupOf(it.task) == group }
                val ordered = if (group == TaskGroup.MINE) {
                    listings.sortedWith(compareBy<TaskListing> { it.task.state != TaskState.IN_PROGRESS }.then(byListing))
                } else {
                    listings.sortedWith(byListing)
                }
                ordered.takeIf { it.isNotEmpty() }?.let { group to it }
            }
        }

    fun listingOf(taskId: String): TaskListing? = tasks.firstOrNull { it.task.id == taskId }

    fun actionsOf(task: RoomTask): List<TaskAction> = user?.let(task::actionsFor).orEmpty()

    private fun groupOf(task: RoomTask): TaskGroup = when (task.assignedTo) {
        null -> TaskGroup.UNASSIGNED
        user?.id -> TaskGroup.MINE
        else -> TaskGroup.OTHERS
    }
}
