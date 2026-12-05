package com.peakdevcol.project.hotelmanagement.domain.model

import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** RF-LIM-03: the housekeeping a step of a cleaning leaves its room in, and the day of a deep cleaning that ends. */
data class HousekeepingChange(val roomId: String, val housekeeping: Housekeeping, val deepCleanedOn: CalendarDate? = null)

/** Section 8: the fixed id of a task of the day, so the same one is never created twice (RF-LIM-01). */
fun dailyCleaningTaskId(roomId: String, date: CalendarDate, type: TaskType): String = "${roomId}_${date.isoText}_${type.name.lowercase()}"

/** Decision 6A of M15: one departure per room a stay leaves. */
fun departureTaskId(roomId: String, reservationId: String): String = "${roomId}_${reservationId}_departure"

/** Decision 7A of M14: one touch-up per maintenance. */
fun touchUpTaskId(maintenanceTaskId: String): String = "${maintenanceTaskId}_touch_up"

/** A new cleaning, pending, free for housekeeping to take, with normal priority (RF-LIM-02). */
fun cleaningTask(
    id: String,
    roomId: String,
    type: TaskType,
    createdBy: String,
    dueDate: CalendarDate? = null,
    reservationId: String? = null,
    sourceTaskId: String? = null,
) = RoomTask(
    id = id,
    roomId = roomId,
    type = type,
    priority = TaskPriority.NORMAL,
    category = null,
    description = "",
    state = TaskState.PENDING,
    createdBy = createdBy,
    dueDate = dueDate,
    reservationId = reservationId,
    sourceTaskId = sourceTaskId,
)

/** Decision 8A of M15: when a cleaning left for "no molestar" shows again. */
fun RoomTask.showsAgainAt(settings: HotelSettings): Instant? =
    notDoneAt?.takeIf { isWaitingToRetry }?.plus(settings.doNotDisturbHours.hours)

/** What the first device of the operational day creates, in the name of [createdBy]: its cleanings and the rooms that start counting for the deep one. */
data class DailyCleaning(val date: CalendarDate, val createdBy: String, val tasks: List<RoomTask>, val roomsStartingToCount: List<String>)

/**
 * RF-LIM-01 with decisions 4A and 5A of M15 and 2A of its first PR. A stayover for each occupied
 * room that does not leave today, and a deep cleaning for each free room without a guest tonight
 * whose days already passed. A room whose cleaning of that type is still open keeps it, so none is
 * duplicated; the rooms that never counted start today, so they do not all come due at once.
 */
fun dailyCleaningOf(
    today: CalendarDate,
    rooms: List<Room>,
    openTasks: List<RoomTask>,
    heldTonight: Set<String>,
    settings: HotelSettings,
    createdBy: String,
): DailyCleaning {
    val active = rooms.filter { it.active }
    val open = openTasks.filter { it.kind == TaskKind.CLEANING && it.isOpen }.map { it.roomId to it.type }.toSet()
    fun newTask(room: Room, type: TaskType) = cleaningTask(dailyCleaningTaskId(room.id, today, type), room.id, type, createdBy, dueDate = today)
    val stayovers = active
        .filter { settings.dailyStayover && it.occupancy == Occupancy.OCCUPIED && it.expectedCheckOutDate != today }
        .filter { (it.id to TaskType.STAYOVER) !in open }
        .map { newTask(it, TaskType.STAYOVER) }
    val deep = active
        .filter { room -> room.deepCleaningSince?.let { today >= it.plusDays(settings.deepCleaningEveryDays.toLong()) } == true }
        .filter { it.occupancy == Occupancy.VACANT && it.id !in heldTonight && (it.id to TaskType.DEEP) !in open }
        .map { newTask(it, TaskType.DEEP) }
    return DailyCleaning(today, createdBy, stayovers + deep, active.filter { it.deepCleaningSince == null }.map { it.id })
}

/**
 * RF-LIM-01 with decision 6A of M15 and 1A of its first PR: a stay that leaves a room gives it a
 * departure, and closes its open stayover as not done because the guest left.
 */
data class DepartureCleaning(val departure: RoomTask, val closedStayover: RoomTask?, val closingEvent: TaskEvent?)

fun departureCleaningOf(roomId: String, reservationId: String, openTasks: List<RoomTask>, by: String): DepartureCleaning {
    val stayover = openTasks.firstOrNull { it.roomId == roomId && it.type == TaskType.STAYOVER && it.isOpen }
    return DepartureCleaning(
        departure = cleaningTask(departureTaskId(roomId, reservationId), roomId, TaskType.DEPARTURE, by, reservationId = reservationId),
        closedStayover = stayover,
        closingEvent = stayover?.let { TaskEvent(id = newId(), type = TaskEventType.NOT_DONE, by = by, notDoneReason = NotDoneReason.GUEST_LEFT) },
    )
}
