package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.CheckOutBlocker
import com.peakdevcol.project.hotelmanagement.domain.model.Order
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.formatBogotaDateTime
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.check_out_balance_admin
import com.peakdevcol.project.hotelmanagement.resources.check_out_credit
import com.peakdevcol.project.hotelmanagement.resources.check_out_early
import com.peakdevcol.project.hotelmanagement.resources.check_out_late_question
import com.peakdevcol.project.hotelmanagement.resources.check_out_left_earlier
import com.peakdevcol.project.hotelmanagement.resources.check_out_left_expected
import com.peakdevcol.project.hotelmanagement.resources.check_out_left_later
import com.peakdevcol.project.hotelmanagement.resources.check_out_nights_taken
import com.peakdevcol.project.hotelmanagement.resources.check_out_reason
import com.peakdevcol.project.hotelmanagement.resources.check_out_reason_error
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_nights
import com.peakdevcol.project.hotelmanagement.resources.payment_form_amount
import com.peakdevcol.project.hotelmanagement.resources.payment_form_back
import com.peakdevcol.project.hotelmanagement.resources.payment_form_method
import com.peakdevcol.project.hotelmanagement.resources.refund_amount_help
import com.peakdevcol.project.hotelmanagement.resources.refund_reason
import com.peakdevcol.project.hotelmanagement.resources.refund_reason_error
import com.peakdevcol.project.hotelmanagement.resources.stay_check_out
import com.peakdevcol.project.hotelmanagement.resources.stay_check_out_hint
import com.peakdevcol.project.hotelmanagement.resources.stay_refund
import com.peakdevcol.project.hotelmanagement.ui.currentorders.label
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AmountRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonSize
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.CountStepper
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MoneyField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import kotlin.math.abs
import org.jetbrains.compose.resources.stringResource
import com.peakdevcol.project.hotelmanagement.resources.check_out_charge_and_leave
import com.peakdevcol.project.hotelmanagement.resources.check_out_charge_label
import com.peakdevcol.project.hotelmanagement.resources.check_out_orders_label
import com.peakdevcol.project.hotelmanagement.resources.check_out_stay_label
import com.peakdevcol.project.hotelmanagement.resources.check_out_total_label
import com.peakdevcol.project.hotelmanagement.resources.check_out_without_charge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticCheckRow

/**
 * RF-EST-07 with decisions 9A and 10A of M12 and 3A of its third PR: what leaving now means, what
 * stops it and, for an administrator with something left to pay, the reason.
 */
@Composable
internal fun CheckOutFields(state: StayState, onIntent: (StayIntent) -> Unit) {
    val reservation = state.reservation ?: return
    val departure = state.departure ?: return
    val form = state.checkOutForm ?: return
    val leftOn = form.leftOn
    when {
        leftOn != null -> DepartureDayFields(state = state, reservation = reservation, departure = departure, leftOn = leftOn, onIntent = onIntent)
        departure.stay != reservation.stay -> StayNote(stringResource(Res.string.check_out_early, nightsLabel(departure.stay.nightCount), formatPesos(departure.total)))
        else -> StayNote(stringResource(Res.string.stay_check_out_hint))
    }
    if (state.offersCheckOutCharge) {
        CheckOutChargeFields(state = state, form = form, onIntent = onIntent)
        return
    }
    when (val blocker = state.blocker) {
        is CheckOutBlocker.Credit -> {
            Banner(tone = BannerTone.Warning, message = stringResource(Res.string.check_out_credit, formatPesos(blocker.amount)))
            if (state.canRefund) {
                MajesticButton(text = stringResource(Res.string.stay_refund), onClick = { onIntent(StayIntent.StartRefund) }, style = ButtonStyle.Outline)
            }
        }
        is CheckOutBlocker.Balance -> {
            Banner(tone = BannerTone.Warning, message = stringResource(Res.string.check_out_balance_admin, formatPesos(blocker.amount)))
            MajesticTextField(
                value = form.reason,
                onValueChange = { onIntent(StayIntent.CheckOutReasonChange(it)) },
                label = stringResource(Res.string.check_out_reason),
                error = if (form.error == ReservationError.BlankReason) stringResource(Res.string.check_out_reason_error) else null,
                singleLine = false,
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        null -> Unit
    }
    form.error?.takeUnless { it == ReservationError.BlankReason }?.let { error -> Banner(tone = BannerTone.Danger, message = error.checkOutText()) }
    StayFormButtons(
        confirm = stringResource(Res.string.stay_check_out),
        canConfirm = state.canConfirmCheckOut,
        isSaving = state.isSaving,
        onConfirm = { onIntent(StayIntent.ConfirmCheckOut) },
        onIntent = onIntent,
    )
}

/**
 * Decision of 2026-12-26: the expected day has passed, so the check-out asks which day the guest
 * left. A later day charges the nights after the expected one; an earlier one, fewer.
 */
@Composable
private fun DepartureDayFields(state: StayState, reservation: Reservation, departure: Reservation, leftOn: CalendarDate, onIntent: (StayIntent) -> Unit) {
    StayNote(stringResource(Res.string.check_out_late_question, formatWeekday(reservation.stay.checkOut)))
    CountStepper(
        label = stringResource(Res.string.new_reservation_nights),
        count = departure.stay.nightCount,
        onCountChange = { onIntent(StayIntent.DepartureNightsChange(it)) },
        minimum = 1,
        maximum = state.mostDepartureNights,
    )
    StayNote(departureDayLabel(reservation = reservation, departure = departure, leftOn = leftOn))
}

@Composable
private fun departureDayLabel(reservation: Reservation, departure: Reservation, leftOn: CalendarDate): String {
    val day = formatWeekday(leftOn)
    val extraNights = departure.stay.nightCount - reservation.stay.nightCount
    val difference = formatPesos(abs(departure.total - reservation.total))
    return when {
        extraNights > 0 -> stringResource(Res.string.check_out_left_later, day, nightsLabel(extraNights), difference)
        extraNights < 0 -> stringResource(Res.string.check_out_left_earlier, day, nightsLabel(-extraNights), difference)
        else -> stringResource(Res.string.check_out_left_expected, day)
    }
}

/** A night taken by another reservation stops the late check-out at that day, not the room. */
@Composable
private fun ReservationError.checkOutText(): String =
    if (this is ReservationError.NightsTaken) stringResource(Res.string.check_out_nights_taken, nights.joinToString(", ") { formatWeekday(it) }) else text()

/** The check-out has something to charge, or orders to the room that were left apart and can be charged again. */
private val StayState.offersCheckOutCharge: Boolean
    get() = checkOutForm?.withoutCharge == false && blocker !is CheckOutBlocker.Credit && (checkOutBalance > 0 || view?.unpaidOrders.orEmpty().isNotEmpty())

/**
 * Decisions 1A, 3A and 6A of 2026-12-12 and the one of 2026-12-23: the check-out charges first the
 * balance and the orders to the room, with the method chosen each time. An administrator may still
 * let the guest leave owing the stay, with a reason.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckOutChargeFields(state: StayState, form: CheckOutForm, onIntent: (StayIntent) -> Unit) {
    val orders = state.view?.unpaidOrders.orEmpty()
    val charge = state.checkOutCharge
    if (orders.isNotEmpty()) {
        CheckOutOrders(orders = orders, form = form, enabled = !state.isSaving, onIntent = onIntent)
        if (state.checkOutBalance > 0) AmountRow(label = stringResource(Res.string.check_out_stay_label), amount = state.checkOutBalance)
    }
    if (charge != null) {
        AmountRow(label = stringResource(if (orders.isEmpty()) Res.string.check_out_charge_label else Res.string.check_out_total_label), amount = charge, emphasized = true)
        CheckOutMethod(form = form, onIntent = onIntent)
    }
    form.error?.let { error -> Banner(tone = BannerTone.Danger, message = error.checkOutText()) }
    MajesticButton(
        text = if (charge != null) stringResource(Res.string.check_out_charge_and_leave, formatPesos(charge)) else stringResource(Res.string.stay_check_out),
        onClick = { onIntent(StayIntent.ConfirmCheckOut) },
        size = ButtonSize.Large,
        enabled = state.canConfirmCheckOut,
        loading = state.isSaving,
        maxLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2, Alignment.End)) {
        if (state.byAdministrator && state.checkOutBalance > 0) {
            MajesticButton(
                text = stringResource(Res.string.check_out_without_charge),
                onClick = { onIntent(StayIntent.CheckOutWithoutChargeChange(true)) },
                style = ButtonStyle.Text,
            )
        }
        MajesticButton(text = stringResource(Res.string.payment_form_back), onClick = { onIntent(StayIntent.DismissForm) }, style = ButtonStyle.Text)
    }
}

/**
 * The orders to the room still to be paid, all charged unless one is unchecked: one of an earlier
 * guest, or one the guest pays apart, stays in the current orders as before.
 */
@Composable
private fun CheckOutOrders(orders: List<Order>, form: CheckOutForm, enabled: Boolean, onIntent: (StayIntent) -> Unit) {
    Column {
        FieldLabel(text = stringResource(Res.string.check_out_orders_label))
        orders.forEach { order ->
            MajesticCheckRow(
                title = listOfNotNull(formatPesos(order.totalAmount), order.createdAt?.let(::formatBogotaDateTime)).joinToString(" · "),
                help = order.products.joinToString { "${it.quantity} ${it.name}" },
                checked = order.id !in form.ordersApart,
                onCheckedChange = { onIntent(StayIntent.CheckOutOrderToggle(order.id)) },
                enabled = enabled,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckOutMethod(form: CheckOutForm, onIntent: (StayIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        FieldLabel(text = stringResource(Res.string.payment_form_method))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            PaymentMethod.entries.forEach { method ->
                MajesticChip(text = stringResource(method.label()), selected = form.method == method, onClick = { onIntent(StayIntent.CheckOutMethodSelect(method)) })
            }
        }
    }
}

/** Decision 10A of M12 with 4A of its third PR: an administrator gives back from $1 up to what was paid, with a reason. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RefundFields(state: StayState, onIntent: (StayIntent) -> Unit) {
    val form = state.refundForm ?: return
    val paid = state.reservation?.paidAmount ?: return
    MoneyField(
        digits = form.amountDigits,
        onDigitsChange = { onIntent(StayIntent.RefundAmountChange(it)) },
        label = stringResource(Res.string.payment_form_amount),
        help = stringResource(Res.string.refund_amount_help, formatPesos(paid)),
        error = form.error?.takeUnless { it == ReservationError.BlankReason }?.text(),
        modifier = Modifier.fillMaxWidth(),
    )
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        FieldLabel(text = stringResource(Res.string.payment_form_method))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            PaymentMethod.entries.forEach { method ->
                MajesticChip(text = stringResource(method.label()), selected = form.method == method, onClick = { onIntent(StayIntent.RefundMethodSelect(method)) })
            }
        }
    }
    MajesticTextField(
        value = form.reason,
        onValueChange = { onIntent(StayIntent.RefundReasonChange(it)) },
        label = stringResource(Res.string.refund_reason),
        error = if (form.error == ReservationError.BlankReason) stringResource(Res.string.refund_reason_error) else null,
        singleLine = false,
        minLines = 2,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth(),
    )
    StayFormButtons(
        confirm = stringResource(Res.string.stay_refund),
        canConfirm = state.canConfirmRefund,
        isSaving = state.isSaving,
        onConfirm = { onIntent(StayIntent.ConfirmRefund) },
        onIntent = onIntent,
    )
}

@Composable
internal fun StayFormButtons(confirm: String, canConfirm: Boolean, isSaving: Boolean, onConfirm: () -> Unit, onIntent: (StayIntent) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2, Alignment.End)) {
        MajesticButton(text = stringResource(Res.string.payment_form_back), onClick = { onIntent(StayIntent.DismissForm) }, style = ButtonStyle.Text)
        MajesticButton(text = confirm, onClick = onConfirm, enabled = canConfirm, loading = isSaving)
    }
}

@Composable
internal fun StayNote(text: String) {
    Text(text = text, style = MajesticTheme.typography.body, color = MajesticTheme.colors.ink, maxLines = 4, overflow = TextOverflow.Ellipsis)
}
