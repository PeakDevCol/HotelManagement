package com.peakdevcol.project.hotelmanagement.ui.rooms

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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.peakdevcol.project.hotelmanagement.domain.model.RoomError
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.cancel
import com.peakdevcol.project.hotelmanagement.resources.room_error_missing_type
import com.peakdevcol.project.hotelmanagement.resources.rooms_add
import com.peakdevcol.project.hotelmanagement.resources.rooms_form_active
import com.peakdevcol.project.hotelmanagement.resources.rooms_form_active_hint
import com.peakdevcol.project.hotelmanagement.resources.rooms_form_edit_title
import com.peakdevcol.project.hotelmanagement.resources.rooms_form_floor
import com.peakdevcol.project.hotelmanagement.resources.rooms_form_new_hint
import com.peakdevcol.project.hotelmanagement.resources.rooms_form_number
import com.peakdevcol.project.hotelmanagement.resources.rooms_form_type
import com.peakdevcol.project.hotelmanagement.resources.save
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticSwitchRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskSheet
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RoomFormSheet(form: RoomForm, state: RoomsState, onIntent: (RoomsIntent) -> Unit) {
    val editedNumber = form.roomId?.let(state.board::roomOf)?.room?.number
    TaskSheet(
        title = editedNumber?.let { stringResource(Res.string.rooms_form_edit_title, it) } ?: stringResource(Res.string.rooms_add),
        onDismiss = { onIntent(RoomsIntent.DismissForm) },
        asDialog = LocalWideWindow.current,
    ) {
        RoomFormFields(form = form, state = state, onIntent = onIntent)
    }
}

/** RF-HAB-02: the number, the floor and the type. Only an existing room is turned off. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomFormFields(form: RoomForm, state: RoomsState, onIntent: (RoomsIntent) -> Unit) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    val numberError = form.error.takeIf { it == RoomError.InvalidNumber || it == RoomError.DuplicateNumber }
    val floorError = form.error.takeIf { it == RoomError.InvalidFloor }
    Row(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3)) {
        MajesticTextField(
            value = form.numberText,
            onValueChange = { onIntent(RoomsIntent.NumberChange(it)) },
            label = stringResource(Res.string.rooms_form_number),
            error = numberError?.let { stringResource(it.message()) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            modifier = Modifier.weight(1f),
        )
        MajesticTextField(
            value = form.floorText,
            onValueChange = { onIntent(RoomsIntent.FloorChange(it)) },
            label = stringResource(Res.string.rooms_form_floor),
            error = floorError?.let { stringResource(it.message()) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            modifier = Modifier.weight(1f),
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        FieldLabel(text = stringResource(Res.string.rooms_form_type))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            state.selectableTypes.forEach { type ->
                MajesticChip(text = type.name, selected = form.roomTypeId == type.id, onClick = { onIntent(RoomsIntent.TypeSelect(type.id)) })
            }
        }
        if (form.error == RoomError.MissingType) {
            Text(text = stringResource(Res.string.room_error_missing_type), style = typography.caption, color = colors.danger)
        }
    }
    if (form.roomId == null) {
        Text(text = stringResource(Res.string.rooms_form_new_hint), style = typography.caption, color = colors.inkMuted)
    } else {
        MajesticSwitchRow(
            title = stringResource(Res.string.rooms_form_active),
            help = stringResource(Res.string.rooms_form_active_hint),
            checked = form.active,
            onCheckedChange = { onIntent(RoomsIntent.ActiveChange(it)) },
        )
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2, Alignment.End)) {
        MajesticButton(text = stringResource(Res.string.cancel), onClick = { onIntent(RoomsIntent.DismissForm) }, style = ButtonStyle.Text)
        MajesticButton(text = stringResource(Res.string.save), onClick = { onIntent(RoomsIntent.SaveRoom) }, enabled = !state.isSaving, loading = state.isSaving)
    }
}
