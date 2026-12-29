package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.order_charge_title
import com.peakdevcol.project.hotelmanagement.resources.payment_form_amount
import com.peakdevcol.project.hotelmanagement.resources.payment_form_amount_help
import com.peakdevcol.project.hotelmanagement.resources.payment_form_back
import com.peakdevcol.project.hotelmanagement.resources.payment_form_method
import com.peakdevcol.project.hotelmanagement.resources.reservation_pay
import com.peakdevcol.project.hotelmanagement.resources.stay_balance
import com.peakdevcol.project.hotelmanagement.resources.stay_paid
import com.peakdevcol.project.hotelmanagement.resources.stay_payment_lodging
import com.peakdevcol.project.hotelmanagement.resources.stay_payment_orders
import com.peakdevcol.project.hotelmanagement.resources.stay_payment_orders_hint
import com.peakdevcol.project.hotelmanagement.resources.stay_settled
import com.peakdevcol.project.hotelmanagement.ui.currentorders.label
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AmountRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AmountText
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MoneyField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.stringResource
import com.peakdevcol.project.hotelmanagement.resources.stay_arrival_charge_later

/** RF-EST-09: what the guest has paid and what is left, under the total of the stay. */
@Composable
internal fun StayBalanceRows(reservation: Reservation) {
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        AmountRow(label = stringResource(Res.string.stay_paid), amount = reservation.paidAmount)
        if (reservation.balance > 0) {
            AmountRow(label = stringResource(Res.string.stay_balance), amount = reservation.balance, emphasized = true)
        } else {
            Settled()
        }
    }
}

/** Decision 2A of the second PR of M12: the balance next to each guest of a list, so it is charged before the check-out. */
@Composable
internal fun StayBalanceTrailing(due: Long) {
    if (due <= 0) {
        Settled()
        return
    }
    Column(horizontalAlignment = Alignment.End) {
        Text(text = stringResource(Res.string.stay_balance), style = MajesticTheme.typography.caption, color = MajesticTheme.colors.inkMuted, maxLines = 1)
        AmountText(
            amount = due,
            style = MajesticTheme.typography.label.copy(fontSize = MajesticTheme.typography.bodyLarge.fontSize, fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
private fun Settled() {
    Text(text = stringResource(Res.string.stay_settled), style = MajesticTheme.typography.label, color = MajesticTheme.colors.success, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/**
 * RF-EST-09 with decisions 7A of M12 and 1A of its second PR: the amount, from $1 up to the
 * balance, and the method, chosen each time. There is no tip. With orders to the room, they are
 * charged with it unless they are left apart, as in the check-out (decision of 2026-12-29).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StayPaymentFields(state: StayState, onIntent: (StayIntent) -> Unit) {
    val form = state.paymentForm ?: return
    val withOrders = state.payableOrders.isNotEmpty()
    // With orders, an error may be of any of them, so it does not go under the amount of the lodging.
    if (withOrders) form.error?.let { error -> Banner(tone = BannerTone.Danger, message = error.text()) }
    if (state.payableBalance > 0 || !withOrders) {
        MoneyField(
            digits = form.amountDigits,
            onDigitsChange = { onIntent(StayIntent.PaymentAmountChange(it)) },
            label = stringResource(if (withOrders) Res.string.stay_payment_lodging else Res.string.payment_form_amount),
            help = stringResource(Res.string.payment_form_amount_help, formatPesos(state.payableBalance)),
            error = if (withOrders) null else form.error?.text(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (withOrders) PaymentOrders(state, form, onIntent)
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        FieldLabel(text = stringResource(Res.string.payment_form_method))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            PaymentMethod.entries.forEach { method ->
                MajesticChip(text = stringResource(method.label()), selected = form.method == method, onClick = { onIntent(StayIntent.PaymentMethodSelect(method)) })
            }
        }
    }
    // The amount can take the whole width of a narrow phone, so the buttons go on two lines there.
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
    ) {
        MajesticButton(
            text = stringResource(if (form.atArrival) Res.string.stay_arrival_charge_later else Res.string.payment_form_back),
            onClick = { onIntent(StayIntent.DismissForm) },
            style = ButtonStyle.Text,
        )
        MajesticButton(
            text = if (withOrders) stringResource(Res.string.order_charge_title, formatPesos(state.paymentTotal)) else stringResource(Res.string.reservation_pay),
            onClick = { onIntent(StayIntent.ConfirmPayment) },
            enabled = state.canConfirmPayment,
            loading = state.isSaving,
        )
    }
}

@Composable
private fun PaymentOrders(state: StayState, form: StayPaymentForm, onIntent: (StayIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        FieldLabel(text = stringResource(Res.string.stay_payment_orders))
        state.payableOrders.forEach { order ->
            OrderCheckRow(
                order = order,
                checked = order.id !in form.ordersApart,
                enabled = !state.isSaving,
                onToggle = { onIntent(StayIntent.PaymentOrderToggle(order.id)) },
            )
        }
        Text(
            text = stringResource(Res.string.stay_payment_orders_hint),
            style = MajesticTheme.typography.caption,
            color = MajesticTheme.colors.inkMuted,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
