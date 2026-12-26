package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.room_inactive
import com.peakdevcol.project.hotelmanagement.resources.room_status_available
import com.peakdevcol.project.hotelmanagement.resources.room_status_cleaning
import com.peakdevcol.project.hotelmanagement.resources.room_status_dirty
import com.peakdevcol.project.hotelmanagement.resources.room_status_maintenance
import com.peakdevcol.project.hotelmanagement.resources.room_status_occupied
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticRadius
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The narrowest a [RoomTile] gets, so the narrowest phone still shows two rooms side by side. */
val RoomTileMinWidth: Dp = 136.dp

/** Beside a detail there is room for "En mantenimiento" whole. */
val RoomTileBesideDetailMinWidth: Dp = 152.dp

/** The narrowest a [RoomChoiceTile] gets with the letter at 100 %: three side by side on a common phone. */
val RoomChoiceTileMinWidth: Dp = 96.dp

/** The state of a room with a word, an icon and a color, never with color alone (RF-HAB-04). */
@Composable
fun RoomStatusBadge(status: RoomStatus, modifier: Modifier = Modifier) {
    val look = status.look()
    Badge(stringResource(look.label), look.icon, look.container, look.content, modifier)
}

/** The state of a room as a line of a list, without the color behind it. [text] says it in other words, like "Lista". */
@Composable
fun RoomStatusLine(status: RoomStatus, modifier: Modifier = Modifier, text: String? = null) {
    val look = status.look()
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space1), verticalAlignment = Alignment.CenterVertically) {
        MajesticIcon(icon = look.icon, contentDescription = null, tint = look.content, size = 16.dp)
        Text(
            text = text ?: stringResource(look.label),
            style = MajesticTheme.typography.caption.copy(fontWeight = MajesticTheme.typography.label.fontWeight),
            color = look.content,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** How much the last line of a [RoomTile] calls the attention. */
enum class RoomDetailTone {
    /** Nothing to do today, like "Sale mañana". */
    Quiet,

    /** Something of today, like "Llega hoy". */
    Today,

    /** An urgent damage. */
    Danger,
}

/**
 * A room of the board (RF-HAB-04): its number first and largest, on the color of its state, with
 * the word and the icon of the state. Then its type, the [guest] in it when reception or an
 * administrator looks, and, when there is one, a [detail] with what comes next, as visible as its
 * [detailTone] says. The [selected] one, whose detail is beside the board, has the primary border. An
 * [inactive] room, which only administrators see, shows that instead of its state. The number
 * shrinks before it is cut.
 *
 * Decision 3A of 2026-12-09: every tile has the same lines whatever its state, so the rows of the
 * board are even. The [detail] line is always there, and the [guest] line when [showsGuests], for
 * whoever may see the guests; a line without text stays empty.
 */
@Composable
fun RoomTile(
    number: Int,
    typeName: String,
    status: RoomStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    inactive: Boolean = false,
    guest: String? = null,
    showsGuests: Boolean = false,
    detailTone: RoomDetailTone = RoomDetailTone.Quiet,
    selected: Boolean = false,
) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    val look = if (inactive) inactiveLook() else status.look()
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(MajesticRadius.large),
        color = look.container,
        contentColor = colors.ink,
        border = if (selected) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.line),
    ) {
        Column(
            modifier = Modifier.padding(MajesticSpacing.space3),
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1),
        ) {
            // A number that shrinks to fit keeps the height of the full one.
            val numberHeight = with(LocalDensity.current) { typography.headline.lineHeight.toDp() }
            Row(
                modifier = Modifier.heightIn(min = numberHeight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
            ) {
                AutoSizeText(
                    text = number.toString(),
                    style = typography.headline.copy(fontFeatureSettings = "tnum"),
                    color = colors.ink,
                    minFontSize = 18.sp,
                    modifier = Modifier.weight(1f),
                )
                MajesticIcon(icon = look.icon, contentDescription = null, tint = look.content, size = 20.dp)
            }
            Text(text = stringResource(look.label), style = typography.label, color = look.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = typeName, style = typography.caption, color = colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (showsGuests) TileLine(text = guest, color = colors.ink)
            TileLine(text = detail, color = detailTone.color(), strong = detailTone != RoomDetailTone.Quiet)
        }
    }
}

/**
 * A room to choose for a stay (RF-RES-03): its number first and largest, its type and its rate per
 * night, and, when [status] is given, the word and the icon of its state, so an administrator sees
 * which one is not Disponible yet (RF-EST-03). Give the status to every tile of a grid or to none,
 * so the rows stay even. The chosen one has the primary border and a check.
 */
@Composable
fun RoomChoiceTile(
    number: Int,
    typeName: String,
    nightlyRate: Long?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    status: RoomStatus? = null,
    /** A line of its own, like the guest in the room; empty keeps its height so the rows stay even. */
    label: String? = null,
) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(MajesticRadius.large),
        color = if (selected) colors.primarySoft else colors.surfaceRaised,
        contentColor = colors.ink,
        border = if (selected) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.line),
    ) {
        Column(
            modifier = Modifier.padding(MajesticSpacing.space2),
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1),
        ) {
            // A number that shrinks to fit keeps the height of the full one.
            val numberHeight = with(LocalDensity.current) { typography.headline.lineHeight.toDp() }
            Row(
                modifier = Modifier.heightIn(min = numberHeight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space1),
            ) {
                AutoSizeText(
                    text = number.toString(),
                    style = typography.headline.copy(fontFeatureSettings = "tnum"),
                    color = colors.ink,
                    minFontSize = 18.sp,
                    modifier = Modifier.weight(1f),
                )
                if (selected) MajesticIcon(icon = MajesticIcons.checkCircle, contentDescription = null, tint = colors.primary, size = 20.dp)
            }
            Text(text = typeName, style = typography.caption, color = colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // Down to the smallest letter of the system, so even the largest rate fits three tiles on a
            // phone, keeping the height of the full line so the rows stay even.
            if (nightlyRate != null) {
                val rateHeight = with(LocalDensity.current) { typography.label.lineHeight.toDp() }
                Box(modifier = Modifier.heightIn(min = rateHeight), contentAlignment = Alignment.CenterStart) {
                    AmountText(
                        amount = nightlyRate,
                        style = typography.label.copy(fontFeatureSettings = "tnum"),
                        color = colors.ink,
                        minFontSize = typography.overline.fontSize,
                        textAlign = TextAlign.Start,
                    )
                }
            }
            if (label != null) TileLine(text = label, color = colors.ink)
            if (status != null) {
                val look = status.look()
                Row(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space1), verticalAlignment = Alignment.CenterVertically) {
                    MajesticIcon(icon = look.icon, contentDescription = null, tint = look.content, size = 16.dp)
                    Text(text = stringResource(look.label), style = typography.caption, color = look.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/**
 * A line of a tile that keeps its height without text, hidden from screen readers then. It takes
 * the width of the tile, so an empty line is not a node of no size.
 */
@Composable
private fun TileLine(text: String?, color: Color, strong: Boolean = false) {
    Text(
        text = text.orEmpty(),
        style = MajesticTheme.typography.caption.let { if (strong) it.copy(fontWeight = FontWeight.ExtraBold) else it },
        color = color,
        maxLines = 1,
        minLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().then(if (text.isNullOrEmpty()) Modifier.clearAndSetSemantics {} else Modifier),
    )
}

@Composable
private fun RoomDetailTone.color(): Color = when (this) {
    RoomDetailTone.Quiet -> MajesticTheme.colors.inkMuted
    RoomDetailTone.Today -> MajesticTheme.colors.ink
    RoomDetailTone.Danger -> MajesticTheme.colors.danger
}

private data class RoomLook(val label: StringResource, val icon: DrawableResource, val container: Color, val content: Color)

@Composable
private fun RoomStatus.look(): RoomLook {
    val colors = MajesticTheme.colors
    return when (this) {
        RoomStatus.AVAILABLE -> RoomLook(Res.string.room_status_available, MajesticIcons.checkCircle, colors.successSoft, colors.success)
        RoomStatus.OCCUPIED -> RoomLook(Res.string.room_status_occupied, MajesticIcons.person, colors.primarySoft, colors.onPrimarySoft)
        RoomStatus.DIRTY -> RoomLook(Res.string.room_status_dirty, MajesticIcons.cleaning, colors.warningSoft, colors.warning)
        RoomStatus.CLEANING -> RoomLook(Res.string.room_status_cleaning, MajesticIcons.timelapse, colors.warningSoft, colors.warning)
        RoomStatus.MAINTENANCE -> RoomLook(Res.string.room_status_maintenance, MajesticIcons.maintenance, colors.dangerSoft, colors.danger)
    }
}

@Composable
private fun inactiveLook(): RoomLook {
    val colors = MajesticTheme.colors
    return RoomLook(Res.string.room_inactive, MajesticIcons.block, colors.surfaceSunken, colors.inkMuted)
}
