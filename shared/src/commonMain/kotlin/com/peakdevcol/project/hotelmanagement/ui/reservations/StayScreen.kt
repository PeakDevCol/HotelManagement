package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.StayView
import com.peakdevcol.project.hotelmanagement.domain.model.formatDayRange
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.check_out_charged_done
import com.peakdevcol.project.hotelmanagement.resources.check_out_done
import com.peakdevcol.project.hotelmanagement.resources.check_out_without_charge
import com.peakdevcol.project.hotelmanagement.resources.destination_room_number
import com.peakdevcol.project.hotelmanagement.resources.error_check_connection
import com.peakdevcol.project.hotelmanagement.resources.refund_done
import com.peakdevcol.project.hotelmanagement.resources.reservation_history
import com.peakdevcol.project.hotelmanagement.resources.reservation_notes
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.resources.stay_change_dates
import com.peakdevcol.project.hotelmanagement.resources.stay_change_room
import com.peakdevcol.project.hotelmanagement.resources.stay_dates_done
import com.peakdevcol.project.hotelmanagement.resources.stay_error
import com.peakdevcol.project.hotelmanagement.resources.stay_guest_data
import com.peakdevcol.project.hotelmanagement.resources.stay_leaves_on
import com.peakdevcol.project.hotelmanagement.resources.stay_leaves_today
import com.peakdevcol.project.hotelmanagement.resources.stay_over_message
import com.peakdevcol.project.hotelmanagement.resources.stay_over_title
import com.peakdevcol.project.hotelmanagement.resources.stay_partial_payment
import com.peakdevcol.project.hotelmanagement.resources.stay_payment_done
import com.peakdevcol.project.hotelmanagement.resources.stay_refund
import com.peakdevcol.project.hotelmanagement.resources.stay_room_done
import com.peakdevcol.project.hotelmanagement.resources.stay_should_have_left
import com.peakdevcol.project.hotelmanagement.resources.stay_title
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ActionTiles
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Avatar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BottomActionBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.DepartureBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.DepartureTiming
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.GridAction
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIcon
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticOverflowMenu
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MenuAction
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.initialsOf
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticRadius
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.AppMessagesHost
import com.peakdevcol.project.hotelmanagement.ui.main.LocalAppMessages
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** RF-EST-05 to RF-EST-07, RF-EST-09 and decision 2A of M12: a stay in the hotel, opened from "En casa", "Hoy" or the board. */
@Composable
fun StayScreen(
    reservationId: String,
    onBack: () -> Unit,
    opening: StayOpening = StayOpening.DETAIL,
    viewModel: StayViewModel = koinViewModel(key = "stay-$reservationId") { parametersOf(reservationId, opening) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val messages = LocalAppMessages.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is StayEffect.Paid -> messages.show(getString(Res.string.stay_payment_done, formatPesos(effect.amount), effect.guestName))
                is StayEffect.Refunded -> messages.show(getString(Res.string.refund_done, formatPesos(effect.amount), effect.guestName))
                is StayEffect.CheckOutChanged -> messages.show(getString(Res.string.stay_dates_done, effect.guestName, formatWeekday(effect.checkOut)))
                is StayEffect.RoomChanged -> messages.show(getString(Res.string.stay_room_done, effect.guestName, effect.roomNumber))
                is StayEffect.CheckedOut -> {
                    messages.show(getString(Res.string.check_out_done, effect.guestName, effect.roomNumber))
                    onBack()
                }
                is StayEffect.ChargedAndCheckedOut -> {
                    messages.show(getString(Res.string.check_out_charged_done, formatPesos(effect.amount), effect.guestName, effect.roomNumber))
                    onBack()
                }
            }
        }
    }

    StayContent(state = state, onIntent = viewModel::onIntent, onBack = onBack)
    StaySheets(state = state, onIntent = viewModel::onIntent)
}


/** With room for two columns, the account goes on the left and what is charged on the right; on the phone the button stays below. */
@Composable
fun StayContent(state: StayState, onIntent: (StayIntent) -> Unit, onBack: () -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val twoColumns = maxWidth >= MajesticSizes.twoColumnsWidth
        val view = state.view.takeUnless { state.isOver || state.loadFailed || state.isLoading }
        Scaffold(
            topBar = { StayTopBar(view = view, state = state, datesInSight = twoColumns, onIntent = onIntent, onBack = onBack) },
            bottomBar = {
                if (view != null && !twoColumns) BottomActionBar { StayMainAction(state = state, onIntent = onIntent) }
            },
            snackbarHost = { AppMessagesHost() },
            containerColor = MajesticTheme.colors.surface,
        ) { padding ->
            when {
                state.isOver -> EmptyState(
                    icon = MajesticIcons.person,
                    title = stringResource(Res.string.stay_over_title),
                    message = stringResource(Res.string.stay_over_message),
                    modifier = Modifier.padding(padding),
                )
                state.loadFailed -> EmptyState(
                    icon = MajesticIcons.error,
                    title = stringResource(Res.string.stay_error),
                    message = stringResource(Res.string.error_check_connection),
                    actionText = stringResource(Res.string.retry),
                    onAction = { onIntent(StayIntent.Retry) },
                    modifier = Modifier.padding(padding),
                )
                view == null -> MajesticLoading(Modifier.padding(padding))
                else -> Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                    if (twoColumns) StayColumns(view, state, onIntent) else StayColumn(view, state, onIntent)
                }
            }
        }
    }
}

/** What is used little goes in the menu, with the permissions of always: the change of room, a refund and leaving without charging. */
@Composable
private fun StayTopBar(view: StayView?, state: StayState, datesInSight: Boolean, onIntent: (StayIntent) -> Unit, onBack: () -> Unit) {
    MajesticTopBar(
        title = if (view == null) stringResource(Res.string.stay_title) else stringResource(Res.string.destination_room_number, view.reservation.roomNumber),
        onBack = onBack,
    ) {
        if (view == null) return@MajesticTopBar
        if (datesInSight) {
            MajesticButton(
                text = stringResource(Res.string.stay_change_dates),
                onClick = { onIntent(StayIntent.StartDatesChange) },
                style = ButtonStyle.Outline,
                icon = MajesticIcons.calendar,
            )
        }
        val actions = stayMenu(state, onIntent)
        if (actions.isNotEmpty()) MajesticOverflowMenu(actions)
    }
}

@Composable
private fun stayMenu(state: StayState, onIntent: (StayIntent) -> Unit): List<MenuAction> = listOfNotNull(
    MenuAction(stringResource(Res.string.stay_change_room), MajesticIcons.room, onClick = { onIntent(StayIntent.StartRoomChange) }).takeIf { state.canChangeRoom },
    MenuAction(stringResource(Res.string.stay_refund), MajesticIcons.payments, onClick = { onIntent(StayIntent.StartRefund) }).takeIf { state.canRefund },
    MenuAction(stringResource(Res.string.check_out_without_charge), MajesticIcons.logOut, onClick = { onIntent(StayIntent.CheckOutWithoutChargeChange(true)) })
        .takeIf { state.canLeaveWithoutCharge },
)

@Composable
private fun StayColumn(view: StayView, state: StayState, onIntent: (StayIntent) -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(max = MajesticSizes.content)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(MajesticSpacing.space4),
        verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space4),
    ) {
        StayGuestHeader(view = view, onIntent = onIntent)
        DepartureCard(state = state, onIntent = onIntent)
        StayAccountCard(state = state, onIntent = onIntent)
        if (state.checkOutCharge != null) StayMethod(state = state, onIntent = onIntent)
        ActionTiles(
            actions = listOfNotNull(
                GridAction(stringResource(Res.string.stay_change_dates), MajesticIcons.calendar, onClick = { onIntent(StayIntent.StartDatesChange) }),
                GridAction(stringResource(Res.string.stay_partial_payment), MajesticIcons.payments, onClick = { onIntent(StayIntent.StartPayment) })
                    .takeIf { state.canPay && !state.isStayingOn },
                GridAction(stringResource(Res.string.reservation_history), MajesticIcons.schedule, onClick = { onIntent(StayIntent.ShowPanel(StayPanel.HISTORY)) }),
            ),
        )
    }
}

@Composable
private fun StayColumns(view: StayView, state: StayState, onIntent: (StayIntent) -> Unit) {
    Row(
        modifier = Modifier.widthIn(max = MajesticSizes.wideContent).fillMaxSize().padding(horizontal = MajesticSpacing.space4),
        horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space4),
    ) {
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = MajesticSpacing.space4),
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space4),
        ) {
            SectionCard { StayGuestHeader(view = view, onIntent = onIntent) }
            DepartureCard(state = state, onIntent = onIntent)
            StayAccountTable(state = state)
            SectionCard { ReservationHistorySection(reservation = view.reservation, history = state.history) }
        }
        Column(modifier = Modifier.width(MajesticSizes.chargePanel).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = MajesticSpacing.space4)) {
            StayChargePanel(view = view, state = state, onIntent = onIntent)
        }
    }
}

/** Who is in the room, until when, and the notes. The rest of the reservation opens from here. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StayGuestHeader(view: StayView, onIntent: (StayIntent) -> Unit) {
    val reservation = view.reservation
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(MajesticRadius.medium))
                .clickable(onClickLabel = stringResource(Res.string.stay_guest_data), onClick = { onIntent(StayIntent.ShowPanel(StayPanel.GUEST)) }),
            horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(initials = initialsOf(reservation.guestName))
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(text = reservation.guestName, style = typography.title, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${formatDayRange(reservation.stay.checkIn, reservation.stay.checkOut)} · ${peopleLabel(reservation.adults, reservation.children)}",
                        style = typography.body,
                        color = colors.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                StayDepartureBadge(view)
            }
            MajesticIcon(icon = MajesticIcons.chevronRight, contentDescription = null, tint = colors.inkMuted)
        }
        if (reservation.notes.isNotBlank()) {
            Text(text = "${stringResource(Res.string.reservation_notes)}: ${reservation.notes}", style = typography.body, color = colors.ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun StayDepartureBadge(view: StayView) {
    val checkOut = view.reservation.stay.checkOut
    when {
        view.today < checkOut -> DepartureBadge(stringResource(Res.string.stay_leaves_on, formatWeekday(checkOut)), DepartureTiming.AHEAD)
        view.today == checkOut -> DepartureBadge(stringResource(Res.string.stay_leaves_today), DepartureTiming.TODAY)
        else -> DepartureBadge(stringResource(Res.string.stay_should_have_left, formatWeekday(checkOut)), DepartureTiming.OVERDUE)
    }
}
