package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.calendar_block_label
import com.peakdevcol.project.hotelmanagement.resources.calendar_legend_confirmed
import com.peakdevcol.project.hotelmanagement.resources.calendar_legend_in_house
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticRadius
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** A column of the occupancy grid: one day. */
data class OccupancyDay(
    /** "lun". */
    val weekday: String,
    /** "22". */
    val day: String,
    val isToday: Boolean = false,
    /** A night that is over cannot be reserved. */
    val isPast: Boolean = false,
)

/** How a bar reads: a stay to come, or a guest who is in the hotel. */
enum class OccupancyTone {
    Confirmed,
    InHouse,

    /** RF-MAN-03: the room is blocked for maintenance. */
    Maintenance,
}

/** Something that holds the nights of a row from [firstColumn] to [lastColumn], both included. */
data class OccupancyBar(
    val id: String,
    val label: String,
    /** What a screen reader says: who and which days. */
    val description: String,
    val firstColumn: Int,
    val lastColumn: Int,
    val tone: OccupancyTone,
    /** It started before the first day shown, so its start is straight. */
    val continuesBefore: Boolean = false,
    /** It goes on after the last day shown, so its end is straight. */
    val continuesAfter: Boolean = false,
)

/** A row of the occupancy grid: a room and what holds its nights. */
data class OccupancyRow(
    val id: String,
    /** "1204". */
    val title: String,
    /** The type of the room. */
    val subtitle: String?,
    val bars: List<OccupancyBar>,
)

/** The last row of the grid, always in sight: a [title] and a value for each day, blank when there is nothing to say. */
data class OccupancyFooter(val title: String, val values: List<String>)

private val NightMinWidth = MajesticSizes.control
private val RowHeight = MajesticSizes.controlLarge
private val RoomColumnWidth = 96.dp

/**
 * RF-RES-04: rooms by day, each stay as a bar. The rooms stay on the left and the days slide
 * sideways, starting at [firstShownColumn], like today, unless they all fit: then they share the
 * width. Every night and every bar is at least 48 dp, so each one is touched. A free night that is not over calls [onFreeNightClick];
 * [freeNightDescription] says which, for screen readers.
 */
@Composable
fun OccupancyGrid(
    days: List<OccupancyDay>,
    rows: List<OccupancyRow>,
    onBarClick: (barId: String) -> Unit,
    onFreeNightClick: (rowId: String, column: Int) -> Unit,
    freeNightDescription: @Composable (row: OccupancyRow, column: Int) -> String,
    modifier: Modifier = Modifier,
    firstShownColumn: Int = 0,
    footer: OccupancyFooter? = null,
) {
    val nightsScroll = rememberScrollState()
    BoxWithConstraints(modifier = modifier) {
        val nightWidth = nightWidthFor(days.size)
        val density = LocalDensity.current
        // Again when the room for the days changes, like turning the phone, so the column stays in sight.
        LaunchedEffect(days, firstShownColumn, nightsScroll.maxValue) {
            nightsScroll.scrollTo(with(density) { (nightWidth * firstShownColumn).roundToPx() })
        }
        Column {
            Row(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Column(modifier = Modifier.width(RoomColumnWidth)) {
                    Box(Modifier.size(RoomColumnWidth, RowHeight).border(0.5.dp, MajesticTheme.colors.line))
                    rows.forEach { row -> RoomCell(row) }
                }
                Column(modifier = Modifier.horizontalScroll(nightsScroll)) {
                    Row { days.forEach { day -> DayHeader(day, nightWidth) } }
                    rows.forEach { row -> NightsRow(row, days, nightWidth, onBarClick, onFreeNightClick, freeNightDescription) }
                }
            }
            if (footer != null) FooterRow(footer, days, nightWidth, nightsScroll)
        }
    }
}

// In whole pixels, so rounding each night never leaves a pixel to slide.
@Composable
private fun BoxWithConstraintsScope.nightWidthFor(nights: Int): Dp = with(LocalDensity.current) {
    val room = constraints.maxWidth - RoomColumnWidth.roundToPx()
    maxOf(NightMinWidth, (room / nights.coerceAtLeast(1)).toDp())
}

@Composable
private fun FooterRow(footer: OccupancyFooter, days: List<OccupancyDay>, nightWidth: Dp, nightsScroll: ScrollState) {
    val colors = MajesticTheme.colors
    Row(modifier = Modifier.background(colors.surfaceRaised)) {
        Box(
            modifier = Modifier.size(RoomColumnWidth, RowHeight).border(0.5.dp, colors.line).padding(horizontal = MajesticSpacing.space2),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(text = footer.title, style = MajesticTheme.typography.caption, color = colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(modifier = Modifier.horizontalScroll(nightsScroll)) {
            days.zip(footer.values).forEach { (day, value) ->
                Box(modifier = Modifier.size(nightWidth, RowHeight).background(dayGround(day)).border(0.5.dp, colors.line), contentAlignment = Alignment.Center) {
                    if (value.isNotEmpty()) Text(text = value, style = MajesticTheme.typography.label, color = colors.ink, maxLines = 1)
                }
            }
        }
    }
}

/** What each color of the bars means. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OccupancyLegend(modifier: Modifier = Modifier) {
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space4), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1)) {
        LegendItem(OccupancyTone.InHouse, Res.string.calendar_legend_in_house)
        LegendItem(OccupancyTone.Confirmed, Res.string.calendar_legend_confirmed)
        LegendItem(OccupancyTone.Maintenance, Res.string.calendar_block_label)
    }
}

@Composable
private fun LegendItem(tone: OccupancyTone, label: StringResource) {
    val (ground, ink) = tone.colors()
    val shape = RoundedCornerShape(4.dp)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(12.dp).background(ground, shape).border(1.dp, ink, shape))
        Text(text = stringResource(label), style = MajesticTheme.typography.caption, color = MajesticTheme.colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The ground and the ink of a bar. */
@Composable
private fun OccupancyTone.colors(): Pair<Color, Color> {
    val colors = MajesticTheme.colors
    return when (this) {
        OccupancyTone.Confirmed -> colors.primarySoft to colors.onPrimarySoft
        OccupancyTone.InHouse -> colors.primary to colors.onPrimary
        OccupancyTone.Maintenance -> colors.dangerSoft to colors.danger
    }
}

@Composable
private fun RoomCell(row: OccupancyRow) {
    val colors = MajesticTheme.colors
    Column(
        modifier = Modifier
            .size(RoomColumnWidth, RowHeight)
            .border(0.5.dp, colors.line)
            .padding(horizontal = MajesticSpacing.space2),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = row.title, style = MajesticTheme.typography.label, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        row.subtitle?.let { Text(text = it, style = MajesticTheme.typography.caption, color = colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

@Composable
private fun DayHeader(day: OccupancyDay, nightWidth: Dp) {
    val colors = MajesticTheme.colors
    val ink = if (day.isToday) colors.primary else colors.inkMuted
    Column(
        modifier = Modifier
            .size(nightWidth, RowHeight)
            .background(dayGround(day))
            .border(0.5.dp, colors.line),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = day.weekday, style = MajesticTheme.typography.caption, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        Text(text = day.day, style = MajesticTheme.typography.label, color = if (day.isToday) colors.primary else colors.ink, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
private fun dayGround(day: OccupancyDay): Color {
    val colors = MajesticTheme.colors
    return when {
        day.isToday -> colors.stateHover
        day.isPast -> colors.surfaceSunken
        else -> colors.surfaceRaised
    }
}

@Composable
private fun NightsRow(
    row: OccupancyRow,
    days: List<OccupancyDay>,
    nightWidth: Dp,
    onBarClick: (String) -> Unit,
    onFreeNightClick: (String, Int) -> Unit,
    freeNightDescription: @Composable (OccupancyRow, Int) -> String,
) {
    val held = row.bars.flatMap { it.firstColumn..it.lastColumn }.toSet()
    Box(modifier = Modifier.width(nightWidth * days.size).height(RowHeight)) {
        Row {
            days.forEachIndexed { column, day ->
                val free = column !in held && !day.isPast
                val description = if (free) freeNightDescription(row, column) else null
                Box(
                    modifier = Modifier
                        .size(nightWidth, RowHeight)
                        .background(dayGround(day))
                        .border(0.5.dp, MajesticTheme.colors.line)
                        .then(
                            if (free) {
                                Modifier
                                    .semantics { contentDescription = description.orEmpty() }
                                    .clickable { onFreeNightClick(row.id, column) }
                            } else {
                                Modifier
                            },
                        ),
                )
            }
        }
        row.bars.forEach { bar -> Bar(bar, nightWidth, onClick = { onBarClick(bar.id) }) }
    }
}

// The whole height of the row and every night it holds respond to the touch; the drawn bar is inset.
@Composable
private fun Bar(bar: OccupancyBar, nightWidth: Dp, onClick: () -> Unit) {
    val (ground, ink) = bar.tone.colors()
    val radius = MajesticRadius.small
    val shape = RoundedCornerShape(
        topStart = if (bar.continuesBefore) 0.dp else radius,
        bottomStart = if (bar.continuesBefore) 0.dp else radius,
        topEnd = if (bar.continuesAfter) 0.dp else radius,
        bottomEnd = if (bar.continuesAfter) 0.dp else radius,
    )
    Box(
        modifier = Modifier
            .offset(x = nightWidth * bar.firstColumn)
            .width(nightWidth * (bar.lastColumn - bar.firstColumn + 1))
            .fillMaxHeight()
            .semantics { contentDescription = bar.description }
            .clickable(onClick = onClick)
            .padding(vertical = MajesticSpacing.space2, horizontal = 2.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(ground, shape).padding(horizontal = 6.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(text = bar.label, style = MajesticTheme.typography.caption, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
