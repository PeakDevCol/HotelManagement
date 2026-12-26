package com.peakdevcol.project.hotelmanagement.domain.model

/** RF-RES-04: how many days the calendar shows. */
enum class OccupancySpan {
    /** Beside the panel of the day, where two weeks do not fit. */
    WEEK,
    TWO_WEEKS,

    /** The whole calendar month. */
    MONTH,
}

/** The days the calendar shows, from [firstDay] to [lastDay]. */
data class OccupancyPeriod(val span: OccupancySpan, val firstDay: CalendarDate) {
    val lastDay: CalendarDate
        get() = when (span) {
            OccupancySpan.WEEK -> firstDay.plusDays(WEEK_DAYS - 1L)
            OccupancySpan.TWO_WEEKS -> firstDay.plusDays(TWO_WEEKS_DAYS - 1L)
            OccupancySpan.MONTH -> firstDay.lastDayOfMonth
        }

    val days: List<CalendarDate> get() = (0..(lastDay.epochDay - firstDay.epochDay)).map { firstDay.plusDays(it) }

    fun previous(): OccupancyPeriod = when (span) {
        OccupancySpan.WEEK -> copy(firstDay = firstDay.plusDays(-WEEK_DAYS.toLong()))
        OccupancySpan.TWO_WEEKS -> copy(firstDay = firstDay.plusDays(-TWO_WEEKS_DAYS.toLong()))
        OccupancySpan.MONTH -> copy(firstDay = firstDay.plusDays(-1).firstDayOfMonth)
    }

    fun next(): OccupancyPeriod = copy(firstDay = lastDay.plusDays(1))

    /** Whether every day of [other] is in this one. */
    operator fun contains(other: OccupancyPeriod): Boolean = other.firstDay >= firstDay && other.lastDay <= lastDay

    /** The same moment seen in another span: the month of the first day, or the weeks from today if it is in sight. */
    fun inSpan(newSpan: OccupancySpan, today: CalendarDate): OccupancyPeriod = when (newSpan) {
        span -> this
        OccupancySpan.MONTH -> OccupancyPeriod(OccupancySpan.MONTH, firstDay.firstDayOfMonth)
        OccupancySpan.WEEK, OccupancySpan.TWO_WEEKS -> OccupancyPeriod(newSpan, if (today in firstDay..lastDay) today else firstDay)
    }

    /**
     * RNF-12: the days to read so this period shows, given the ones already [read]. The two weeks
     * from [today] come first, since their reservations are already listened to; then the days
     * read, and a week brings the next one with it, so widening the calendar reads nothing.
     */
    fun toRead(read: OccupancyPeriod?, today: CalendarDate): OccupancyPeriod {
        val fromToday = from(today)
        return when {
            this in fromToday -> fromToday
            read != null && this in read -> read
            span == OccupancySpan.WEEK -> copy(span = OccupancySpan.TWO_WEEKS)
            else -> this
        }
    }

    /** The weeks in [newSpan] when the calendar gets wider or narrower: a week widens to the two weeks [read] with it. */
    fun resizedTo(newSpan: OccupancySpan, read: OccupancyPeriod?, today: CalendarDate): OccupancyPeriod = when {
        span == OccupancySpan.MONTH || newSpan == span -> this
        newSpan == OccupancySpan.TWO_WEEKS && read?.span == OccupancySpan.TWO_WEEKS && this in read -> read
        else -> inSpan(newSpan, today)
    }

    companion object {
        const val WEEK_DAYS = 7
        const val TWO_WEEKS_DAYS = 14

        /** Decision 2A of the third PR of M11: the calendar opens on two weeks from today. */
        fun from(today: CalendarDate, span: OccupancySpan = OccupancySpan.TWO_WEEKS) = when (span) {
            OccupancySpan.WEEK, OccupancySpan.TWO_WEEKS -> OccupancyPeriod(span, today)
            OccupancySpan.MONTH -> OccupancyPeriod(span, today.firstDayOfMonth)
        }
    }
}

/** A row of the calendar: a room and the reservations and blocks that hold its nights in the period. */
data class OccupancyRoom(
    val room: Room,
    /** Null when the type no longer exists. */
    val typeName: String?,
    /** By arrival. */
    val reservations: List<Reservation>,
    /** RF-RES-04 and RF-MAN-03: the blocks, by their first night. */
    val blocks: List<RoomBlock> = emptyList(),
) {
    fun isFreeOn(night: CalendarDate): Boolean =
        room.active && reservations.none { night >= it.stay.checkIn && night < it.stay.checkOut } && blocks.none { it.holdsNight(night) }

    /** A room is found by its number, and a guest by the name of any of their reservations. */
    fun matches(query: String): Boolean {
        val typed = query.trim()
        return if (typed.all(Char::isDigit)) room.number.toString().startsWith(typed) else reservations.any { it.matches(typed) }
    }
}

/** RF-RES-04: the rooms by day, with each reservation that holds them. */
data class OccupancyCalendar(
    val period: OccupancyPeriod,
    val rooms: List<OccupancyRoom>,
) {
    fun reservationOf(reservationId: String): Reservation? =
        rooms.asSequence().flatMap { it.reservations }.firstOrNull { it.id == reservationId }

    /** The part of the calendar in [shown], which has to be inside its period. */
    fun showing(shown: OccupancyPeriod): OccupancyCalendar = if (shown == period) this else copy(
        period = shown,
        rooms = rooms.map { row ->
            row.copy(reservations = row.reservations.filter { it.holdsANightIn(shown) }, blocks = row.blocks.filter { it.holdsANightIn(shown) })
        },
    )

    fun matching(query: String): OccupancyCalendar = copy(rooms = rooms.filter { it.matches(query) })

    /** How many active rooms nobody holds each night, and null for the nights that are over. */
    fun freeRoomsFrom(today: CalendarDate): List<Int?> =
        period.days.map { night -> if (night < today) null else rooms.count { it.isFreeOn(night) } }
}

/** Whether the reservation holds at least one night of the period. */
fun Reservation.holdsANightIn(period: OccupancyPeriod): Boolean = stay.holdsANightIn(period)

fun RoomBlock.holdsANightIn(period: OccupancyPeriod): Boolean =
    days.stay?.holdsANightIn(period) ?: (active && days.from <= period.lastDay)

private fun Stay.holdsANightIn(period: OccupancyPeriod): Boolean = nightCount > 0 && checkIn <= period.lastDay && checkOut > period.firstDay

/**
 * Decision 1A of the third PR of M11: a free night touched on the calendar starts a new
 * reservation in that room, from that night to the morning after.
 */
data class ReservationStart(val roomId: String, val checkIn: CalendarDate)
