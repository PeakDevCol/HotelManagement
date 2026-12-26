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

    /** RF-TAR-02 and RF-MAN-04: given to an employee or a provider, or left to nobody. */
    ASSIGNED,

    /** RF-MAN-03: its block says the days. */
    BLOCKED,
    BLOCK_EXTENDED,
    UNBLOCKED,

    /** Decision 3A of the third PR of M14: the days could not be blocked, so they wait for reception. */
    BLOCK_REQUESTED,

    /** RF-TAR-07: a photo was added, or it replaced the one before. */
    PHOTO_ADDED,

    /** RF-LIM-05: its reason says why. */
    NOT_DONE,

    /** RF-LIM-02 with decision 7A of M15: reception put the cleaning first. */
    PRIORITIZED,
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
    /** Who the task went to when it was assigned: an employee, a provider or, with both null, nobody. */
    val assignedTo: String? = null,
    val providerName: String? = null,
    /** RF-MAN-03: the days blocked, extended, freed or asked for. */
    val block: BlockDays? = null,
    /** RF-LIM-05: why the cleaning was not done. */
    val notDoneReason: NotDoneReason? = null,
)

/** RF-TAR-02 and RF-MAN-04: who a task is given to. */
sealed interface TaskAssignee {
    data class Employee(val employeeId: String) : TaskAssignee
    data class Provider(val provider: TaskProvider) : TaskAssignee

    /** Free again, for anyone of the area to take. */
    data object Nobody : TaskAssignee
}

/** Who has [this] task now, to compare it with a new assignment. */
val RoomTask.assignee: TaskAssignee
    get() = when {
        provider != null -> TaskAssignee.Provider(provider)
        assignedTo != null -> TaskAssignee.Employee(assignedTo)
        else -> TaskAssignee.Nobody
    }

/**
 * A change of a task, with the event that explains it. Taking needs connection (RF-TAR-03); the
 * rest are saved on the device and sent when there is connection (RF-TAR-05).
 */
sealed interface TaskStep {
    val event: TaskEvent

    data class Take(override val event: TaskEvent) : TaskStep

    /**
     * [firstStart] keeps the time of the first start when a task given back is started again. A
     * cleaning moves its [room] to being cleaned (RF-LIM-03), also when it starts again after "no
     * molestar" (decision 8A of M15).
     */
    data class Start(override val event: TaskEvent, val firstStart: Boolean, val room: HousekeepingChange? = null, val retry: Boolean = false) : TaskStep

    /** Decision 5A: the note goes in the event and in the task. A cleaning leaves its [room] to clean. */
    data class Return(override val event: TaskEvent, val room: HousekeepingChange? = null) : TaskStep

    /**
     * RF-MAN-05: with a block, it is lifted in the same change, which then needs connection (decision
     * 6A of the third PR). Its photo, [photoId], starts counting the days until it expires (10A). A
     * cleaning has no [resolution] (decision 3A of the first PR of M15) and leaves its [room] clean.
     */
    data class Finish(
        override val event: TaskEvent,
        val resolution: TaskResolution?,
        val lift: BlockLift? = null,
        val photoId: String? = null,
        val room: HousekeepingChange? = null,
    ) : TaskStep

    /** RF-TAR-06: the reason goes in the event and in the task. With a block, it is lifted in the same change. */
    data class Cancel(
        override val event: TaskEvent,
        val lift: BlockLift? = null,
        val photoId: String? = null,
        val room: HousekeepingChange? = null,
    ) : TaskStep

    /** RF-LIM-05: the reason goes in the event and in the task. A cleaning already started leaves its [room] to clean. */
    data class NotDone(override val event: TaskEvent, val reason: NotDoneReason, val room: HousekeepingChange? = null) : TaskStep

    /** RF-LIM-02 with decision 7A of M15: the cleaning becomes urgent. */
    data class Prioritize(override val event: TaskEvent) : TaskStep

    /** RF-TAR-07: the new photo and the task change together; the one it replaces, [replacedPhotoId], is deleted. It works without connection (2A of the fourth PR). */
    data class AttachPhoto(override val event: TaskEvent, val photo: Photo, val replacedPhotoId: String? = null) : TaskStep

    /** RF-MAN-03: the block and its nights are created with the change of the task. It needs connection. */
    data class Block(override val event: TaskEvent, val block: RoomBlock) : TaskStep

    /** Decision 4A of the third PR of M14: the block holds the nights until [until] too. */
    data class ExtendBlock(override val event: TaskEvent, val block: RoomBlock, val until: CalendarDate) : TaskStep

    /** Decision 4A of the third PR of M14: the room is freed before the task ends. */
    data class Unblock(override val event: TaskEvent, val lift: BlockLift) : TaskStep

    /** Decision 3A of the third PR of M14: the days wait for reception. */
    data class RequestBlock(override val event: TaskEvent, val stay: Stay) : TaskStep

    /**
     * RF-TAR-02 with decision 2A of the second PR of M14: it needs connection, and leaves the task
     * pending in its new hands, keeping its first start.
     */
    data class Assign(override val event: TaskEvent, val assignee: TaskAssignee) : TaskStep
}

/** An event of the history with the names of who made it and, for an assignment, of who got it; null when unknown. */
data class TaskHistoryEntry(val event: TaskEvent, val byName: String?, val assignedName: String? = null)

/** Each change of a task, from the oldest. */
data class TaskHistory(val entries: List<TaskHistoryEntry>)

/** A task of the list, with the number of its room, the names of who has it and who reported it, its room and its block. */
data class TaskListing(
    val task: RoomTask,
    val roomNumber: Int?,
    val assignedToName: String?,
    val reportedByName: String? = null,
    val room: Room? = null,
    val block: RoomBlock? = null,
)

/** How the list groups the tasks for the person who looks at it (RF-TAR-01). */
enum class TaskGroup {
    MINE,
    UNASSIGNED,

    /** Only reception and the administrators see the tasks someone else has. */
    OTHERS,

    /** Decision 8A of M15: the cleanings left for "no molestar" whose hours already passed. */
    RETRY,
}

/** What the navigation warns about (RF-MAN-02), with decisions 4A and 7A of the second PR of M14. */
data class TaskAlerts(
    /** The urgent tasks the employee sees that nobody has started. */
    val urgentNotStarted: Int = 0,
    /** For maintenance, its pending tasks and the free ones; for reception and the administrators, the free ones to assign. */
    val needingAttention: Int = 0,
    /** The urgent one not started, when there is only one, so the strip names it and opens it. */
    val onlyUrgent: UrgentTask? = null,
)

/** The task the urgent strip names. [roomNumber] is null when its room is unknown. */
data class UrgentTask(val id: String, val roomNumber: Int?)

/** The open tasks someone already has, to give the next one to who is free (RF-TAR-02). */
data class TaskLoad(val inProgress: Int = 0, val pending: Int = 0) {
    val total: Int get() = inProgress + pending
}

/**
 * RF-TAR-01: the open tasks [user] sees, live, with the [settings] that say when each one is late.
 * [waiting] are the cleanings left today for "no molestar" (decision 8A of M15), and
 * [arrivalsToday] the rooms with a guest arriving today (RF-LIM-02).
 */
data class TaskBoard(
    val user: User? = null,
    val tasks: List<TaskListing> = emptyList(),
    val settings: HotelSettings = HotelSettings(),
    val waiting: List<TaskListing> = emptyList(),
    val arrivalsToday: Set<String> = emptySet(),
) {
    /**
     * RF-LIM-02 with decision 7A of M15: the urgent ones first, then the cleanings of rooms with an
     * arrival today, then by priority, by type (departures, deep, touch-ups and stayovers) and by age.
     */
    private val byListing: Comparator<TaskListing> = compareBy<TaskListing>(
        { it.task.priority != TaskPriority.URGENT },
        { !arrivesToday(it.task) },
        { it.task.priority.ordinal },
        { it.task.type.ordinal },
        { it.task.createdAt ?: Instant.DISTANT_FUTURE },
    )

    /**
     * The groups that have open tasks, each in the order of [byListing]. The employee's own tasks
     * put the ones in progress first, since those are being done now.
     */
    val groups: List<Pair<TaskGroup, List<TaskListing>>>
        get() {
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

    /** Decision 8A of M15: the cleanings left for "no molestar" that show again at [now]. */
    fun retryAt(now: Instant): List<TaskListing> =
        waiting.filter { listing -> listing.task.showsAgainAt(settings)?.let { it <= now } == true }.sortedWith(byListing)

    fun arrivesToday(task: RoomTask): Boolean = task.kind == TaskKind.CLEANING && task.roomId in arrivalsToday

    fun listingOf(taskId: String): TaskListing? = tasks.firstOrNull { it.task.id == taskId } ?: waiting.firstOrNull { it.task.id == taskId }

    /** Complete only for reception and the administrators, who see the tasks of everyone. */
    fun loadOf(employeeId: String): TaskLoad {
        val theirs = tasks.map { it.task }.filter { it.assignedTo == employeeId }
        return TaskLoad(inProgress = theirs.count { it.state == TaskState.IN_PROGRESS }, pending = theirs.count { it.state == TaskState.PENDING })
    }

    fun actionsOf(task: RoomTask): List<TaskAction> = user?.let(task::actionsFor).orEmpty()

    fun isLate(task: RoomTask, now: Instant): Boolean = task.isLate(now, settings)

    /** RF-MAN-02: what the urgent strip, the panel "Inicio" and the filter of the list count. */
    val urgentNotStarted: List<TaskListing> get() = tasks.filter { it.task.isUrgentNotStarted }.sortedWith(byListing)

    val alerts: TaskAlerts
        get() {
            val viewer = user ?: return TaskAlerts()
            val pending = tasks.map { it.task }.filter { it.state == TaskState.PENDING }
            val attention = pending.count { it.isFree || (!viewer.seesEveryTask && it.assignedTo == viewer.id) }
            val urgent = urgentNotStarted
            return TaskAlerts(
                urgentNotStarted = urgent.size,
                needingAttention = attention,
                onlyUrgent = urgent.singleOrNull()?.let { UrgentTask(it.task.id, it.roomNumber) },
            )
        }

    private fun groupOf(task: RoomTask): TaskGroup = when {
        task.isFree -> TaskGroup.UNASSIGNED
        task.assignedTo == user?.id -> TaskGroup.MINE
        else -> TaskGroup.OTHERS
    }
}
