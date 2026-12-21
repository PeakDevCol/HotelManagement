package com.peakdevcol.project.hotelmanagement.domain.model

/**
 * Decision 9A of M15 with item 1 of the review of 2026-12-21: a free room marked by hand. Left to
 * be cleaned, it gets a departure cleaning in the same write, unless one is already open; marked
 * clean, its pending cleanings are cancelled in that write, so the history says why.
 */
data class HousekeepingMark(
    val roomId: String,
    val housekeeping: Housekeeping,
    val markedBy: String,
    val newCleaning: RoomTask? = null,
    val cancelledCleanings: List<CancelledCleaning> = emptyList(),
)

/** A pending cleaning cancelled by a mark, with the event of its history. */
data class CancelledCleaning(val task: RoomTask, val event: TaskEvent)

/** The reason a pending cleaning is cancelled with when an administrator marks its room clean. */
const val MARKED_CLEAN_BY_HAND_REASON = "Marcada limpia a mano"

/** The cleaning of a room left to be cleaned by hand: [markId] makes each mark give its own. */
fun manualCleaningTaskId(roomId: String, markId: String): String = "${roomId}_${markId}_manual"

/** A departure cleaning with no stay behind it comes from a mark by hand. */
val RoomTask.isMarkedByHand: Boolean get() = type == TaskType.DEPARTURE && reservationId == null

/** The pending cleanings that marking the room clean cancels. One in progress keeps the room "En limpieza". */
fun List<RoomTask>.pendingCleanings(): List<RoomTask> = filter { it.kind == TaskKind.CLEANING && it.state == TaskState.PENDING }

/** [openCleanings] are the open cleanings of the room, as the server or the device has them. */
fun housekeepingMarkOf(
    room: Room,
    housekeeping: Housekeeping,
    markedBy: String,
    openCleanings: List<RoomTask>,
    templates: ChecklistTemplates,
): HousekeepingMark {
    val mark = HousekeepingMark(room.id, housekeeping, markedBy)
    return when (housekeeping) {
        Housekeeping.DIRTY -> if (openCleanings.any { it.kind == TaskKind.CLEANING && it.isOpen }) mark else mark.copy(
            newCleaning = cleaningTask(
                manualCleaningTaskId(room.id, newId()),
                room.id,
                TaskType.DEPARTURE,
                markedBy,
                checklist = templates.forNewTask(TaskType.DEPARTURE),
            ),
        )
        Housekeeping.CLEAN -> mark.copy(
            cancelledCleanings = openCleanings.pendingCleanings().map { task ->
                CancelledCleaning(task, TaskEvent(id = newId(), type = TaskEventType.CANCELLED, by = markedBy, note = MARKED_CLEAN_BY_HAND_REASON))
            },
        )
        Housekeeping.CLEANING -> mark
    }
}
