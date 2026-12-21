package com.peakdevcol.project.hotelmanagement.domain.model

import kotlin.time.Instant

/** Decision 1A of the third PR of M14: a block holds from 1 to 30 nights, like a reservation. */
const val MAX_BLOCK_NIGHTS = 30

/**
 * The days of a block: from its first night to the morning the room is free again, [until]. Item 8
 * of the review of 2026-12-21: a block with no end date has a null [until], and holds every night
 * from [from] until it is lifted.
 */
data class BlockDays(val from: CalendarDate, val until: CalendarDate?) {
    val isOpenEnded: Boolean get() = until == null

    /** The nights of a block with an end date, like a reservation. */
    val stay: Stay? get() = until?.let { Stay(from, it) }

    fun holdsNight(date: CalendarDate): Boolean = date >= from && (until == null || date < until)
}

fun Stay.toBlockDays(): BlockDays = BlockDays(checkIn, checkOut)

/**
 * RF-MAN-03: a room in maintenance, stored at `RoomBlocks/{id}`. A block with an end date holds
 * its nights in `RoomNights`, so nobody reserves them. One with no end date holds none: its room
 * says from which day it is blocked, and the rules refuse every night from then on (item 8 of the
 * review of 2026-12-21). Lifting it frees the nights from that day on and ends it there, so the
 * nights already gone stay in the calendar.
 */
data class RoomBlock(
    val id: String,
    val roomId: String,
    val days: BlockDays,
    /** What is being repaired, from the task: the calendar and the board say it. */
    val reason: String,
    val taskId: String,
    val createdBy: String,
    val createdAt: Instant? = null,
    val active: Boolean = true,
) {
    constructor(
        id: String,
        roomId: String,
        stay: Stay,
        reason: String,
        taskId: String,
        createdBy: String,
        createdAt: Instant? = null,
        active: Boolean = true,
    ) : this(id, roomId, stay.toBlockDays(), reason, taskId, createdBy, createdAt, active)

    val isOpenEnded: Boolean get() = days.isOpenEnded

    fun holdsNight(date: CalendarDate): Boolean = days.holdsNight(date)

    val roomNights: List<RoomNight>
        get() = days.stay?.nights.orEmpty().map { night -> RoomNight(roomId = roomId, date = night, blockId = id) }

    /** The nights that lifting it on [today] frees: from today, or all of them if it has not started. */
    fun liftedOn(today: CalendarDate): BlockLift = BlockLift(this, from = maxOf(today, days.from))
}

/** A block lifted: its nights from [from] on are freed, and it ends that morning. */
data class BlockLift(val block: RoomBlock, val from: CalendarDate) {
    val freedNights: List<RoomNight> get() = block.roomNights.filter { it.date >= from }
}

/**
 * Decision 3A of the third PR of M14: a night that could not be blocked, held by a reservation or
 * another block. [guestName] only for reception and the administrators (RNF-14).
 */
data class TakenNight(val date: CalendarDate, val byBlock: Boolean, val guestName: String? = null)

/** Whether [days] start [today] or later, and have from 1 to 30 nights when they have an end. */
fun isValidBlockDays(days: BlockDays, today: CalendarDate): Boolean =
    days.from >= today && (days.stay?.nightCount ?: 1) in 1..MAX_BLOCK_NIGHTS
