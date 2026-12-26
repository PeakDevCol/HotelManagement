package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticRadius
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.DrawableResource

/** The narrowest a button of an [ActionGrid] gets with the letter at 100 %: two side by side on a common phone. */
private val ActionMinWidth: Dp = 148.dp

/** The facts of a detail in one sunken block, one [FactRow] each, like who is in a room and its last cleaning. */
@Composable
fun FactGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MajesticTheme.colors.surfaceSunken, RoundedCornerShape(MajesticRadius.large))
            .padding(MajesticSpacing.space4),
        verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
        content = content,
    )
}

/**
 * A fact with its icon and, below, what explains it. The [action] is a small correction of the
 * fact, like marking a room clean; it goes below when the line has no room for both.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FactRow(
    icon: DrawableResource,
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    danger: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = MajesticTheme.colors
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3), verticalAlignment = Alignment.CenterVertically) {
        MajesticIcon(icon = icon, contentDescription = null, tint = if (danger) colors.danger else colors.inkMuted)
        FlowRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(text = title, style = MajesticTheme.typography.bodyLarge, color = if (danger) colors.danger else colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (supporting != null) {
                    Text(text = supporting, style = MajesticTheme.typography.body, color = colors.inkMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
            action?.invoke()
        }
    }
}

/** What a guest owes: the [amount] large and, below the [label], what it is made of. */
@Composable
fun AmountDueRow(label: String, supporting: String, amount: Long, modifier: Modifier = Modifier) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = typography.bodyLarge, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = supporting, style = typography.caption, color = colors.inkMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        AmountText(amount = amount, style = typography.headline.copy(fontFeatureSettings = "tnum"), color = colors.ink, minFontSize = 12.sp, modifier = Modifier.weight(1f))
    }
}

/** A supporting action of an [ActionGrid]. */
data class GridAction(val text: String, val icon: DrawableResource, val onClick: () -> Unit)

/** The supporting actions of a detail, two by two, or one below the other where two do not fit. */
@Composable
fun ActionGrid(actions: List<GridAction>, modifier: Modifier = Modifier) {
    TileGrid(items = actions, minTileWidth = ActionMinWidth, modifier = modifier, spacing = MajesticSpacing.space2) { action ->
        MajesticButton(
            text = action.text,
            onClick = action.onClick,
            style = ButtonStyle.Outline,
            size = ButtonSize.Compact,
            icon = action.icon,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
