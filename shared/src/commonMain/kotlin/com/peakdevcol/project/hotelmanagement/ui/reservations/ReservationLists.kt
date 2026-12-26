package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import com.peakdevcol.project.hotelmanagement.domain.model.ArrivalStep
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.RoomAccount
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.TodayArrival
import com.peakdevcol.project.hotelmanagement.domain.model.TodayReservations
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.domain.usecase.UPCOMING_LIVE_DAYS
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.check_in_title
import com.peakdevcol.project.hotelmanagement.resources.error_check_connection
import com.peakdevcol.project.hotelmanagement.resources.in_house_empty_message
import com.peakdevcol.project.hotelmanagement.resources.in_house_empty_title
import com.peakdevcol.project.hotelmanagement.resources.in_house_hint
import com.peakdevcol.project.hotelmanagement.resources.in_house_subtitle
import com.peakdevcol.project.hotelmanagement.resources.in_house_subtitle_overdue
import com.peakdevcol.project.hotelmanagement.resources.in_house_subtitle_today
import com.peakdevcol.project.hotelmanagement.resources.reservation_room_and_nights
import com.peakdevcol.project.hotelmanagement.resources.reservations_empty_message
import com.peakdevcol.project.hotelmanagement.resources.reservations_empty_search_message
import com.peakdevcol.project.hotelmanagement.resources.reservations_empty_search_title
import com.peakdevcol.project.hotelmanagement.resources.reservations_empty_title
import com.peakdevcol.project.hotelmanagement.resources.reservations_error
import com.peakdevcol.project.hotelmanagement.resources.reservations_later_error
import com.peakdevcol.project.hotelmanagement.resources.reservations_later_load
import com.peakdevcol.project.hotelmanagement.resources.reservations_later_more
import com.peakdevcol.project.hotelmanagement.resources.reservations_later_none
import com.peakdevcol.project.hotelmanagement.resources.reservations_new
import com.peakdevcol.project.hotelmanagement.resources.reservations_none_soon
import com.peakdevcol.project.hotelmanagement.resources.reservations_upcoming_hint
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.resources.today_arrivals
import com.peakdevcol.project.hotelmanagement.resources.today_change_room
import com.peakdevcol.project.hotelmanagement.resources.today_charge
import com.peakdevcol.project.hotelmanagement.resources.today_check_out
import com.peakdevcol.project.hotelmanagement.resources.today_departure_late
import com.peakdevcol.project.hotelmanagement.resources.today_departure_owes
import com.peakdevcol.project.hotelmanagement.resources.today_departure_settled
import com.peakdevcol.project.hotelmanagement.resources.today_departures
import com.peakdevcol.project.hotelmanagement.resources.today_empty_message
import com.peakdevcol.project.hotelmanagement.resources.today_empty_title
import com.peakdevcol.project.hotelmanagement.resources.today_error
import com.peakdevcol.project.hotelmanagement.resources.today_no_arrivals
import com.peakdevcol.project.hotelmanagement.resources.today_no_match
import com.peakdevcol.project.hotelmanagement.resources.today_overdue
import com.peakdevcol.project.hotelmanagement.resources.today_overdue_hint
import com.peakdevcol.project.hotelmanagement.resources.today_overdue_subtitle
import com.peakdevcol.project.hotelmanagement.resources.today_prioritize
import com.peakdevcol.project.hotelmanagement.resources.today_room_and_nights
import com.peakdevcol.project.hotelmanagement.resources.today_room_prioritized
import com.peakdevcol.project.hotelmanagement.resources.today_room_ready
import com.peakdevcol.project.hotelmanagement.resources.today_title_with_count
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AmountText
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListDivider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIcon
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomStatusLine
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.tasks.message
import org.jetbrains.compose.resources.stringResource

/**
 * RF-RES-07 and RF-RES-09: the arrivals with their room, the departures and the reservations that
 * did not arrive. In the panel beside the calendar, [inPanel], each title says how many there are,
 * and [after] adds what the tabs show on the phone.
 */
@Composable
internal fun TodayReservationsList(
    state: ReservationsState,
    onIntent: (ReservationsIntent) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    inPanel: Boolean = false,
    after: LazyListScope.() -> Unit = {},
) {
    val today = state.shownToday
    when {
        state.todayFailed -> EmptyState(
            icon = MajesticIcons.error,
            title = stringResource(Res.string.today_error),
            message = stringResource(Res.string.error_check_connection),
            actionText = stringResource(Res.string.retry),
            onAction = { onIntent(ReservationsIntent.Retry) },
            modifier = modifier,
        )
        today == null -> MajesticLoading(modifier)
        today.isEmpty && !inPanel && state.query.isNotBlank() -> NoMatch(modifier)
        today.isEmpty && !inPanel -> EmptyState(
            icon = MajesticIcons.reservation,
            title = stringResource(Res.string.today_empty_title),
            message = stringResource(Res.string.today_empty_message),
            modifier = modifier,
        )
        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
        ) {
            arrivals(today, state, inPanel, onIntent)
            departures(today, inPanel, onIntent)
            overdue(today, onIntent)
            after()
        }
    }
}

private fun LazyListScope.arrivals(today: TodayReservations, state: ReservationsState, inPanel: Boolean, onIntent: (ReservationsIntent) -> Unit) {
    item(key = "arrivals-title") { DayTitle(stringResource(Res.string.today_arrivals), today.arrivals.size.takeIf { inPanel }) }
    item(key = "arrivals") {
        if (today.arrivals.isEmpty()) {
            Hint(stringResource(if (state.query.isBlank()) Res.string.today_no_arrivals else Res.string.today_no_match))
        } else {
            ListGroup {
                today.arrivals.forEachIndexed { index, arrival ->
                    if (index > 0) ListDivider()
                    ArrivalRow(arrival = arrival, isPrioritizing = arrival.reservation.id in state.prioritizingIds, onIntent = onIntent)
                }
            }
        }
    }
}

private fun LazyListScope.departures(today: TodayReservations, inPanel: Boolean, onIntent: (ReservationsIntent) -> Unit) {
    if (today.departures.isEmpty()) return
    item(key = "departures-title") {
        DayTitle(stringResource(Res.string.today_departures), today.departures.size.takeIf { inPanel }, modifier = Modifier.padding(top = MajesticSpacing.space2))
    }
    item(key = "departures") {
        ListGroup {
            today.departures.forEachIndexed { index, stay ->
                if (index > 0) ListDivider()
                DepartureRow(stay = stay, account = today.accountOf(stay), today = today.today, onIntent = onIntent)
            }
        }
    }
}

private fun LazyListScope.overdue(today: TodayReservations, onIntent: (ReservationsIntent) -> Unit) {
    if (today.overdue.isEmpty()) return
    item(key = "overdue-title") { SectionLabel(text = stringResource(Res.string.today_overdue), modifier = Modifier.padding(top = MajesticSpacing.space2)) }
    item(key = "overdue-hint") { Hint(stringResource(Res.string.today_overdue_hint)) }
    item(key = "overdue") {
        ListGroup {
            today.overdue.forEachIndexed { index, reservation ->
                if (index > 0) ListDivider()
                ListRow(
                    title = reservation.guestName,
                    subtitle = stringResource(Res.string.today_overdue_subtitle, formatWeekday(reservation.stay.checkIn), reservation.roomNumber),
                    leading = { MajesticIcon(icon = MajesticIcons.warning, contentDescription = null, tint = MajesticTheme.colors.warning) },
                    onClick = { onIntent(ReservationsIntent.OpenReservation(reservation.id)) },
                )
            }
        }
    }
}

@Composable
private fun DayTitle(text: String, count: Int?, modifier: Modifier = Modifier) {
    SectionLabel(text = if (count == null) text else stringResource(Res.string.today_title_with_count, text, count), modifier = modifier)
}

/**
 * RF-EST-01 with the redesign of 2026-12-26: an arrival with how its room is and the button of what
 * comes next. The row still opens the reservation, which always offers the check-in.
 */
@Composable
private fun ArrivalRow(arrival: TodayArrival, isPrioritizing: Boolean, onIntent: (ReservationsIntent) -> Unit) {
    val reservation = arrival.reservation
    DayRow(
        guestName = reservation.guestName,
        detail = stringResource(Res.string.today_room_and_nights, reservation.roomNumber, nightsLabel(reservation.stay.nightCount)),
        onClick = { onIntent(ReservationsIntent.OpenReservation(reservation.id)) },
        note = arrival.roomStatus?.let { status -> { RoomStatusLine(status = status, text = arrival.roomText()) } },
        action = arrival.step.action(reservation.id, isPrioritizing, onIntent),
    )
}

/** What the state of the room says to who waits for it, where its own word is not enough. */
@Composable
private fun TodayArrival.roomText(): String? = when {
    roomStatus == RoomStatus.AVAILABLE -> stringResource(Res.string.today_room_ready)
    step == ArrivalStep.Prioritized -> stringResource(Res.string.today_room_prioritized)
    else -> null
}

private fun ArrivalStep.action(reservationId: String, isPrioritizing: Boolean, onIntent: (ReservationsIntent) -> Unit): (@Composable () -> Unit)? = when (this) {
    ArrivalStep.CheckIn -> {
        { MajesticButton(text = stringResource(Res.string.check_in_title), onClick = { onIntent(ReservationsIntent.CheckInArrival(reservationId)) }, style = ButtonStyle.Tonal) }
    }
    is ArrivalStep.Prioritize -> {
        {
            MajesticButton(
                text = stringResource(Res.string.today_prioritize),
                onClick = { onIntent(ReservationsIntent.PrioritizeArrival(reservationId)) },
                style = ButtonStyle.Outline,
                loading = isPrioritizing,
                enabled = !isPrioritizing,
            )
        }
    }
    ArrivalStep.ChangeRoom -> {
        { MajesticButton(text = stringResource(Res.string.today_change_room), onClick = { onIntent(ReservationsIntent.ChangeRoomOfArrival(reservationId)) }, style = ButtonStyle.Outline, maxLines = 2) }
    }
    ArrivalStep.Prioritized, ArrivalStep.Wait -> null
}

/** RF-EST-07 with the redesign of 2026-12-26: who leaves, what they owe with the orders to the room, and the way to the check-out. */
@Composable
private fun DepartureRow(stay: Reservation, account: RoomAccount, today: CalendarDate, onIntent: (ReservationsIntent) -> Unit) {
    val owes = account.due > 0
    val checkOut = stay.stay.checkOut
    DayRow(
        guestName = stay.guestName,
        detail = if (owes) stringResource(Res.string.today_departure_owes, stay.roomNumber, formatPesos(account.due)) else stringResource(Res.string.today_departure_settled, stay.roomNumber),
        detailColor = if (owes) MajesticTheme.colors.inkMuted else MajesticTheme.colors.success,
        onClick = { onIntent(ReservationsIntent.OpenReservation(stay.id)) },
        note = if (checkOut < today) {
            { LateDeparture(checkOut) }
        } else {
            null
        },
        action = {
            MajesticButton(
                text = stringResource(if (owes) Res.string.today_charge else Res.string.today_check_out),
                onClick = { onIntent(ReservationsIntent.CheckOutDeparture(stay.id)) },
                style = ButtonStyle.Tonal,
            )
        },
    )
}

@Composable
private fun LateDeparture(checkOut: CalendarDate) {
    Text(
        text = stringResource(Res.string.today_departure_late, formatWeekday(checkOut)),
        style = MajesticTheme.typography.caption,
        color = MajesticTheme.colors.warning,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

/** A guest of the day: the [detail] takes two lines before an amount is cut, since the [action] leaves it little room. */
@Composable
private fun DayRow(
    guestName: String,
    detail: String,
    onClick: () -> Unit,
    detailColor: Color = MajesticTheme.colors.inkMuted,
    note: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = MajesticSpacing.space4, vertical = MajesticSpacing.space3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1)) {
            Text(
                text = guestName,
                style = MajesticTheme.typography.bodyLarge.copy(fontWeight = MajesticTheme.typography.caption.fontWeight),
                color = MajesticTheme.colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(text = detail, style = MajesticTheme.typography.body, color = detailColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
            note?.invoke()
        }
        action?.invoke()
    }
}

/** RF-EST-04: the guests in the hotel, by room, with the day they leave. Those who should have left already go marked. */
@Composable
internal fun GuestsInHouse(state: ReservationsState, onIntent: (ReservationsIntent) -> Unit, contentPadding: PaddingValues, modifier: Modifier = Modifier) {
    val today = state.shownToday
    when {
        state.todayFailed -> EmptyState(
            icon = MajesticIcons.error,
            title = stringResource(Res.string.today_error),
            message = stringResource(Res.string.error_check_connection),
            actionText = stringResource(Res.string.retry),
            onAction = { onIntent(ReservationsIntent.Retry) },
            modifier = modifier,
        )
        today == null -> MajesticLoading(modifier)
        today.inHouse.isEmpty() && state.query.isNotBlank() -> NoMatch(modifier)
        today.inHouse.isEmpty() -> EmptyState(
            icon = MajesticIcons.person,
            title = stringResource(Res.string.in_house_empty_title),
            message = stringResource(Res.string.in_house_empty_message),
            modifier = modifier,
        )
        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
        ) {
            item(key = "in-house-hint") { Hint(stringResource(Res.string.in_house_hint)) }
            item(key = "in-house") {
                ListGroup {
                    today.inHouse.forEachIndexed { index, reservation ->
                        if (index > 0) ListDivider()
                        val checkOut = reservation.stay.checkOut
                        val leaving = checkOut <= today.today
                        ListRow(
                            title = reservation.guestName,
                            subtitle = when {
                                checkOut == today.today -> stringResource(Res.string.in_house_subtitle_today, reservation.roomNumber)
                                checkOut < today.today -> stringResource(Res.string.in_house_subtitle_overdue, reservation.roomNumber, formatWeekday(checkOut))
                                else -> stringResource(Res.string.in_house_subtitle, reservation.roomNumber, formatWeekday(checkOut))
                            },
                            leading = {
                                MajesticIcon(
                                    icon = if (leaving) MajesticIcons.warning else MajesticIcons.person,
                                    contentDescription = null,
                                    tint = if (leaving) MajesticTheme.colors.warning else MajesticTheme.colors.inkMuted,
                                )
                            },
                            trailing = { StayBalanceTrailing(due = today.accountOf(reservation).due) },
                            onClick = { onIntent(ReservationsIntent.OpenReservation(reservation.id)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun NoMatch(modifier: Modifier = Modifier) {
    EmptyState(
        icon = MajesticIcons.search,
        title = stringResource(Res.string.reservations_empty_search_title),
        message = stringResource(Res.string.reservations_empty_search_message),
        modifier = modifier,
    )
}

@Composable
private fun Hint(text: String) {
    Text(text = text, style = MajesticTheme.typography.body, color = MajesticTheme.colors.inkMuted, maxLines = 4, overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun UpcomingReservations(state: ReservationsState, onIntent: (ReservationsIntent) -> Unit, contentPadding: PaddingValues, modifier: Modifier = Modifier) {
    when {
        state.isLoading -> MajesticLoading(modifier)
        state.loadFailed -> EmptyState(
            icon = MajesticIcons.error,
            title = stringResource(Res.string.reservations_error),
            message = stringResource(Res.string.error_check_connection),
            actionText = stringResource(Res.string.retry),
            onAction = { onIntent(ReservationsIntent.Retry) },
            modifier = modifier,
        )
        state.hasNoUpcoming -> EmptyState(
            icon = MajesticIcons.reservation,
            title = stringResource(Res.string.reservations_empty_title),
            message = stringResource(Res.string.reservations_empty_message),
            actionText = stringResource(Res.string.reservations_new),
            actionIcon = MajesticIcons.add,
            onAction = { onIntent(ReservationsIntent.NewReservation) },
            modifier = modifier,
        )
        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
        ) {
            item(key = "hint") { Hint(stringResource(Res.string.reservations_upcoming_hint, UPCOMING_LIVE_DAYS)) }
            val days = state.arrivalDays
            if (days.isEmpty() && state.query.isBlank()) {
                item(key = "none-soon") { Hint(stringResource(Res.string.reservations_none_soon, UPCOMING_LIVE_DAYS)) }
            } else if (days.isEmpty()) {
                item(key = "no-match") { NoMatch() }
            }
            days.forEach { day ->
                item(key = "day-${day.date.isoText}") {
                    SectionLabel(text = formatWeekday(day.date), modifier = Modifier.padding(top = MajesticSpacing.space2))
                }
                item(key = "reservations-${day.date.isoText}") {
                    ListGroup {
                        day.reservations.forEachIndexed { index, reservation ->
                            if (index > 0) ListDivider()
                            ReservationRow(reservation = reservation, onClick = { onIntent(ReservationsIntent.OpenReservation(reservation.id)) })
                        }
                    }
                }
            }
            item(key = "later") { LaterReservations(state = state, onIntent = onIntent) }
        }
    }
}

/** Decision 4A of the reads plan: the reservations after the live days are read only when asked for. */
@Composable
private fun LaterReservations(state: ReservationsState, onIntent: (ReservationsIntent) -> Unit) {
    when {
        state.laterLoad == LaterLoad.FAILED -> Banner(
            tone = BannerTone.Danger,
            title = stringResource(Res.string.reservations_later_error),
            message = stringResource(Res.string.error_check_connection),
            actionText = stringResource(Res.string.retry),
            onAction = { onIntent(ReservationsIntent.LoadLater) },
        )
        state.hasMoreLater -> MajesticButton(
            text = stringResource(if (state.later.isEmpty()) Res.string.reservations_later_load else Res.string.reservations_later_more),
            onClick = { onIntent(ReservationsIntent.LoadLater) },
            style = ButtonStyle.Outline,
            loading = state.laterLoad == LaterLoad.LOADING,
            enabled = state.laterLoad != LaterLoad.LOADING,
            modifier = Modifier.fillMaxWidth(),
        )
        else -> Hint(stringResource(Res.string.reservations_later_none))
    }
}

@Composable
private fun ReservationRow(reservation: Reservation, onClick: () -> Unit) {
    ListRow(
        title = reservation.guestName,
        subtitle = stringResource(Res.string.reservation_room_and_nights, reservation.roomNumber, nightsLabel(reservation.stay.nightCount)),
        trailing = {
            AmountText(
                amount = reservation.total,
                style = MajesticTheme.typography.label.copy(fontSize = MajesticTheme.typography.bodyLarge.fontSize, fontFeatureSettings = "tnum"),
            )
        },
        onClick = onClick,
    )
}
