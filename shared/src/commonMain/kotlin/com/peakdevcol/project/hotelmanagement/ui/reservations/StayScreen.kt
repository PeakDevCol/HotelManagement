package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.StayView
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.check_out_done
import com.peakdevcol.project.hotelmanagement.resources.destination_room_number
import com.peakdevcol.project.hotelmanagement.resources.error_check_connection
import com.peakdevcol.project.hotelmanagement.resources.refund_done
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.resources.stay_change_dates
import com.peakdevcol.project.hotelmanagement.resources.stay_change_room
import com.peakdevcol.project.hotelmanagement.resources.stay_check_out
import com.peakdevcol.project.hotelmanagement.resources.stay_dates_done
import com.peakdevcol.project.hotelmanagement.resources.stay_error
import com.peakdevcol.project.hotelmanagement.resources.stay_over_message
import com.peakdevcol.project.hotelmanagement.resources.stay_over_title
import com.peakdevcol.project.hotelmanagement.resources.stay_payment_done
import com.peakdevcol.project.hotelmanagement.resources.stay_refund
import com.peakdevcol.project.hotelmanagement.resources.stay_room_done
import com.peakdevcol.project.hotelmanagement.resources.stay_title
import com.peakdevcol.project.hotelmanagement.resources.stay_unpaid_orders
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonSize
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.AppMessagesHost
import com.peakdevcol.project.hotelmanagement.ui.main.LocalAppMessages
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import com.peakdevcol.project.hotelmanagement.resources.check_out_charged_done
import com.peakdevcol.project.hotelmanagement.resources.check_out_orders_left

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
}

@Composable
fun StayContent(state: StayState, onIntent: (StayIntent) -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = { MajesticTopBar(title = stringResource(Res.string.stay_title), onBack = onBack) },
        snackbarHost = { AppMessagesHost() },
        containerColor = MajesticTheme.colors.surface,
    ) { padding ->
        val view = state.view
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
            state.isLoading || view == null -> MajesticLoading(Modifier.padding(padding))
            else -> Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                StayBody(view = view, state = state, onIntent = onIntent)
            }
        }
    }
}

@Composable
private fun StayBody(view: StayView, state: StayState, onIntent: (StayIntent) -> Unit) {
    val reservation = view.reservation
    Column(
        modifier = Modifier
            .widthIn(max = MajesticSizes.content)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(MajesticSpacing.space4),
        verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1)) {
            Text(text = reservation.guestName, style = MajesticTheme.typography.title, color = MajesticTheme.colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                text = stringResource(Res.string.destination_room_number, reservation.roomNumber),
                style = MajesticTheme.typography.body,
                color = MajesticTheme.colors.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // The check-out form lists the orders it charges.
        if (state.checkOutForm == null || state.checkOutForm.withoutCharge) UnpaidOrders(view, leftUnpaid = state.checkOutForm != null)
        SectionCard {
            ReservationDetailFields(reservation)
        }
        SectionCard {
            when {
                state.paymentForm != null -> StayPaymentFields(state.paymentForm, reservation.balance, state.canConfirmPayment, state.isSaving, onIntent)
                state.refundForm != null -> RefundFields(state, onIntent)
                state.checkOutForm != null -> CheckOutFields(state, onIntent)
                state.datesForm != null -> StayDatesFields(state, onIntent)
                state.roomForm != null -> RoomChangeFields(state, onIntent)
                else -> StayActions(state, onIntent)
            }
        }
        StayFields(reservation)
        ReservationHistorySection(reservation = reservation, history = state.history)
    }
}

/**
 * RF-EST-09, RF-EST-07, RF-EST-05, RF-EST-06 and decision 10A: what can be done with the stay. The
 * payment leads while something is left to pay, and the check-out otherwise, since it ends the stay.
 */
@Composable
private fun StayActions(state: StayState, onIntent: (StayIntent) -> Unit) {
    if (state.canPay) StayPaymentButton(onIntent)
    MajesticButton(
        text = stringResource(Res.string.stay_check_out),
        onClick = { onIntent(StayIntent.StartCheckOut) },
        size = ButtonSize.Large,
        style = if (state.canPay) ButtonStyle.Outline else ButtonStyle.Primary,
        icon = MajesticIcons.logOut,
        modifier = Modifier.fillMaxWidth(),
    )
    MajesticButton(
        text = stringResource(Res.string.stay_change_dates),
        onClick = { onIntent(StayIntent.StartDatesChange) },
        style = ButtonStyle.Text,
        icon = MajesticIcons.calendar,
    )
    if (state.canChangeRoom) {
        MajesticButton(
            text = stringResource(Res.string.stay_change_room),
            onClick = { onIntent(StayIntent.StartRoomChange) },
            style = ButtonStyle.Text,
            icon = MajesticIcons.room,
        )
    }
    if (state.canRefund) {
        MajesticButton(
            text = stringResource(Res.string.stay_refund),
            onClick = { onIntent(StayIntent.StartRefund) },
            style = ButtonStyle.Text,
            icon = MajesticIcons.payments,
        )
    }
}

/** RF-EST-07: the orders to the room still to be paid, which the check-out charges unless an administrator lets the guest leave without charging. */
@Composable
private fun UnpaidOrders(view: StayView, leftUnpaid: Boolean) {
    val orders = view.unpaidOrders
    if (orders.isEmpty()) return
    Banner(
        tone = BannerTone.Warning,
        message = pluralStringResource(if (leftUnpaid) Res.plurals.check_out_orders_left else Res.plurals.stay_unpaid_orders, orders.size, orders.size, view.reservation.roomNumber, formatPesos(orders.sumOf { it.totalAmount })),
    )
}
