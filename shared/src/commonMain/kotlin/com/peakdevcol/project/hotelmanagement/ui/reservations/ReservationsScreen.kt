package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationStart
import com.peakdevcol.project.hotelmanagement.domain.model.TodayReservations
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.day_arrivals
import com.peakdevcol.project.hotelmanagement.resources.day_departures
import com.peakdevcol.project.hotelmanagement.resources.nav_reservations
import com.peakdevcol.project.hotelmanagement.resources.reservation_cancelled
import com.peakdevcol.project.hotelmanagement.resources.reservation_marked_no_show
import com.peakdevcol.project.hotelmanagement.resources.reservations_day_summary
import com.peakdevcol.project.hotelmanagement.resources.reservations_new
import com.peakdevcol.project.hotelmanagement.resources.reservations_search
import com.peakdevcol.project.hotelmanagement.resources.reservations_search_close
import com.peakdevcol.project.hotelmanagement.resources.reservations_search_short
import com.peakdevcol.project.hotelmanagement.resources.reservations_tab_calendar
import com.peakdevcol.project.hotelmanagement.resources.reservations_tab_in_house
import com.peakdevcol.project.hotelmanagement.resources.reservations_tab_today
import com.peakdevcol.project.hotelmanagement.resources.reservations_tab_upcoming
import com.peakdevcol.project.hotelmanagement.resources.task_done_prioritize
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticFloatingActionButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIconButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTabs
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SearchField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SearchTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.AppMessagesHost
import com.peakdevcol.project.hotelmanagement.ui.main.LocalAppMessages
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import com.peakdevcol.project.hotelmanagement.ui.tasks.message
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Decision 2A of M11: the reservations, for reception and the administrators. [onBack] is the
 * arrow back to "Más", when the section was opened from there on the phone.
 */
@Composable
fun ReservationsScreen(
    onNewReservation: (start: ReservationStart?) -> Unit,
    onChangeReservation: (reservationId: String) -> Unit,
    onCheckIn: (reservationId: String) -> Unit,
    onOpenStay: (reservationId: String) -> Unit,
    onCheckOut: (reservationId: String) -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: ReservationsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val messages = LocalAppMessages.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ReservationsEffect.NavigateToNewReservation -> onNewReservation(effect.start)
                is ReservationsEffect.NavigateToChange -> onChangeReservation(effect.reservationId)
                is ReservationsEffect.NavigateToCheckIn -> onCheckIn(effect.reservationId)
                is ReservationsEffect.Cancelled -> messages.show(getString(Res.string.reservation_cancelled, effect.guestName))
                is ReservationsEffect.MarkedNoShow -> messages.show(getString(Res.string.reservation_marked_no_show, effect.guestName))
                is ReservationsEffect.NavigateToStay -> onOpenStay(effect.reservationId)
                is ReservationsEffect.NavigateToCheckOut -> onCheckOut(effect.reservationId)
                is ReservationsEffect.CleaningPrioritized -> messages.show(getString(Res.string.task_done_prioritize, effect.roomNumber))
                is ReservationsEffect.PrioritizeFailed -> messages.show(getString(effect.error.message()))
            }
        }
    }

    ReservationsContent(state = state, onIntent = viewModel::onIntent, onBack = onBack)
}

/** From [MajesticSizes.twoColumnsWidth] on, the calendar goes beside the panel of the day; with less room, in its tab. */
@Composable
fun ReservationsContent(state: ReservationsState, onIntent: (ReservationsIntent) -> Unit, onBack: (() -> Unit)? = null) {
    val wide = LocalWideWindow.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val calendarBeside = maxWidth >= MajesticSizes.twoColumnsWidth
        LaunchedEffect(calendarBeside) { onIntent(ReservationsIntent.PlaceCalendar(beside = calendarBeside)) }
        Scaffold(
            topBar = { ReservationsTopBar(state = state, wide = wide, calendarBeside = calendarBeside, onIntent = onIntent, onBack = onBack) },
            floatingActionButton = {
                if (!wide) {
                    MajesticFloatingActionButton(
                        text = stringResource(Res.string.reservations_new),
                        icon = MajesticIcons.add,
                        onClick = { onIntent(ReservationsIntent.NewReservation) },
                    )
                }
            },
            snackbarHost = { AppMessagesHost() },
            containerColor = MajesticTheme.colors.surface,
        ) { padding ->
            if (calendarBeside) {
                DayAndCalendar(state = state, onIntent = onIntent, modifier = Modifier.padding(padding))
            } else {
                ReservationTabs(state = state, wide = wide, onIntent = onIntent, modifier = Modifier.padding(padding))
            }
        }
    }
    state.openReservation?.let { reservation -> ReservationDetailSheet(reservation = reservation, state = state, onIntent = onIntent) }
}

@Composable
private fun ReservationsTopBar(state: ReservationsState, wide: Boolean, calendarBeside: Boolean, onIntent: (ReservationsIntent) -> Unit, onBack: (() -> Unit)?) {
    if (state.isSearching && !calendarBeside) {
        SearchTopBar(
            query = state.query,
            onQueryChange = { onIntent(ReservationsIntent.QueryChange(it)) },
            placeholder = stringResource(Res.string.reservations_search),
            closeDescription = stringResource(Res.string.reservations_search_close),
            onClose = { onIntent(ReservationsIntent.CloseSearch) },
        )
        return
    }
    MajesticTopBar(
        title = stringResource(Res.string.nav_reservations),
        subtitle = if (calendarBeside) state.today?.summary() else null,
        onBack = onBack,
    ) {
        if (calendarBeside) {
            SearchField(
                query = state.query,
                onQueryChange = { onIntent(ReservationsIntent.QueryChange(it)) },
                placeholder = stringResource(Res.string.reservations_search_short),
                modifier = Modifier.width(MajesticSizes.topBarSearch),
            )
        } else {
            MajesticIconButton(
                icon = MajesticIcons.search,
                contentDescription = stringResource(Res.string.reservations_search),
                onClick = { onIntent(ReservationsIntent.OpenSearch) },
            )
        }
        if (wide) {
            MajesticButton(
                text = stringResource(Res.string.reservations_new),
                onClick = { onIntent(ReservationsIntent.NewReservation) },
                icon = MajesticIcons.add,
                modifier = Modifier.padding(horizontal = MajesticSpacing.space3),
            )
        }
    }
}

@Composable
private fun TodayReservations.summary(): String = stringResource(
    Res.string.reservations_day_summary,
    pluralStringResource(Res.plurals.day_arrivals, arrivals.size, arrivals.size),
    pluralStringResource(Res.plurals.day_departures, departures.size, departures.size),
    inHouse.size,
)

@Composable
private fun DayAndCalendar(state: ReservationsState, onIntent: (ReservationsIntent) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxSize().padding(horizontal = MajesticSpacing.space4),
        horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space4),
    ) {
        if (!state.isDayPanelHidden) DayPanel(state = state, onIntent = onIntent, modifier = Modifier.width(MajesticSizes.dayPanel))
        OccupancyCalendarCard(state = state, onIntent = onIntent, modifier = Modifier.weight(1f).padding(bottom = MajesticSpacing.space4))
    }
}

@Composable
private fun ReservationTabs(state: ReservationsState, wide: Boolean, onIntent: (ReservationsIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        MajesticTabs(
            tabs = ReservationsTab.entries.map { stringResource(it.label()) },
            selectedIndex = state.tab.ordinal,
            onSelect = { index -> onIntent(ReservationsIntent.SelectTab(ReservationsTab.entries[index])) },
            modifier = Modifier.widthIn(max = MajesticSizes.content),
        )
        // Room for the floating button, so it never covers the last reservation.
        val bottomClearance = if (wide) MajesticSpacing.space4 else MajesticSizes.floatingActionButtonClearance
        val contentPadding = PaddingValues(start = MajesticSpacing.space4, end = MajesticSpacing.space4, top = MajesticSpacing.space2, bottom = bottomClearance)
        val contentModifier = Modifier.widthIn(max = MajesticSizes.content)
        when (state.tab) {
            ReservationsTab.TODAY -> TodayReservationsList(state = state, onIntent = onIntent, contentPadding = contentPadding, modifier = contentModifier)
            ReservationsTab.IN_HOUSE -> GuestsInHouse(state = state, onIntent = onIntent, contentPadding = contentPadding, modifier = contentModifier)
            ReservationsTab.UPCOMING -> UpcomingReservations(state = state, onIntent = onIntent, contentPadding = contentPadding, modifier = contentModifier)
            // The grid takes the whole width: more days fit on a wide window.
            ReservationsTab.CALENDAR -> OccupancyCalendarTab(state = state, onIntent = onIntent, bottomClearance = bottomClearance)
        }
    }
}

private fun ReservationsTab.label(): StringResource = when (this) {
    ReservationsTab.TODAY -> Res.string.reservations_tab_today
    ReservationsTab.IN_HOUSE -> Res.string.reservations_tab_in_house
    ReservationsTab.UPCOMING -> Res.string.reservations_tab_upcoming
    ReservationsTab.CALENDAR -> Res.string.reservations_tab_calendar
}
