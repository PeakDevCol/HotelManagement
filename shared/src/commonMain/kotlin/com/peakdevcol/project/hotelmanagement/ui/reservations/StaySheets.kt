package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.StayView
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.check_out_without_charge
import com.peakdevcol.project.hotelmanagement.resources.destination_room_number
import com.peakdevcol.project.hotelmanagement.resources.reservation_history
import com.peakdevcol.project.hotelmanagement.resources.reservation_pay
import com.peakdevcol.project.hotelmanagement.resources.stay_arrival_charge
import com.peakdevcol.project.hotelmanagement.resources.stay_change_dates
import com.peakdevcol.project.hotelmanagement.resources.stay_change_room
import com.peakdevcol.project.hotelmanagement.resources.stay_early_title
import com.peakdevcol.project.hotelmanagement.resources.stay_guest_data
import com.peakdevcol.project.hotelmanagement.resources.stay_refund
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskSheet
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import org.jetbrains.compose.resources.stringResource

/** What opens over the stay: a sheet on the phone and a dialog on wide windows, one at a time. */
@Composable
internal fun StaySheets(state: StayState, onIntent: (StayIntent) -> Unit) {
    val view = state.view ?: return
    if (state.isOver) return
    val payment = state.paymentForm
    when {
        payment != null -> StaySheet(stringResource(if (payment.atArrival) Res.string.stay_arrival_charge else Res.string.reservation_pay), view, onIntent) {
            StayPaymentFields(payment, state.payableBalance, state.canConfirmPayment, state.isSaving, onIntent)
        }
        state.refundForm != null -> StaySheet(stringResource(Res.string.stay_refund), view, onIntent) { RefundFields(state, onIntent) }
        state.datesForm != null -> StaySheet(stringResource(Res.string.stay_change_dates), view, onIntent) { StayDatesFields(state, onIntent) }
        state.roomForm != null -> StaySheet(
            title = stringResource(Res.string.stay_change_room),
            view = view,
            onIntent = onIntent,
            footer = { RoomChangeFooter(state, onIntent) },
        ) { RoomChangeFields(state, onIntent) }
        state.checkOutForm?.withoutCharge == true -> StaySheet(stringResource(Res.string.check_out_without_charge), view, onIntent) { WithoutChargeFields(state, onIntent) }
        state.isEarlyNoticeOpen -> StaySheet(stringResource(Res.string.stay_early_title), view, onIntent) { EarlyCheckOutFields(view, onIntent) }
        state.isConfirmingCheckOut -> ConfirmCheckOutDialog(state, onIntent)
        state.panel == StayPanel.HISTORY -> StaySheet(stringResource(Res.string.reservation_history), view, onIntent) {
            ReservationHistorySection(reservation = view.reservation, history = state.history)
        }
        state.panel == StayPanel.GUEST -> StaySheet(stringResource(Res.string.stay_guest_data), view, onIntent) {
            ReservationDetailFields(view.reservation)
            StayFields(view.reservation)
        }
    }
}

@Composable
private fun StaySheet(
    title: String,
    view: StayView,
    onIntent: (StayIntent) -> Unit,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    TaskSheet(
        title = title,
        subtitle = "${view.reservation.guestName} · ${stringResource(Res.string.destination_room_number, view.reservation.roomNumber)}",
        onDismiss = { onIntent(StayIntent.DismissForm) },
        asDialog = LocalWideWindow.current,
        footer = footer,
        content = content,
    )
}
