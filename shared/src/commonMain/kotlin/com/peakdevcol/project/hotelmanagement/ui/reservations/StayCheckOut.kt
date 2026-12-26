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
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.StayView
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.check_out_balance_admin
import com.peakdevcol.project.hotelmanagement.resources.check_out_credit
import com.peakdevcol.project.hotelmanagement.resources.check_out_late_question
import com.peakdevcol.project.hotelmanagement.resources.check_out_left_earlier
import com.peakdevcol.project.hotelmanagement.resources.check_out_left_expected
import com.peakdevcol.project.hotelmanagement.resources.check_out_left_later
import com.peakdevcol.project.hotelmanagement.resources.check_out_nights_taken
import com.peakdevcol.project.hotelmanagement.resources.check_out_orders_left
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
import com.peakdevcol.project.hotelmanagement.resources.stay_confirm_message
import com.peakdevcol.project.hotelmanagement.resources.stay_confirm_orders_left
import com.peakdevcol.project.hotelmanagement.resources.stay_confirm_title
import com.peakdevcol.project.hotelmanagement.resources.stay_departure_day
import com.peakdevcol.project.hotelmanagement.resources.stay_early_continue
import com.peakdevcol.project.hotelmanagement.resources.stay_early_message
import com.peakdevcol.project.hotelmanagement.resources.stay_early_same_total
import com.peakdevcol.project.hotelmanagement.resources.stay_early_total
import com.peakdevcol.project.hotelmanagement.resources.stay_refund
import com.peakdevcol.project.hotelmanagement.ui.currentorders.label
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ConfirmDialog
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.CountStepper
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MoneyField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import kotlin.math.abs
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Over the account, what decides it: the day the guest left when the expected one has passed, and
 * what is to be refunded when they paid more than the stay costs (decision 10A of M12).
 */
@Composable
internal fun DepartureCard(state: StayState, onIntent: (StayIntent) -> Unit) {
    val reservation = state.reservation ?: return
    val departure = state.departure ?: return
    val leftOn = state.checkOutForm?.leftOn
    if (leftOn != null) {
        SectionCard(title = stringResource(Res.string.stay_departure_day)) {
            DepartureDayFields(state = state, reservation = reservation, departure = departure, leftOn = leftOn, onIntent = onIntent)
        }
    }
    val credit = state.creditToRefund
    if (credit > 0) {
        Banner(
            tone = BannerTone.Warning,
            message = stringResource(Res.string.check_out_credit, formatPesos(credit)),
        )
        if (state.canRefund) {
            MajesticButton(text = stringResource(Res.string.stay_refund), onClick = { onIntent(StayIntent.StartRefund) }, style = ButtonStyle.Outline, modifier = Modifier.fillMaxWidth())
        }
    }
}

/**
 * Decision of 2026-12-25: the expected day has passed, so the check-out asks which day the guest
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
internal fun ReservationError.checkOutText(): String =
    if (this is ReservationError.NightsTaken) stringResource(Res.string.check_out_nights_taken, nights.joinToString(", ") { formatWeekday(it) }) else text()


/** Decision 9A of M12: what changes when a guest who was expected to stay leaves today, before showing the charge. */
@Composable
internal fun EarlyCheckOutFields(view: StayView, onIntent: (StayIntent) -> Unit) {
    val reservation = view.reservation
    val departure = view.departure
    StayNote(stringResource(Res.string.stay_early_message, formatWeekday(reservation.stay.checkOut), nightsLabel(departure.stay.nightCount)))
    StayNote(
        if (departure.total == reservation.total) {
            stringResource(Res.string.stay_early_same_total)
        } else {
            stringResource(Res.string.stay_early_total, formatPesos(reservation.total), formatPesos(departure.total))
        },
    )
    StayFormButtons(
        confirm = stringResource(Res.string.stay_early_continue),
        canConfirm = true,
        isSaving = false,
        onConfirm = { onIntent(StayIntent.ConfirmEarlyCheckOut) },
        onIntent = onIntent,
    )
}

/** Decision 6A of 2026-12-12: an administrator lets the guest leave owing the stay, with a reason. The orders are not charged either. */
@Composable
internal fun WithoutChargeFields(state: StayState, onIntent: (StayIntent) -> Unit) {
    val form = state.checkOutForm ?: return
    val view = state.view ?: return
    val orders = view.unpaidOrders
    Banner(tone = BannerTone.Warning, message = stringResource(Res.string.check_out_balance_admin, formatPesos(state.checkOutBalance)))
    if (orders.isNotEmpty()) {
        Banner(
            tone = BannerTone.Warning,
            message = pluralStringResource(Res.plurals.check_out_orders_left, orders.size, orders.size, view.reservation.roomNumber, formatPesos(orders.sumOf { it.totalAmount })),
        )
    }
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
    form.error?.takeUnless { it == ReservationError.BlankReason }?.let { error -> Banner(tone = BannerTone.Danger, message = error.checkOutText()) }
    StayFormButtons(
        confirm = stringResource(Res.string.stay_check_out),
        canConfirm = state.canConfirmCheckOut,
        isSaving = state.isSaving,
        onConfirm = { onIntent(StayIntent.ConfirmCheckOut) },
        onIntent = onIntent,
    )
}

/** Without a method to choose, one touch would end the stay, so it is asked first. */
@Composable
internal fun ConfirmCheckOutDialog(state: StayState, onIntent: (StayIntent) -> Unit) {
    val view = state.view ?: return
    val orders = view.unpaidOrders
    val message = stringResource(Res.string.stay_confirm_message, view.reservation.roomNumber)
    val ordersLeft = if (orders.isEmpty()) null else pluralStringResource(Res.plurals.stay_confirm_orders_left, orders.size, orders.size, formatPesos(orders.sumOf { it.totalAmount }))
    ConfirmDialog(
        title = stringResource(Res.string.stay_confirm_title, view.reservation.guestName),
        message = listOfNotNull(message, ordersLeft).joinToString(" "),
        confirmText = stringResource(Res.string.stay_check_out),
        dismissText = stringResource(Res.string.payment_form_back),
        onConfirm = { onIntent(StayIntent.ConfirmCheckOut) },
        onDismiss = { onIntent(StayIntent.DismissForm) },
    )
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
