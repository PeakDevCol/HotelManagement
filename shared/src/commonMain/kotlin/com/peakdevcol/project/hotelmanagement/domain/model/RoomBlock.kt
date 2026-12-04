package com.peakdevcol.project.hotelmanagement.domain.model

import kotlin.time.Instant

/** Decision 1A of the third PR of M14: a block holds from 1 to 30 nights, like a reservation. */
const val MAX_BLOCK_NIGHTS = 30

/**
 * RF-MAN-03: a room in maintenance, stored at `RoomBlocks/{id}`. Like a reservation, [stay] goes
 * from its first night to the morning the room is free again, and its nights are held in
 * `RoomNights`, so nobody reserves them. Lifting it frees the nights from that day on and ends
 * [stay] there, so the nights already gone stay in the calendar.
 */
data class RoomBlock(
    val id: String,
    val roomId: String,
    val stay: Stay,
    /** What is being repaired, from the task: the calendar and the board say it. */
    val reason: String,
    val taskId: String,
    val createdBy: String,
    val createdAt: Instant? = null,
    val active: Boolean = true,
) {
    fun holdsNight(date: CalendarDate): Boolean = date >= stay.checkIn && date < stay.checkOut

    val roomNights: List<RoomNight>
        get() = stay.nights.map { night -> RoomNight(roomId = roomId, date = night, blockId = id) }

    /** The nights that lifting it on [today] frees: from today, or all of them if it has not started. */
    fun liftedOn(today: CalendarDate): BlockLift = BlockLift(this, from = maxOf(today, stay.checkIn))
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

/** Whether [stay] has from 1 to 30 nights and starts [today] or later. */
fun isValidBlockStay(stay: Stay, today: CalendarDate): Boolean =
    stay.nightCount in 1..MAX_BLOCK_NIGHTS && stay.checkIn >= today
