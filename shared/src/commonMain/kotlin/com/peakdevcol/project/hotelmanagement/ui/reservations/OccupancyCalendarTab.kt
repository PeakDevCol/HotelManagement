package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyCalendar
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyPeriod
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancySpan
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.formatDayRange
import com.peakdevcol.project.hotelmanagement.domain.model.formatShortWeekday
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.calendar_bar_description
import com.peakdevcol.project.hotelmanagement.resources.calendar_block_description
import com.peakdevcol.project.hotelmanagement.resources.calendar_block_label
import com.peakdevcol.project.hotelmanagement.resources.calendar_block_open_description
import com.peakdevcol.project.hotelmanagement.resources.calendar_block_open_label
import com.peakdevcol.project.hotelmanagement.resources.calendar_error
import com.peakdevcol.project.hotelmanagement.resources.calendar_free_night
import com.peakdevcol.project.hotelmanagement.resources.calendar_free_rooms
import com.peakdevcol.project.hotelmanagement.resources.calendar_hint
import com.peakdevcol.project.hotelmanagement.resources.calendar_month
import com.peakdevcol.project.hotelmanagement.resources.calendar_next
import com.peakdevcol.project.hotelmanagement.resources.calendar_no_rooms_message
import com.peakdevcol.project.hotelmanagement.resources.calendar_no_rooms_title
import com.peakdevcol.project.hotelmanagement.resources.calendar_previous
import com.peakdevcol.project.hotelmanagement.resources.calendar_today
import com.peakdevcol.project.hotelmanagement.resources.calendar_two_weeks
import com.peakdevcol.project.hotelmanagement.resources.calendar_weeks
import com.peakdevcol.project.hotelmanagement.resources.day_arrivals
import com.peakdevcol.project.hotelmanagement.resources.day_departures
import com.peakdevcol.project.hotelmanagement.resources.day_panel_show
import com.peakdevcol.project.hotelmanagement.resources.day_panel_show_with_summary
import com.peakdevcol.project.hotelmanagement.resources.error_check_connection
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIconButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OccupancyBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OccupancyDay
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OccupancyFooter
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OccupancyGrid
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OccupancyLegend
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OccupancyRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.OccupancyTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SegmentedControl
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticRadius
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.tasks.message
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** RF-RES-04: the rooms by day, in two weeks or a month, with arrows and "Hoy". */
@Composable
internal fun OccupancyCalendarTab(state: ReservationsState, onIntent: (ReservationsIntent) -> Unit, bottomClearance: Dp, modifier: Modifier = Modifier) {
    val period = state.calendarPeriod
    if (period == null) {
        MajesticLoading(modifier)
        return
    }
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = MajesticSpacing.space4, vertical = MajesticSpacing.space2),
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
        ) {
            PeriodArrows(period, onIntent)
            SpanAndToday(period, state.weeksSpan, Res.string.calendar_two_weeks, onIntent)
            CalendarHint()
        }
        Occupancy(state = state, onIntent = onIntent, modifier = Modifier.padding(bottom = bottomClearance))
    }
}

/** Redesign of 2026-12-26: the calendar beside the panel of the day or, with it hidden, at the whole width. */
@Composable
internal fun OccupancyCalendarCard(state: ReservationsState, onIntent: (ReservationsIntent) -> Unit, modifier: Modifier = Modifier) {
    val colors = MajesticTheme.colors
    val shape = RoundedCornerShape(MajesticRadius.large)
    Column(modifier = modifier.fillMaxSize().clip(shape).background(colors.surfaceRaised).border(1.dp, colors.line, shape)) {
        val period = state.calendarPeriod
        if (period == null) {
            MajesticLoading()
            return@Column
        }
        CardHeader(state = state, period = period, onIntent = onIntent)
        Box(modifier = Modifier.weight(1f)) { Occupancy(state = state, onIntent = onIntent) }
        OccupancyLegend(modifier = Modifier.padding(horizontal = MajesticSpacing.space4, vertical = MajesticSpacing.space3))
    }
}

/** One line when it fits. */
@Composable
private fun CardHeader(state: ReservationsState, period: OccupancyPeriod, onIntent: (ReservationsIntent) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = MajesticSpacing.space3, vertical = MajesticSpacing.space2)) {
        val oneLine = maxWidth >= MajesticSizes.twoColumnsWidth
        Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3)) {
                if (state.isDayPanelHidden) ShowDayButton(state, onIntent, modifier = if (oneLine) Modifier else Modifier.weight(1f))
                if (oneLine) {
                    PeriodArrows(period, onIntent, modifier = Modifier.weight(1f))
                    SpanAndToday(period, state.weeksSpan, Res.string.calendar_weeks, onIntent, modifier = Modifier.width(MajesticSizes.calendarControls))
                }
            }
            if (!oneLine) {
                PeriodArrows(period, onIntent)
                SpanAndToday(period, state.weeksSpan, Res.string.calendar_weeks, onIntent)
            }
        }
    }
}

@Composable
private fun ShowDayButton(state: ReservationsState, onIntent: (ReservationsIntent) -> Unit, modifier: Modifier = Modifier) {
    val today = state.today
    MajesticButton(
        text = if (today == null) {
            stringResource(Res.string.day_panel_show)
        } else {
            stringResource(
                Res.string.day_panel_show_with_summary,
                pluralStringResource(Res.plurals.day_arrivals, today.arrivals.size, today.arrivals.size),
                pluralStringResource(Res.plurals.day_departures, today.departures.size, today.departures.size),
            )
        },
        onClick = { onIntent(ReservationsIntent.HideDayPanel(hidden = false)) },
        style = ButtonStyle.Tonal,
        icon = MajesticIcons.dayPanel,
        modifier = modifier,
    )
}

@Composable
private fun Occupancy(state: ReservationsState, onIntent: (ReservationsIntent) -> Unit, modifier: Modifier = Modifier) {
    val occupancy = state.periodOccupancy
    val today = state.calendarToday
    when {
        state.occupancyFailed -> EmptyState(
            icon = MajesticIcons.error,
            title = stringResource(Res.string.calendar_error),
            message = stringResource(Res.string.error_check_connection),
            actionText = stringResource(Res.string.retry),
            onAction = { onIntent(ReservationsIntent.Retry) },
        )
        occupancy == null || today == null -> MajesticLoading()
        occupancy.rooms.isEmpty() -> EmptyState(
            icon = MajesticIcons.room,
            title = stringResource(Res.string.calendar_no_rooms_title),
            message = stringResource(Res.string.calendar_no_rooms_message),
        )
        else -> {
            val shown = occupancy.matching(state.query)
            // The free rooms are the ones of the hotel, not only the ones found.
            if (shown.rooms.isEmpty()) NoMatch() else OccupancyGridOf(shown, freeRooms = occupancy.freeRoomsFrom(today), today = today, onIntent = onIntent, modifier = modifier)
        }
    }
}

@Composable
private fun PeriodArrows(period: OccupancyPeriod, onIntent: (ReservationsIntent) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        MajesticIconButton(icon = MajesticIcons.chevronLeft, contentDescription = stringResource(Res.string.calendar_previous), onClick = { onIntent(ReservationsIntent.PreviousPeriod) })
        Text(
            text = formatDayRange(period.firstDay, period.lastDay),
            style = MajesticTheme.typography.title,
            color = MajesticTheme.colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        MajesticIconButton(icon = MajesticIcons.chevronRight, contentDescription = stringResource(Res.string.calendar_next), onClick = { onIntent(ReservationsIntent.NextPeriod) })
    }
}

/** The weeks that fit, [weeks], or the month. Beside the panel they are one or two, so [weeksLabel] does not count them there. */
@Composable
private fun SpanAndToday(period: OccupancyPeriod, weeks: OccupancySpan, weeksLabel: StringResource, onIntent: (ReservationsIntent) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalAlignment = Alignment.CenterVertically) {
        SegmentedControl(
            options = listOf(weeks, OccupancySpan.MONTH),
            selected = period.span,
            onSelect = { onIntent(ReservationsIntent.SelectSpan(it)) },
            label = { span -> stringResource(if (span == OccupancySpan.MONTH) Res.string.calendar_month else weeksLabel) },
            modifier = Modifier.weight(1f),
        )
        MajesticButton(text = stringResource(Res.string.calendar_today), onClick = { onIntent(ReservationsIntent.CalendarToday) }, style = ButtonStyle.Outline)
    }
}

@Composable
private fun CalendarHint() {
    Text(
        text = stringResource(Res.string.calendar_hint),
        style = MajesticTheme.typography.caption,
        color = MajesticTheme.colors.inkMuted,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun OccupancyGridOf(occupancy: OccupancyCalendar, freeRooms: List<Int?>, today: CalendarDate, onIntent: (ReservationsIntent) -> Unit, modifier: Modifier = Modifier) {
    val period = occupancy.period
    val days = period.days
    val rows = occupancy.rooms.map { room ->
        OccupancyRow(
            id = room.room.id,
            title = room.room.number.toString(),
            subtitle = room.typeName,
            bars = room.reservations.map { barOf(it, period) } + room.blocks.map { blockBarOf(it, period) },
        )
    }
    val numbers = occupancy.rooms.associate { it.room.id to it.room.number }
    OccupancyGrid(
        days = days.map { day -> OccupancyDay(weekday = formatShortWeekday(day), day = day.day.toString(), isToday = day == today, isPast = day < today) },
        rows = rows,
        // A block opens nothing here: its task lives in "Tareas".
        onBarClick = { barId -> if (!barId.startsWith(BLOCK_BAR_PREFIX)) onIntent(ReservationsIntent.OpenReservation(barId)) },
        onFreeNightClick = { roomId, column -> onIntent(ReservationsIntent.ReserveNight(roomId, days[column])) },
        freeNightDescription = { row, column -> stringResource(Res.string.calendar_free_night, numbers.getValue(row.id), formatWeekday(days[column])) },
        modifier = modifier,
        footer = OccupancyFooter(title = stringResource(Res.string.calendar_free_rooms), values = freeRooms.map { it?.toString().orEmpty() }),
        // Today in sight, with the night before it, when it is in the period.
        firstShownColumn = (days.indexOf(today) - 1).coerceAtLeast(0),
    )
}

private const val BLOCK_BAR_PREFIX = "block-"

/**
 * RF-RES-04 and RF-MAN-03: the nights a block holds inside the period, like a reservation. One with
 * no end date goes on to the end of the period (item 8 of the review of 2026-12-21).
 */
@Composable
private fun blockBarOf(block: RoomBlock, period: OccupancyPeriod): OccupancyBar {
    val from = block.days.from
    val until = block.days.until
    val lastNight = until?.plusDays(-1) ?: period.lastDay.plusDays(1)
    return OccupancyBar(
        id = BLOCK_BAR_PREFIX + block.id,
        label = stringResource(if (until == null) Res.string.calendar_block_open_label else Res.string.calendar_block_label),
        description = if (until == null) {
            stringResource(Res.string.calendar_block_open_description, formatWeekday(from))
        } else {
            stringResource(Res.string.calendar_block_description, formatDayRange(from, until))
        },
        firstColumn = (maxOf(from, period.firstDay).epochDay - period.firstDay.epochDay).toInt(),
        lastColumn = (minOf(lastNight, period.lastDay).epochDay - period.firstDay.epochDay).toInt(),
        tone = OccupancyTone.Maintenance,
        continuesBefore = from < period.firstDay,
        continuesAfter = lastNight > period.lastDay,
    )
}

/** The nights of the reservation inside the period, as columns; straight where it goes on outside. */
@Composable
private fun barOf(reservation: Reservation, period: OccupancyPeriod): OccupancyBar {
    val stay = reservation.stay
    val lastNight = stay.checkOut.plusDays(-1)
    return OccupancyBar(
        id = reservation.id,
        label = reservation.guestName,
        description = stringResource(Res.string.calendar_bar_description, reservation.guestName, formatDayRange(stay.checkIn, stay.checkOut)),
        firstColumn = (maxOf(stay.checkIn, period.firstDay).epochDay - period.firstDay.epochDay).toInt(),
        lastColumn = (minOf(lastNight, period.lastDay).epochDay - period.firstDay.epochDay).toInt(),
        tone = if (reservation.state == ReservationState.CHECKED_IN) OccupancyTone.InHouse else OccupancyTone.Confirmed,
        continuesBefore = stay.checkIn < period.firstDay,
        continuesAfter = lastNight > period.lastDay,
    )
}
