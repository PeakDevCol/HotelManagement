package com.peakdevcol.project.hotelmanagement.ui.lostitems

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemError
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.cancel
import com.peakdevcol.project.hotelmanagement.resources.destination_room_number
import com.peakdevcol.project.hotelmanagement.resources.lost_item_description
import com.peakdevcol.project.hotelmanagement.resources.lost_item_description_help
import com.peakdevcol.project.hotelmanagement.resources.lost_item_photo_hint
import com.peakdevcol.project.hotelmanagement.resources.lost_item_place
import com.peakdevcol.project.hotelmanagement.resources.lost_item_place_help
import com.peakdevcol.project.hotelmanagement.resources.lost_item_register
import com.peakdevcol.project.hotelmanagement.resources.lost_item_register_title
import com.peakdevcol.project.hotelmanagement.resources.lost_item_registered
import com.peakdevcol.project.hotelmanagement.resources.report_room
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskSheet
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.main.LocalAppMessages
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import com.peakdevcol.project.hotelmanagement.ui.tasks.TaskPhotoField
import com.peakdevcol.project.hotelmanagement.ui.tasks.TaskPhotoViewer
import com.peakdevcol.project.hotelmanagement.ui.tasks.message
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** RF-LIM-07: registers what was found, in [roomNumber] when it comes from a cleaning or a room. It closes once registered, also without connection. */
@Composable
fun RegisterLostItemSheet(roomNumber: Int?, onClose: () -> Unit, viewModel: RegisterLostItemViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val messages = LocalAppMessages.current
    val close by rememberUpdatedState(onClose)

    LaunchedEffect(viewModel, roomNumber) {
        viewModel.onIntent(RegisterLostItemIntent.Begin(roomNumber))
        viewModel.effects.collect { effect ->
            when (effect) {
                is RegisterLostItemEffect.Registered -> {
                    messages.show(getString(Res.string.lost_item_registered, effect.roomNumber))
                    close()
                }
                is RegisterLostItemEffect.Failed -> messages.show(getString(effect.error.message()))
                is RegisterLostItemEffect.PhotoFailed -> messages.show(getString(effect.error.message()))
            }
        }
    }

    TaskSheet(
        title = stringResource(Res.string.lost_item_register_title),
        subtitle = roomNumber?.let { stringResource(Res.string.destination_room_number, it) },
        onDismiss = onClose,
        asDialog = LocalWideWindow.current,
    ) {
        RegisterLostItemFields(state = state, onIntent = viewModel::onIntent, onCancel = onClose)
    }
    val photo = state.photo
    if (state.isViewingPhoto && photo != null) TaskPhotoViewer(photo = photo, onDismiss = { viewModel.onIntent(RegisterLostItemIntent.ClosePhoto) })
}

/** The room when it was not chosen, what was found, where it is kept and the photo. */
@Composable
fun RegisterLostItemFields(state: RegisterLostItemState, onIntent: (RegisterLostItemIntent) -> Unit, onCancel: () -> Unit) {
    if (!state.roomFixed) {
        MajesticTextField(
            value = state.roomNumberText,
            onValueChange = { onIntent(RegisterLostItemIntent.RoomNumberChange(it)) },
            label = stringResource(Res.string.report_room),
            error = state.error.takeIf { it == LostItemError.MissingRoom }?.let { stringResource(it.message()) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    MajesticTextField(
        value = state.description,
        onValueChange = { onIntent(RegisterLostItemIntent.DescriptionChange(it)) },
        label = stringResource(Res.string.lost_item_description),
        help = stringResource(Res.string.lost_item_description_help),
        error = state.error.takeIf { it == LostItemError.BlankDescription }?.let { stringResource(it.message()) },
        singleLine = false,
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
    MajesticTextField(
        value = state.place,
        onValueChange = { onIntent(RegisterLostItemIntent.PlaceChange(it)) },
        label = stringResource(Res.string.lost_item_place),
        help = stringResource(Res.string.lost_item_place_help),
        error = state.error.takeIf { it == LostItemError.BlankPlace }?.let { stringResource(it.message()) },
        modifier = Modifier.fillMaxWidth(),
    )
    TaskPhotoField(
        photo = state.photo,
        isPreparing = state.isPreparingPhoto,
        onPicked = { onIntent(RegisterLostItemIntent.PhotoPicked(it)) },
        onView = { onIntent(RegisterLostItemIntent.ViewPhoto) },
        hint = stringResource(Res.string.lost_item_photo_hint),
        onRemove = { onIntent(RegisterLostItemIntent.RemovePhoto) },
        enabled = !state.isSaving,
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2, Alignment.End)) {
        MajesticButton(text = stringResource(Res.string.cancel), onClick = onCancel, style = ButtonStyle.Text)
        MajesticButton(
            text = stringResource(Res.string.lost_item_register),
            onClick = { onIntent(RegisterLostItemIntent.Submit) },
            enabled = !state.isSaving && !state.isPreparingPhoto,
            loading = state.isSaving,
        )
    }
}
