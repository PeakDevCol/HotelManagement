package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.peakdevcol.project.hotelmanagement.domain.model.Order
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.StayAccount
import com.peakdevcol.project.hotelmanagement.domain.model.StayAccountPayment
import com.peakdevcol.project.hotelmanagement.domain.model.StayView
import com.peakdevcol.project.hotelmanagement.domain.model.formatDayAndMonth
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.domain.model.operationalDateOf
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.check_out_charge_and_leave
import com.peakdevcol.project.hotelmanagement.resources.reservation_pay
import com.peakdevcol.project.hotelmanagement.resources.reservation_tax
import com.peakdevcol.project.hotelmanagement.resources.stay_account
import com.peakdevcol.project.hotelmanagement.resources.stay_account_lodging
import com.peakdevcol.project.hotelmanagement.resources.stay_account_order
import com.peakdevcol.project.hotelmanagement.resources.stay_account_order_undated
import com.peakdevcol.project.hotelmanagement.resources.stay_account_paid_cash
import com.peakdevcol.project.hotelmanagement.resources.stay_account_paid_transfer
import com.peakdevcol.project.hotelmanagement.resources.stay_account_refund
import com.peakdevcol.project.hotelmanagement.resources.stay_amount_credit
import com.peakdevcol.project.hotelmanagement.resources.stay_amount_due
import com.peakdevcol.project.hotelmanagement.resources.stay_check_out
import com.peakdevcol.project.hotelmanagement.resources.stay_check_out_today
import com.peakdevcol.project.hotelmanagement.resources.stay_early_cancel
import com.peakdevcol.project.hotelmanagement.resources.stay_method_missing
import com.peakdevcol.project.hotelmanagement.resources.stay_method_question
import com.peakdevcol.project.hotelmanagement.resources.stay_paid
import com.peakdevcol.project.hotelmanagement.resources.stay_partial_payment_long
import com.peakdevcol.project.hotelmanagement.resources.stay_refund_first
import com.peakdevcol.project.hotelmanagement.resources.stay_room_left_free
import com.peakdevcol.project.hotelmanagement.resources.stay_settled
import com.peakdevcol.project.hotelmanagement.ui.currentorders.label
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AccountCheckRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AccountLine
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AccountRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AccountTable
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AmountText
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonSize
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SegmentedControl
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.stringResource

/** RF-EST-09: the account on the phone, with each order to the room that the check-out can leave aside, and the one figure. */
@Composable
internal fun StayAccountCard(state: StayState, onIntent: (StayIntent) -> Unit) {
    val account = state.account ?: return
    SectionCard(title = stringResource(Res.string.stay_account)) {
        AccountTable(lines = listOf(account.lodgingLine()))
        StayOrders(state = state, onIntent = onIntent)
        if (account.taxAmount > 0) AccountRow(label = stringResource(Res.string.reservation_tax), amount = account.taxAmount, muted = true)
        if (account.payments.isNotEmpty()) AccountTable(lines = account.payments.map { it.line() })
        HorizontalDivider(thickness = 1.dp, color = MajesticTheme.colors.line)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3)) {
            Text(text = state.figureLabel(), style = MajesticTheme.typography.title, color = MajesticTheme.colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            AmountText(amount = state.figure, style = MajesticTheme.typography.display.copy(fontFeatureSettings = "tnum"), color = MajesticTheme.colors.ink, modifier = Modifier.weight(2f))
        }
    }
}

/** The account where there is room for its detail: the products of the orders that are charged, one by one. */
@Composable
internal fun StayAccountTable(state: StayState) {
    val account = state.account ?: return
    val products = account.orders.flatMap { it.products }.map { AccountLine(concept = it.name, total = it.unitPrice * it.quantity, quantity = it.quantity, unitPrice = it.unitPrice) }
    SectionCard(title = stringResource(Res.string.stay_account)) {
        AccountTable(lines = listOf(account.lodgingLine()) + products + account.payments.map { it.line() })
        if (account.taxAmount > 0) AccountRow(label = stringResource(Res.string.reservation_tax), amount = account.taxAmount, muted = true)
    }
}

/** What is charged, how it is paid and the button, beside the account. */
@Composable
internal fun StayChargePanel(view: StayView, state: StayState, onIntent: (StayIntent) -> Unit) {
    SectionCard {
        Column {
            SectionLabel(text = state.figureLabel())
            AmountText(
                amount = state.figure,
                style = MajesticTheme.typography.display.copy(fontFeatureSettings = "tnum"),
                color = MajesticTheme.colors.ink,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (view.unpaidOrders.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3)) { StayOrders(state = state, onIntent = onIntent) }
        if (state.checkOutCharge != null) StayMethod(state = state, onIntent = onIntent)
        StayMainAction(state = state, onIntent = onIntent)
        if (state.canPay && !state.isStayingOn) {
            MajesticButton(
                text = stringResource(Res.string.stay_partial_payment_long),
                onClick = { onIntent(StayIntent.StartPayment) },
                style = ButtonStyle.Text,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * RF-EST-07 with the decision of 2026-12-23: every order to the room is charged unless it is left
 * aside, like one of an earlier guest. While the guest stays there is nothing to choose.
 */
@Composable
private fun StayOrders(state: StayState, onIntent: (StayIntent) -> Unit) {
    state.view?.unpaidOrders.orEmpty().forEach { order ->
        val form = state.checkOutForm
        if (form == null || state.creditToRefund > 0) {
            AccountRow(label = order.accountLabel(), amount = order.totalAmount, supporting = order.productsLine())
        } else {
            OrderCheckRow(
                order = order,
                checked = order.id !in form.ordersApart,
                enabled = !state.isSaving,
                onToggle = { onIntent(StayIntent.CheckOutOrderToggle(order.id)) },
            )
        }
    }
}

/** An order to the room that is charged with the check-out or with a payment, unless it is left aside. */
@Composable
internal fun OrderCheckRow(order: Order, checked: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    AccountCheckRow(
        label = order.accountLabel(),
        amount = order.totalAmount,
        supporting = order.productsLine(),
        checked = checked,
        onCheckedChange = { onToggle() },
        enabled = enabled,
    )
}

@Composable
private fun Order.accountLabel(): String = createdAt?.let { stringResource(Res.string.stay_account_order, formatDayAndMonth(operationalDateOf(it, dayStartMinutes = 0))) }
    ?: stringResource(Res.string.stay_account_order_undated)

private fun Order.productsLine(): String = products.joinToString { "${it.quantity} ${it.name}" }

/** Decision 3A of 2026-12-12: the method is chosen each time, without one already marked. */
@Composable
internal fun StayMethod(state: StayState, onIntent: (StayIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        FieldLabel(text = stringResource(Res.string.stay_method_question))
        SegmentedControl(
            options = PaymentMethod.entries,
            selected = state.checkOutForm?.method,
            onSelect = { onIntent(StayIntent.CheckOutMethodSelect(it)) },
            label = { stringResource(it.label()) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * The one main button: to charge and check out a guest who leaves, or to register a payment of one
 * who stays, so a check-out is never one touch away by mistake.
 */
@Composable
internal fun StayMainAction(state: StayState, onIntent: (StayIntent) -> Unit) {
    if (state.isStayingOn) StayingOnActions(state, onIntent) else LeavingActions(state, onIntent)
}

@Composable
private fun StayingOnActions(state: StayState, onIntent: (StayIntent) -> Unit) {
    if (state.canPay) {
        MajesticButton(
            text = stringResource(Res.string.reservation_pay),
            onClick = { onIntent(StayIntent.StartPayment) },
            size = ButtonSize.Large,
            icon = MajesticIcons.payments,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    MajesticButton(
        text = stringResource(Res.string.stay_check_out_today),
        onClick = { onIntent(StayIntent.StartCheckOut) },
        style = ButtonStyle.Outline,
        icon = MajesticIcons.logOut,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun LeavingActions(state: StayState, onIntent: (StayIntent) -> Unit) {
    val form = state.checkOutForm ?: return
    val room = state.reservation?.roomNumber ?: return
    val charge = state.checkOutCharge
    if (!form.withoutCharge) form.error?.let { error -> Banner(tone = BannerTone.Danger, message = error.checkOutText()) }
    MajesticButton(
        text = if (charge != null) stringResource(Res.string.check_out_charge_and_leave, formatPesos(charge)) else stringResource(Res.string.stay_check_out),
        onClick = { onIntent(StayIntent.ConfirmCheckOut) },
        size = ButtonSize.Large,
        enabled = state.canConfirmCheckOut || state.isSaving,
        loading = state.isSaving,
        maxLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
    ActionHint(
        when {
            state.creditToRefund > 0 -> stringResource(Res.string.stay_refund_first)
            charge != null && form.method == null -> stringResource(Res.string.stay_method_missing)
            else -> stringResource(Res.string.stay_room_left_free, room)
        },
    )
    if (form.early) {
        MajesticButton(
            text = stringResource(Res.string.stay_early_cancel),
            onClick = { onIntent(StayIntent.CancelEarlyCheckOut) },
            style = ButtonStyle.Text,
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ActionHint(text: String) {
    Text(
        text = text,
        style = MajesticTheme.typography.caption,
        color = MajesticTheme.colors.inkMuted,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

private val StayState.figure: Long get() = if (creditToRefund > 0) creditToRefund else amountDue

@Composable
private fun StayState.figureLabel(): String = stringResource(
    when {
        creditToRefund > 0 -> Res.string.stay_amount_credit
        amountDue == 0L -> Res.string.stay_settled
        else -> Res.string.stay_amount_due
    },
)

@Composable
private fun StayAccount.lodgingLine() = AccountLine(
    concept = stringResource(Res.string.stay_account_lodging, nightsLabel(lodging.stay.nightCount)),
    total = lodging.total,
    quantity = lodging.stay.nightCount,
    unitPrice = lodging.nightlyRates.distinct().singleOrNull(),
)

@Composable
private fun StayAccountPayment.line(): AccountLine {
    val on = day?.let(::formatDayAndMonth)
    val concept = when {
        on == null -> stringResource(Res.string.stay_paid)
        amount < 0 -> stringResource(Res.string.stay_account_refund, on)
        method == PaymentMethod.TRANSFER -> stringResource(Res.string.stay_account_paid_transfer, on)
        else -> stringResource(Res.string.stay_account_paid_cash, on)
    }
    return AccountLine(concept = concept, total = -amount)
}
