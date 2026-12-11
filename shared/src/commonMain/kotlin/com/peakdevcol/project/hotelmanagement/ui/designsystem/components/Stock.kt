package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.DrawableResource

/** How the stock of a product reads at a glance (RF-INV-05 and RF-INV-10). */
enum class StockLevel {
    Normal,

    /** At or below its minimum. */
    Low,

    /** Zero or less: sold beyond what was counted. */
    Out,
}

/**
 * The stock of a product on a pill. Each level has its own icon, so it is not told by the color
 * alone.
 */
@Composable
fun StockBadge(text: String, level: StockLevel, modifier: Modifier = Modifier) {
    val (icon, container, content) = level.look()
    Badge(text = text, icon = icon, container = container, content = content, modifier = modifier)
}

/** The color of a line of text about the stock, like "Quedan 4" on a product tile. */
@Composable
fun StockLevel.textColor(): Color = when (this) {
    StockLevel.Normal -> MajesticTheme.colors.inkMuted
    StockLevel.Low -> MajesticTheme.colors.warning
    StockLevel.Out -> MajesticTheme.colors.danger
}

@Composable
private fun StockLevel.look(): Triple<DrawableResource, Color, Color> {
    val colors = MajesticTheme.colors
    return when (this) {
        StockLevel.Normal -> Triple(MajesticIcons.inventory, colors.surfaceSunken, colors.inkMuted)
        StockLevel.Low -> Triple(MajesticIcons.warning, colors.warningSoft, colors.warning)
        StockLevel.Out -> Triple(MajesticIcons.error, colors.dangerSoft, colors.danger)
    }
}
