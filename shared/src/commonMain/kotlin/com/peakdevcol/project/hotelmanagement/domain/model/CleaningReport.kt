package com.peakdevcol.project.hotelmanagement.domain.model

import kotlin.math.roundToInt
import kotlin.time.Instant

/** RF-TAR-09 for cleaning with decision 3A of the fourth PR of M15: the kinds, in the order they show. */
val CLEANING_REPORT_TYPES = listOf(TaskType.DEPARTURE, TaskType.STAYOVER, TaskType.DEEP, TaskType.TOUCH_UP)

/**
 * A cleaning still open at the end of the month was created at most this many days before it, so the
 * report reads from then (RNF-12). One created earlier and finished in the month is left out.
 */
const val CLEANING_REPORT_CARRY_OVER_DAYS = 7

/** Decision 3A: how a kind of cleaning went in the month; [averageMinutes] is null without one to measure. */
data class CleaningTypeSummary(
    val type: TaskType,
    val done: Int,
    val notDone: Int,
    val cancelled: Int,
    val averageMinutes: Int?,
)

/** Decision 3A: what one person finished in the month, by kind, and what was left not done. */
data class CleanerSummary(
    val userId: String,
    val name: String?,
    val doneByType: Map<TaskType, Int>,
    val notDone: Int,
    val averageMinutes: Int?,
) {
    val done: Int get() = doneByType.values.sum()
}

/** A cleaning that was not finished when a day closed, and how it ended afterwards once it has. */
data class PendingCleaning(val roomNumber: Int?, val type: TaskType, val endedLater: EndedCleaning? = null)

/** How a cleaning stopped being pending, and on which operational day. */
data class EndedCleaning(val outcome: CleaningOutcome, val on: CalendarDate)

enum class CleaningOutcome { DONE, NOT_DONE, DO_NOT_DISTURB, CANCELLED }

/** Decision 5A: the cleanings not finished at the close of [day]; today counts until [CleaningReport.readAt]. */
data class PendingAtClose(val day: CalendarDate, val cleanings: List<PendingCleaning>, val isToday: Boolean) {
    val count: Int get() = cleanings.size
}

/** RF-TAR-09 for cleaning with decisions 2A to 5A of the fourth PR of M15. */
data class CleaningReport(
    val month: ReportMonth,
    val byPerson: List<CleanerSummary>,
    val byType: List<CleaningTypeSummary>,
    /** From the newest day. */
    val pendingByDay: List<PendingAtClose>,
    val averageMinutes: Int?,
    val measured: Int,
    val readAt: Instant,
) {
    val done: Int get() = byType.sumOf { it.done }

    val notDone: Int get() = byType.sumOf { it.notDone }

    private val closedDays: List<PendingAtClose> get() = pendingByDay.filterNot { it.isToday }

    /** Null while no day of the month has closed yet. */
    val averagePendingAtClose: Int? get() = closedDays.takeIf { it.isNotEmpty() }?.let { days -> (days.sumOf { it.count }.toDouble() / days.size).roundToInt() }

    val mostPendingAtClose: Int get() = closedDays.maxOfOrNull { it.count } ?: 0
}

/** What the report of a month is made of: the cleanings it reaches, read only for that month (RNF-12). */
data class CleaningReportData(
    val cleanings: List<RoomTask>,
    val rooms: List<Room>,
    val names: Map<String, String>,
)

/** RF-TAR-09 for cleaning with decisions 2A to 5A of the fourth PR of M15. */
fun cleaningReport(month: ReportMonth, data: CleaningReportData, settings: HotelSettings, now: Instant): CleaningReport {
    val dayStart = settings.operationalDayStartMinutes
    val monthStart = startOfOperationalDay(month.firstDay, dayStart)
    val monthEnd = startOfOperationalDay(month.endDay, dayStart)
    fun Instant?.inMonth() = this != null && this >= monthStart && this < monthEnd
    val cleanings = data.cleanings.filter { it.kind == TaskKind.CLEANING }
    val done = cleanings.filter { it.state == TaskState.DONE && it.finishedAt.inMonth() }
    val notDone = cleanings.filter { it.state == TaskState.NOT_DONE && it.notDoneAt.inMonth() }
    val cancelled = cleanings.filter { it.state == TaskState.CANCELLED && (it.cancelledAt ?: it.createdAt).inMonth() }
    val durations = done.mapNotNull { task -> task.cleaningMinutes()?.let { task to it } }
    return CleaningReport(
        month = month,
        byPerson = byPerson(done, notDone, durations, data.names),
        byType = CLEANING_REPORT_TYPES.map { type ->
            CleaningTypeSummary(
                type = type,
                done = done.count { it.type == type },
                notDone = notDone.count { it.type == type },
                cancelled = cancelled.count { it.type == type },
                averageMinutes = durations.filter { it.first.type == type }.averageMinutes(),
            )
        },
        pendingByDay = pendingByDay(month, cleanings, data.rooms, dayStart, now),
        averageMinutes = durations.averageMinutes(),
        measured = durations.size,
        readAt = now,
    )
}

/** Decision 4A: from its start, or from when it was started again after "no molestar", to its end. */
private fun RoomTask.cleaningMinutes(): Long? {
    val begin = restartedAt ?: startedAt ?: return null
    val end = finishedAt ?: return null
    return (end - begin).inWholeMinutes.takeIf { it >= 0 }
}

private fun List<Pair<RoomTask, Long>>.averageMinutes(): Int? = takeIf { it.isNotEmpty() }?.map { it.second }?.average()?.roundToInt()

// Decision 3A: each cleaning counts for who had it. The check-out closes a stayover for the guest
// who left, which is nobody's doing, so it counts only by kind.
private fun byPerson(
    done: List<RoomTask>,
    notDone: List<RoomTask>,
    durations: List<Pair<RoomTask, Long>>,
    names: Map<String, String>,
): List<CleanerSummary> {
    val notDoneByPerson = notDone.filter { it.notDoneReason != NotDoneReason.GUEST_LEFT }
    val people = (done + notDoneByPerson).mapNotNull { it.assignedTo }.distinct()
    return people.map { userId ->
        val finished = done.filter { it.assignedTo == userId }
        CleanerSummary(
            userId = userId,
            name = names[userId],
            doneByType = CLEANING_REPORT_TYPES.associateWith { type -> finished.count { it.type == type } }.filterValues { it > 0 },
            notDone = notDoneByPerson.count { it.assignedTo == userId },
            averageMinutes = durations.filter { it.first.assignedTo == userId }.averageMinutes(),
        )
    }.sortedWith(compareByDescending<CleanerSummary> { it.done }.thenBy { it.name ?: "" })
}

// Decision 5A: one row a day, from the first of the month until today, with the cleanings that
// existed and were not finished when the day closed, also the ones that came from days before.
private fun pendingByDay(month: ReportMonth, cleanings: List<RoomTask>, rooms: List<Room>, dayStart: Int, now: Instant): List<PendingAtClose> {
    val today = operationalDateOf(now, dayStart)
    if (month.firstDay > today) return emptyList()
    val numbers = rooms.associate { it.id to it.number }
    val lastDay = minOf(month.endDay.plusDays(-1), today)
    return generateSequence(month.firstDay) { it.plusDays(1) }
        .takeWhile { it <= lastDay }
        .map { day ->
            val isToday = day == today
            val close = if (isToday) now else startOfOperationalDay(day.plusDays(1), dayStart)
            val pending = cleanings
                .filter { it.isPendingAt(close, dayStart) }
                .map { PendingCleaning(numbers[it.roomId], it.type, it.ending(dayStart)) }
                .sortedWith(compareBy<PendingCleaning> { it.roomNumber ?: Int.MAX_VALUE }.thenBy { CLEANING_REPORT_TYPES.indexOf(it.type) })
            PendingAtClose(day, pending, isToday)
        }
        .toList()
        .asReversed()
}

private fun RoomTask.isPendingAt(close: Instant, dayStart: Int): Boolean {
    val created = createdAt ?: return false
    if (created >= close) return false
    val closedAt = closedAt(dayStart) ?: return true
    return closedAt >= close
}

// Decision of 2026-12-25: a closed day keeps what was left at its close, so each one says how it
// ended afterwards; otherwise a cleaning done the next morning looks still pending.
private fun RoomTask.ending(dayStart: Int): EndedCleaning? {
    val (outcome, at) = when (state) {
        TaskState.PENDING, TaskState.IN_PROGRESS -> return null
        TaskState.DONE -> CleaningOutcome.DONE to finishedAt
        TaskState.NOT_DONE -> (if (notDoneReason == NotDoneReason.DO_NOT_DISTURB) CleaningOutcome.DO_NOT_DISTURB else CleaningOutcome.NOT_DONE) to notDoneAt
        TaskState.CANCELLED -> CleaningOutcome.CANCELLED to (cancelledAt ?: createdAt)
    }
    return at?.let { EndedCleaning(outcome, operationalDateOf(it, dayStart)) }
}

/**
 * When it stopped being pending, or null while it still is. A cleaning left for "no molestar" waits
 * to be started again until its day ends (decision 8A of M15); the guest refusing or leaving closes it.
 */
private fun RoomTask.closedAt(dayStart: Int): Instant? = when (state) {
    TaskState.PENDING, TaskState.IN_PROGRESS -> null
    TaskState.DONE -> finishedAt
    TaskState.CANCELLED -> cancelledAt ?: createdAt
    TaskState.NOT_DONE -> notDoneAt?.let { at ->
        if (notDoneReason == NotDoneReason.DO_NOT_DISTURB) startOfOperationalDay(operationalDateOf(at, dayStart).plusDays(1), dayStart) else at
    }
}
