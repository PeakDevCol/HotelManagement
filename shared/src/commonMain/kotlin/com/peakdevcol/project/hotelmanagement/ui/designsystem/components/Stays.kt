package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.account_concept
import com.peakdevcol.project.hotelmanagement.resources.account_line_units
import com.peakdevcol.project.hotelmanagement.resources.account_price
import com.peakdevcol.project.hotelmanagement.resources.account_quantity
import com.peakdevcol.project.hotelmanagement.resources.account_total
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticRadius
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.stringResource

/** With the letter at 100 %, the narrowest space where the four columns of an [AccountTable] fit. */
private val AccountTableMinWidth: Dp = 480.dp
private val AccountQuantityWidth: Dp = 72.dp
private val AccountAmountWidth: Dp = 112.dp

/** How near the departure of a guest is. */
enum class DepartureTiming { AHEAD, TODAY, OVERDUE }

/** When the guest leaves, like "Sale hoy". */
@Composable
fun DepartureBadge(text: String, timing: DepartureTiming, modifier: Modifier = Modifier) {
    val colors = MajesticTheme.colors
    val (container, content) = when (timing) {
        DepartureTiming.AHEAD -> colors.surfaceSunken to colors.inkMuted
        DepartureTiming.TODAY -> colors.warningSoft to colors.warning
        DepartureTiming.OVERDUE -> colors.dangerSoft to colors.danger
    }
    Badge(text = text, icon = MajesticIcons.logOut, container = container, content = content, modifier = modifier)
}

/** One line of an account: with [quantity] and [unitPrice], how the [total] is made. A negative total is what was paid. */
data class AccountLine(val concept: String, val total: Long, val quantity: Int? = null, val unitPrice: Long? = null)

/** The lines of an account, in four columns where they fit and otherwise with the quantity and the price below the concept. */
@Composable
fun AccountTable(lines: List<AccountLine>, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val fontScale = LocalDensity.current.fontScale
        val inColumns = maxWidth >= AccountTableMinWidth * fontScale
        Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3)) {
            if (inColumns) AccountTableHeader(fontScale)
            lines.forEach { line ->
                if (inColumns) {
                    AccountTableRow(line, fontScale)
                    HorizontalDivider(thickness = 1.dp, color = MajesticTheme.colors.line)
                } else {
                    AccountRow(label = line.concept, amount = line.total, supporting = line.unitsLabel())
                }
            }
        }
    }
}

@Composable
private fun AccountLine.unitsLabel(): String? {
    val quantity = quantity ?: return null
    val price = unitPrice ?: return null
    return stringResource(Res.string.account_line_units, quantity, formatPesos(price)).takeIf { quantity > 1 }
}

@Composable
private fun AccountTableHeader(fontScale: Float) {
    Row(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        SectionLabel(text = stringResource(Res.string.account_concept), modifier = Modifier.weight(1f))
        AccountHeaderCell(stringResource(Res.string.account_quantity), AccountQuantityWidth * fontScale)
        AccountHeaderCell(stringResource(Res.string.account_price), AccountAmountWidth * fontScale)
        AccountHeaderCell(stringResource(Res.string.account_total), AccountAmountWidth * fontScale)
    }
}

@Composable
private fun AccountHeaderCell(text: String, width: Dp) {
    Text(
        text = text.uppercase(),
        style = MajesticTheme.typography.overline,
        color = MajesticTheme.colors.inkMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.End,
        modifier = Modifier.width(width),
    )
}

@Composable
private fun AccountTableRow(line: AccountLine, fontScale: Float) {
    val style = MajesticTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum")
    Row(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalAlignment = Alignment.CenterVertically) {
        Text(text = line.concept, style = style, color = MajesticTheme.colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(
            text = line.quantity?.toString().orEmpty(),
            style = style,
            color = MajesticTheme.colors.ink,
            maxLines = 1,
            textAlign = TextAlign.End,
            modifier = Modifier.width(AccountQuantityWidth * fontScale),
        )
        AutoSizeText(
            text = line.unitPrice?.let(::formatPesos).orEmpty(),
            style = style,
            color = MajesticTheme.colors.ink,
            minFontSize = 12.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.width(AccountAmountWidth * fontScale),
        )
        AmountText(amount = line.total, style = style, color = line.total.accountColor(), minFontSize = 12.sp, modifier = Modifier.width(AccountAmountWidth * fontScale))
    }
}

/** What was paid goes in green, so it does not read as one more charge. */
@Composable
private fun Long.accountColor() = if (this < 0) MajesticTheme.colors.success else MajesticTheme.colors.ink

/** One line of an account where there is no room for columns. The [muted] one informs and does not add up. */
@Composable
fun AccountRow(label: String, amount: Long, modifier: Modifier = Modifier, supporting: String? = null, muted: Boolean = false) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    val style = if (muted) typography.body else typography.bodyLarge
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3), verticalAlignment = Alignment.CenterVertically) {
        AccountConcept(label = label, supporting = supporting, muted = muted, modifier = Modifier.weight(1f))
        AmountText(amount = amount, style = style.copy(fontFeatureSettings = "tnum"), color = if (muted) colors.inkMuted else amount.accountColor(), minFontSize = 12.sp)
    }
}

/** A line of an account that can be left aside, like an order to the room that is not charged with the stay. */
@Composable
fun AccountCheckRow(
    label: String,
    amount: Long,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    enabled: Boolean = true,
) {
    val colors = MajesticTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MajesticSizes.control)
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange),
        horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = CheckboxDefaults.colors(checkedColor = colors.primary, uncheckedColor = colors.lineStrong, checkmarkColor = colors.onPrimary),
        )
        AccountConcept(label = label, supporting = supporting, muted = !checked, modifier = Modifier.weight(1f))
        AmountText(
            amount = amount,
            style = MajesticTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
            color = if (checked) colors.ink else colors.inkMuted,
            minFontSize = 12.sp,
        )
    }
}

@Composable
private fun AccountConcept(label: String, supporting: String?, muted: Boolean, modifier: Modifier = Modifier) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    Column(modifier = modifier) {
        Text(text = label, style = if (muted) typography.body else typography.bodyLarge, color = if (muted) colors.inkMuted else colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (supporting != null) Text(text = supporting, style = typography.caption, color = colors.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Two or three actions that stay in sight, side by side, each with its icon over its name. */
@Composable
fun ActionTiles(actions: List<GridAction>, modifier: Modifier = Modifier) {
    val colors = MajesticTheme.colors
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        actions.forEach { action ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 64.dp)
                    .clip(RoundedCornerShape(MajesticRadius.medium))
                    .background(colors.surfaceSunken)
                    .clickable(role = Role.Button, onClick = action.onClick)
                    .padding(horizontal = MajesticSpacing.space1, vertical = MajesticSpacing.space2),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1, Alignment.CenterVertically),
            ) {
                MajesticIcon(icon = action.icon, contentDescription = null, tint = colors.ink)
                Text(
                    text = action.text,
                    style = MajesticTheme.typography.caption.copy(fontWeight = MajesticTheme.typography.label.fontWeight),
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** The main action of a screen on the phone, always at hand under what scrolls. */
@Composable
fun BottomActionBar(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = MajesticTheme.colors
    Column(modifier = modifier.fillMaxWidth().background(colors.surfaceRaised)) {
        HorizontalDivider(thickness = 1.dp, color = colors.line)
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = MajesticSpacing.space4, vertical = MajesticSpacing.space3),
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
            content = content,
        )
    }
}
