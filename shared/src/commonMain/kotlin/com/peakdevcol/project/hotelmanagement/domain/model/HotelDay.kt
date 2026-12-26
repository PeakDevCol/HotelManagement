package com.peakdevcol.project.hotelmanagement.domain.model

import com.peakdevcol.project.hotelmanagement.domain.usecase.WorkingEntry
import kotlin.time.Instant

/**
 * RF-EMP-08 with decision 2A of 2026-12-10: what the panel "Inicio" listens to, the same that the
 * board, the reservations of today, the tasks, attendance and the cash already read.
 */
data class HotelDaySources(
    val board: RoomBoard,
    val reservations: TodayReservations,
    val tasks: TaskBoard,
    val working: List<WorkingEntry>,
    val pendingCollection: PendingCollection,
)

/** RF-EMP-08: the day of the hotel in figures. Each one opens the section where it is dealt with. */
data class HotelDay(
    /** The active rooms by their state on the board, a block of tonight counting as maintenance. */
    val roomsByStatus: Map<RoomStatus, Int>,
    /** The reservations of today that have not checked in yet. */
    val arrivalsPending: Int,
    /** The guests that leave today, or should have left, and have not checked out yet. */
    val departuresPending: Int,
    /** The same tasks as the strip above the other screens (RF-MAN-02), so both say the same. */
    val urgentNotStarted: List<TaskListing>,
    val lateTasks: Int,
    val unassignedTasks: Int,
    val workingNow: Int,
    /** RF-ASI-06: entries without exit for longer than the parameter, which wait for the administrator. */
    val forgottenExits: Int,
    val pendingCollection: PendingCollection,
) {
    val urgentTasks: Int get() = urgentNotStarted.size

    /** The rooms nobody can sleep in until someone cleans or repairs them. */
    val roomsNeedingWork: Int get() = ROOM_STATUSES_NEEDING_WORK.sumOf { roomsByStatus[it] ?: 0 }
}

private val ROOM_STATUSES_NEEDING_WORK = listOf(RoomStatus.DIRTY, RoomStatus.CLEANING, RoomStatus.MAINTENANCE)

fun HotelDaySources.at(now: Instant): HotelDay {
    val openTasks = tasks.tasks.map { it.task }
    return HotelDay(
        roomsByStatus = board.rooms.groupingBy { it.status }.eachCount(),
        arrivalsPending = reservations.arrivals.size,
        departuresPending = reservations.departures.size,
        urgentNotStarted = tasks.urgentNotStarted,
        lateTasks = openTasks.count { tasks.isLate(it, now) },
        unassignedTasks = openTasks.count { it.state == TaskState.PENDING && it.isFree },
        workingNow = working.count { !it.entry.isForgotten(now) },
        forgottenExits = working.count { it.entry.isForgotten(now) },
        pendingCollection = pendingCollection,
    )
}

/** What came in, summed by the server without reading each payment (V4 and V8). */
data class PaymentTotals(val count: Int = 0, val amount: Long = 0, val tips: Long = 0) {
    /** Like the balance (RF-BAL-07): the sales, taxes included, and the tips. */
    val received: Long get() = amount + tips
}

/**
 * RF-BAL-06 on the panel: the last closing and the payments it still has to count. [fromBeforeToday]
 * says some of them were received before the operational day began, so a day was left without closing.
 */
data class CashStatus(
    val lastClosingAt: Instant? = null,
    val unclosedPayments: Int = 0,
    val fromBeforeToday: Boolean = false,
)

/** RF-EMP-08: the money of the panel, read once each time it opens. */
data class DayMoney(val today: PaymentTotals, val cash: CashStatus)
