package com.peakdevcol.project.hotelmanagement.domain.model

import kotlin.time.Instant

/** RF-MAN-06: which rooms a plan covers. */
sealed interface PlanScope {
    data object AllRooms : PlanScope
    data class OfType(val roomTypeId: String) : PlanScope
    data class SomeRooms(val roomIds: Set<String>) : PlanScope
}

/**
 * RF-MAN-06: preventive maintenance that an administrator defines, stored at
 * `MaintenancePlans/{id}`. With decision 2A of the fifth PR of M14 it follows a fixed calendar:
 * from [startDate], every [everyDays] days.
 */
data class MaintenancePlan(
    val id: String,
    val title: String,
    val scope: PlanScope,
    val everyDays: Int,
    val startDate: CalendarDate,
    /** A plan is deactivated, never deleted: its tasks keep pointing to it. */
    val active: Boolean = true,
    /** The last day it was due whose tasks were already created, so no other device creates them again. */
    val createdThrough: CalendarDate? = null,
    val updatedBy: String? = null,
    val updatedAt: Instant? = null,
)

const val MAX_PLAN_TITLE_LENGTH = 200
val PLAN_EVERY_DAYS_RANGE = 1..365

/** Decision 3A of the fifth PR of M14: how far ahead the detail of a preventive task looks for free days. */
const val FREE_DAYS_AHEAD = 14

/** The last day the plan was due, today included, or null while it has not started. */
fun MaintenancePlan.latestDueDate(today: CalendarDate): CalendarDate? {
    if (today < startDate) return null
    val cycles = (today.epochDay - startDate.epochDay) / everyDays
    return startDate.plusDays(cycles * everyDays)
}

/** The next day the plan is due, today included. */
fun MaintenancePlan.nextDueDate(today: CalendarDate): CalendarDate {
    val latest = latestDueDate(today) ?: return startDate
    return if (latest == today) today else latest.plusDays(everyDays.toLong())
}

/** Decision 3A of the fifth PR of M14: the tasks of the last day it was due are still to be created. */
fun MaintenancePlan.pendingDueDate(today: CalendarDate): CalendarDate? {
    if (!active) return null
    val latest = latestDueDate(today) ?: return null
    return latest.takeIf { createdThrough == null || it > createdThrough }
}

/** The active rooms the plan covers. */
fun MaintenancePlan.covers(room: Room): Boolean = room.active && when (scope) {
    PlanScope.AllRooms -> true
    is PlanScope.OfType -> room.roomTypeId == scope.roomTypeId
    is PlanScope.SomeRooms -> room.id in scope.roomIds
}

/**
 * Section 7: the device that creates the tasks of a plan gives them a fixed id, so the same task is
 * never created twice. Like the automatic tasks (section 8), it starts with the room and the day.
 */
fun preventiveTaskId(roomId: String, dueDate: CalendarDate, planId: String): String = "${roomId}_${dueDate.isoText}_$planId"

/**
 * RF-MAN-06 with decision 2A of the fifth PR of M14: a pending task of normal priority for each
 * room of the plan, except the rooms whose task of the plan is still open, so it is not duplicated.
 */
fun MaintenancePlan.tasksDueOn(dueDate: CalendarDate, rooms: List<Room>, openTasks: List<RoomTask>, createdBy: String): List<RoomTask> {
    val roomsWithOpenTask = openTasks.filter { it.planId == id && it.isOpen }.map { it.roomId }.toSet()
    return rooms.filter { covers(it) && it.id !in roomsWithOpenTask }.map { room ->
        RoomTask(
            id = preventiveTaskId(room.id, dueDate, id),
            roomId = room.id,
            type = TaskType.PREVENTIVE,
            priority = TaskPriority.NORMAL,
            category = null,
            description = title,
            state = TaskState.PENDING,
            createdBy = createdBy,
            planId = id,
            dueDate = dueDate,
        )
    }
}

/**
 * Decision 3A of the fifth PR of M14: the days from [today] whose night has no reservation nor
 * block in the room, to do the preventive maintenance on one of them.
 */
fun freeDays(today: CalendarDate, heldNights: List<RoomNight>, days: Int = FREE_DAYS_AHEAD): List<CalendarDate> {
    val held = heldNights.map { it.date }.toSet()
    return (0 until days).map { today.plusDays(it.toLong()) }.filter { it !in held }
}

/** What the administrator sees of the plans, with the rooms and their types to choose from. */
data class PlanBoard(
    val plans: List<MaintenancePlan> = emptyList(),
    val rooms: List<Room> = emptyList(),
    val roomTypes: List<RoomType> = emptyList(),
    val today: CalendarDate? = null,
) {
    fun roomCount(plan: MaintenancePlan): Int = rooms.count(plan::covers)
}

/** Why a plan was not saved. */
sealed class PlanError(message: String) : Exception(message) {
    data object BlankTitle : PlanError("The plan needs to say what to do")
    data object InvalidEveryDays : PlanError("Every 1 to 365 days")
    data object NoRooms : PlanError("The plan needs a type or at least one room")
    data object InvalidStart : PlanError("A plan starts today or later")
    data object NoSession : PlanError("There is no session")
    data object Unknown : PlanError("Unknown error")
}
