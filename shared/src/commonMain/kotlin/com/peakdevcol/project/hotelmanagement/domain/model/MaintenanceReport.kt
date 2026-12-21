package com.peakdevcol.project.hotelmanagement.domain.model

import kotlin.math.roundToInt
import kotlin.time.Instant

/** A month of the year, for the reports of maintenance (decision 4A of the fifth PR of M14). */
data class ReportMonth(val year: Int, val month: Int) : Comparable<ReportMonth> {
    val firstDay: CalendarDate get() = CalendarDate(year, month, 1)
    val endDay: CalendarDate get() = firstDay.lastDayOfMonth.plusDays(1)

    fun previous(): ReportMonth = if (month == 1) ReportMonth(year - 1, 12) else ReportMonth(year, month - 1)

    fun next(): ReportMonth = if (month == 12) ReportMonth(year + 1, 1) else ReportMonth(year, month + 1)

    override fun compareTo(other: ReportMonth): Int = compareValuesBy(this, other, { it.year }, { it.month })

    companion object {
        fun of(day: CalendarDate) = ReportMonth(day.year, day.month)
    }
}

/** The open tasks of a priority now: how many and since when the oldest one waits. */
data class OpenTasksOfPriority(val priority: TaskPriority, val count: Int, val oldestReportedAt: Instant?)

/** How many nights a room was blocked in the month (RF-MAN-03). */
data class BlockedNights(val roomNumber: Int?, val nights: Int)

/** What maintenance cost in a month, and how many tasks it finished. */
data class MonthCost(val month: ReportMonth, val cost: Long, val finishedTasks: Int)

/**
 * RF-TAR-09 for maintenance, with decision 4A of the fifth PR of M14: the open tasks now, and for
 * [month] the share that started in time, the nights blocked by room and the costs of the month and
 * the five before.
 */
data class MaintenanceReport(
    val month: ReportMonth,
    val openByPriority: List<OpenTasksOfPriority>,
    /** Null when no task of the month had a deadline that already passed. */
    val startedOnTimePercent: Int?,
    val startedOnTime: Int,
    val startedLate: Int,
    val blockedNights: List<BlockedNights>,
    val costs: List<MonthCost>,
    /** When it was read: the open tasks are as they were then. */
    val readAt: Instant,
) {
    val openCount: Int get() = openByPriority.sumOf { it.count }

    val monthCost: Long get() = costs.lastOrNull()?.cost ?: 0
}

/** RF-TAR-08: a task of the history of a room, with the names of who reported it and who had it. */
data class RoomHistoryEntry(val task: RoomTask, val reportedByName: String?, val assignedToName: String?)

/** A page of the history, from the newest; [hasMore] when older tasks remain. */
data class RoomHistoryPage(val entries: List<RoomHistoryEntry>, val hasMore: Boolean)

/** RF-TAR-08 with decision 5A of the fifth PR of M14. */
const val ROOM_HISTORY_PAGE_SIZE = 20

/** Decision 4A of the fifth PR of M14: the month of the report and the five before it. */
const val COST_MONTHS = 6

/** The first of the months whose costs the report of [month] shows. */
fun ReportMonth.firstCostMonth(): ReportMonth = (1 until COST_MONTHS).fold(this) { month, _ -> month.previous() }

/** What the report of a month is made of, read only for that month (RNF-12). */
data class MaintenanceReportData(
    val openTasks: List<RoomTask>,
    val createdInMonth: List<RoomTask>,
    val finishedInCostMonths: List<RoomTask>,
    val blocks: List<RoomBlock>,
    val rooms: List<Room>,
)

/** RF-TAR-09 for maintenance. Late or on time is judged with the target times of today (section 6.13). */
fun maintenanceReport(month: ReportMonth, data: MaintenanceReportData, settings: HotelSettings, now: Instant): MaintenanceReport {
    val judged = data.createdInMonth.mapNotNull { it.startedInTime(settings, now) }
    val onTime = judged.count { it }
    return MaintenanceReport(
        month = month,
        openByPriority = openByPriority(data.openTasks),
        startedOnTimePercent = if (judged.isEmpty()) null else (onTime * 100.0 / judged.size).roundToInt(),
        startedOnTime = onTime,
        startedLate = judged.size - onTime,
        blockedNights = blockedNights(month, data.blocks, data.rooms),
        costs = costs(month, data.finishedInCostMonths, settings.operationalDayStartMinutes),
        readAt = now,
    )
}

private fun openByPriority(openTasks: List<RoomTask>): List<OpenTasksOfPriority> =
    TaskPriority.entries.map { priority ->
        val tasks = openTasks.filter { it.isOpen && it.priority == priority }
        OpenTasksOfPriority(priority, tasks.size, tasks.mapNotNull { it.createdAt }.minOrNull())
    }

/**
 * Section 6.13: true when it started before its deadline, false when it started after it or the
 * deadline passed without starting, and null when it has no deadline, was cancelled or still has time.
 */
private fun RoomTask.startedInTime(settings: HotelSettings, now: Instant): Boolean? {
    if (state == TaskState.CANCELLED) return null
    val deadline = startDeadline(settings) ?: return null
    val started = startedAt
    return when {
        started != null -> started <= deadline
        now > deadline -> false
        else -> null
    }
}

// The nights of each block inside the month. A lifted block ends the day it was lifted (RF-MAN-03).
private fun blockedNights(month: ReportMonth, blocks: List<RoomBlock>, rooms: List<Room>): List<BlockedNights> {
    val numbers = rooms.associate { it.id to it.number }
    return blocks
        .groupBy { it.roomId }
        .map { (roomId, ofRoom) -> BlockedNights(numbers[roomId], ofRoom.sumOf { it.nightsIn(month) }) }
        .filter { it.nights > 0 }
        .sortedWith(compareByDescending<BlockedNights> { it.nights }.thenBy { it.roomNumber ?: Int.MAX_VALUE })
}

private fun RoomBlock.nightsIn(month: ReportMonth): Int {
    val first = maxOf(days.from, month.firstDay)
    val end = days.until?.let { minOf(it, month.endDay) } ?: month.endDay
    return (end.epochDay - first.epochDay).toInt().coerceAtLeast(0)
}

private fun costs(month: ReportMonth, finished: List<RoomTask>, dayStartMinutes: Int): List<MonthCost> {
    val byMonth = finished
        .filter { it.state == TaskState.DONE }
        .mapNotNull { task -> task.finishedAt?.let { ReportMonth.of(operationalDateOf(it, dayStartMinutes)) to task } }
        .groupBy({ it.first }, { it.second })
    return generateSequence(month.firstCostMonth()) { it.next() }.take(COST_MONTHS).map { costMonth ->
        val tasks = byMonth[costMonth].orEmpty()
        MonthCost(costMonth, tasks.sumOf { it.resolution?.cost ?: 0L }, tasks.size)
    }.toList()
}
