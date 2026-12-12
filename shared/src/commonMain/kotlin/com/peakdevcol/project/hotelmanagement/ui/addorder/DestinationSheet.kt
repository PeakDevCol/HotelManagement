package com.peakdevcol.project.hotelmanagement.ui.addorder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.peakdevcol.project.hotelmanagement.domain.model.DestinationDraft
import com.peakdevcol.project.hotelmanagement.domain.model.DestinationKind
import com.peakdevcol.project.hotelmanagement.domain.model.DestinationNumber
import com.peakdevcol.project.hotelmanagement.domain.model.number
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.done
import com.peakdevcol.project.hotelmanagement.resources.destination_number
import com.peakdevcol.project.hotelmanagement.resources.destination_number_optional
import com.peakdevcol.project.hotelmanagement.resources.destination_sheet_title
import com.peakdevcol.project.hotelmanagement.ui.currentorders.label
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonSize
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskSheet
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.icon
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import org.jetbrains.compose.resources.stringResource
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticProgressBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPickerFields
import com.peakdevcol.project.hotelmanagement.resources.destination_rooms_empty
import com.peakdevcol.project.hotelmanagement.resources.destination_rooms_failed

/** RF-ORD-03: a room or a table with its number, the pool or the bar with an optional one, or "Otro". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DestinationSheet(draft: DestinationDraft, state: AddOrderState, onIntent: (AddOrderIntent) -> Unit) {
    val kind = draft.kind
    TaskSheet(
        title = stringResource(Res.string.destination_sheet_title),
        onDismiss = { onIntent(AddOrderIntent.DismissDestination) },
        asDialog = LocalWideWindow.current,
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
        ) {
            DestinationKind.entries.forEach { option ->
                MajesticChip(
                    text = stringResource(option.label()),
                    selected = kind == option,
                    icon = option.icon(),
                    selectedIcon = option.icon(filled = true),
                    onClick = { onIntent(AddOrderIntent.SelectDestinationKind(option)) },
                )
            }
        }
        if (kind == DestinationKind.ROOM) {
            OrderRoomChoice(state = state, onIntent = onIntent)
            return@TaskSheet
        }
        if (kind != null && kind.number != DestinationNumber.NONE) {
            MajesticTextField(
                value = draft.numberText,
                onValueChange = { onIntent(AddOrderIntent.DestinationNumberChange(it)) },
                label = stringResource(if (kind.number == DestinationNumber.REQUIRED) Res.string.destination_number else Res.string.destination_number_optional),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onIntent(AddOrderIntent.ConfirmDestination) }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        MajesticButton(
            text = stringResource(Res.string.done),
            onClick = { onIntent(AddOrderIntent.ConfirmDestination) },
            size = ButtonSize.Large,
            enabled = draft.destination != null,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * RF-ORD-03 with the decision of 2026-12-12: the occupied rooms, with their guest for reception and
 * the administrators (RNF-14). Choosing one closes the sheet, so there is no number to mistype.
 */
@Composable
internal fun OrderRoomChoice(state: AddOrderState, onIntent: (AddOrderIntent) -> Unit) {
    val rooms = state.orderRooms
    when {
        state.orderRoomsFailed -> Banner(tone = BannerTone.Danger, message = stringResource(Res.string.destination_rooms_failed))
        rooms == null -> MajesticProgressBar()
        rooms.isEmpty() -> Text(
            text = stringResource(Res.string.destination_rooms_empty),
            style = MajesticTheme.typography.body,
            color = MajesticTheme.colors.inkMuted,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        else -> RoomPickerFields(
            picker = state.roomPicker,
            rooms = rooms,
            selectedRoomId = state.chosenRoomId,
            onPickerIntent = { onIntent(AddOrderIntent.DestinationRoomPicker(it)) },
            onSelect = { onIntent(AddOrderIntent.SelectDestinationRoom(it)) },
        )
    }
}
