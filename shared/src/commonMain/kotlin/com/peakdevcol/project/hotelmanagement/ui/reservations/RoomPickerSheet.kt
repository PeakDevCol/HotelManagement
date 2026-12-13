package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.status
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_room_title
import com.peakdevcol.project.hotelmanagement.resources.room_picker_all_types
import com.peakdevcol.project.hotelmanagement.resources.room_picker_change
import com.peakdevcol.project.hotelmanagement.resources.room_picker_not_found
import com.peakdevcol.project.hotelmanagement.resources.room_picker_search
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIcon
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomChoiceTile
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomChoiceTileMinWidth
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SearchField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskSheet
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TileGrid
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticOpacity
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import org.jetbrains.compose.resources.stringResource
import com.peakdevcol.project.hotelmanagement.resources.room_picker_not_found_by_guest
import com.peakdevcol.project.hotelmanagement.resources.room_picker_search_by_guest

/**
 * RF-RES-03: the one line a form keeps for the room, however many the hotel has. It shows the
 * [chosen] room with "Cambiar", or the [prompt] with what there is to choose from in [summary].
 * While not [enabled], as while other days are searched, it cannot be touched.
 */
@Composable
fun RoomField(chosen: RoomOption?, prompt: String, summary: String, enabled: Boolean, onClick: () -> Unit) {
    ListGroup(modifier = if (enabled) Modifier else Modifier.alpha(MajesticOpacity.disabled)) {
        ListRow(
            title = chosen?.let { stringResource(Res.string.new_reservation_room_title, it.number, it.typeName) } ?: prompt,
            subtitle = summary,
            leading = {
                MajesticIcon(icon = if (chosen != null) MajesticIcons.roomFilled else MajesticIcons.room, contentDescription = null, tint = MajesticTheme.colors.inkMuted)
            },
            trailing = if (chosen != null) {
                { MajesticButton(text = stringResource(Res.string.room_picker_change), onClick = onClick, style = ButtonStyle.Text, enabled = enabled) }
            } else {
                { MajesticIcon(icon = MajesticIcons.chevronRight, contentDescription = null, tint = MajesticTheme.colors.inkMuted) }
            },
            onClick = if (enabled) onClick else null,
        )
    }
}

/**
 * RF-RES-03: the room among [rooms], as a sheet on the phone or a dialog on wide windows. The
 * number is searched, a type narrows the grid, and choosing a room closes it.
 */
@Composable
fun RoomPickerSheet(
    title: String,
    subtitle: String,
    picker: RoomPicker,
    rooms: List<RoomOption>,
    selectedRoomId: String?,
    onPickerIntent: (RoomPickerIntent) -> Unit,
    onSelect: (String) -> Unit,
) {
    TaskSheet(
        title = title,
        subtitle = subtitle,
        onDismiss = { onPickerIntent(RoomPickerIntent.Dismiss) },
        asDialog = LocalWideWindow.current,
    ) {
        RoomPickerFields(picker = picker, rooms = rooms, selectedRoomId = selectedRoomId, onPickerIntent = onPickerIntent, onSelect = onSelect)
    }
}

/**
 * What the selector shows, apart from the sheet, so it also goes inside other sheets and the
 * layout tests can draw it. The state of each room shows only when one of them is not Disponible,
 * as for an administrator at the front desk (RF-EST-03), and then on every tile, so the rows stay
 * even; the same goes for the guests (RF-ORD-03).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RoomPickerFields(
    picker: RoomPicker,
    rooms: List<RoomOption>,
    selectedRoomId: String?,
    onPickerIntent: (RoomPickerIntent) -> Unit,
    onSelect: (String) -> Unit,
) {
    SearchField(
        query = picker.query,
        onQueryChange = { onPickerIntent(RoomPickerIntent.QueryChange(it)) },
        placeholder = stringResource(if (picker.byGuest) Res.string.room_picker_search_by_guest else Res.string.room_picker_search),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (picker.byGuest) KeyboardType.Text else KeyboardType.Number,
            capitalization = if (picker.byGuest) KeyboardCapitalization.Words else KeyboardCapitalization.None,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
    val types = rooms.typeCounts()
    if (types.size > 1) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
        ) {
            MajesticChip(
                text = stringResource(Res.string.room_picker_all_types),
                selected = picker.typeId == null,
                count = rooms.size,
                onClick = { onPickerIntent(RoomPickerIntent.TypeSelect(null)) },
            )
            types.forEach { (typeId, typeName, count) ->
                MajesticChip(
                    text = typeName,
                    selected = picker.typeId == typeId,
                    count = count,
                    onClick = { onPickerIntent(RoomPickerIntent.TypeSelect(typeId)) },
                )
            }
        }
    }
    val shown = picker.narrow(rooms)
    if (shown.isEmpty()) {
        Text(
            text = stringResource(if (picker.byGuest) Res.string.room_picker_not_found_by_guest else Res.string.room_picker_not_found),
            style = MajesticTheme.typography.body,
            color = MajesticTheme.colors.inkMuted,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        return
    }
    val showsStatus = rooms.any { it.status != null && it.status != RoomStatus.AVAILABLE }
    val showsGuests = rooms.any { it.guestName != null }
    TileGrid(items = shown, minTileWidth = RoomChoiceTileMinWidth) { room ->
        RoomChoiceTile(
            number = room.number,
            typeName = room.typeName,
            nightlyRate = room.nightlyRate,
            selected = room.roomId == selectedRoomId,
            onClick = { onSelect(room.roomId) },
            status = room.status.takeIf { showsStatus },
            label = if (showsGuests) room.guestName.orEmpty() else null,
        )
    }
}
