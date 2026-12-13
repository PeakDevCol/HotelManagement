package com.peakdevcol.project.hotelmanagement.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.cancel
import com.peakdevcol.project.hotelmanagement.resources.destination_room_number
import com.peakdevcol.project.hotelmanagement.resources.report_category
import com.peakdevcol.project.hotelmanagement.resources.report_confirm
import com.peakdevcol.project.hotelmanagement.resources.report_description
import com.peakdevcol.project.hotelmanagement.resources.report_description_help
import com.peakdevcol.project.hotelmanagement.resources.report_done
import com.peakdevcol.project.hotelmanagement.resources.report_priority
import com.peakdevcol.project.hotelmanagement.resources.report_photo_hint
import com.peakdevcol.project.hotelmanagement.resources.report_priority_help
import com.peakdevcol.project.hotelmanagement.resources.report_room
import com.peakdevcol.project.hotelmanagement.resources.report_title
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskSheet
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.LocalAppMessages
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.runtime.DisposableEffect
import org.jetbrains.compose.resources.pluralStringResource
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomField
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomOption
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPicker
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPickerFields
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPickerIntent
import com.peakdevcol.project.hotelmanagement.resources.payment_form_back
import com.peakdevcol.project.hotelmanagement.resources.report_pick_room
import com.peakdevcol.project.hotelmanagement.resources.report_rooms_count
import com.peakdevcol.project.hotelmanagement.resources.report_rooms_failed
import com.peakdevcol.project.hotelmanagement.resources.report_rooms_loading

/**
 * RF-MAN-01: reports a damage, of [roomNumber] when it comes from a room of the board (decision 3A
 * of M14). It closes once reported, also without connection (RF-TAR-05).
 */
@Composable
fun ReportDamageSheet(roomNumber: Int?, onClose: () -> Unit, viewModel: ReportDamageViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val messages = LocalAppMessages.current
    val close by rememberUpdatedState(onClose)

    DisposableEffect(viewModel) { onDispose { viewModel.onIntent(ReportDamageIntent.End) } }
    LaunchedEffect(viewModel, roomNumber) {
        viewModel.onIntent(ReportDamageIntent.Begin(roomNumber))
        viewModel.effects.collect { effect ->
            when (effect) {
                is ReportDamageEffect.Reported -> {
                    messages.show(getString(Res.string.report_done, effect.roomNumber))
                    close()
                }
                is ReportDamageEffect.Failed -> messages.show(getString(effect.error.message()))
                is ReportDamageEffect.PhotoFailed -> messages.show(getString(effect.error.message()))
            }
        }
    }

    TaskSheet(
        title = stringResource(if (state.roomPicker != null) Res.string.report_pick_room else Res.string.report_title),
        subtitle = roomNumber?.let { stringResource(Res.string.destination_room_number, it) },
        onDismiss = onClose,
        asDialog = LocalWideWindow.current,
    ) {
        val picker = state.roomPicker
        val rooms = state.rooms
        if (picker != null && rooms != null) {
            ReportRoomPicker(picker = picker, rooms = rooms, selectedRoomId = state.chosenRoom?.roomId, onIntent = viewModel::onIntent)
        } else {
            ReportDamageFields(state = state, onIntent = viewModel::onIntent, onCancel = onClose)
        }
    }
    val photo = state.photo
    if (state.isViewingPhoto && photo != null) TaskPhotoViewer(photo = photo, onDismiss = { viewModel.onIntent(ReportDamageIntent.ClosePhoto) })
}

/** The room when it was not chosen on the board, the category, the priority it suggests and the description. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportDamageFields(state: ReportDamageState, onIntent: (ReportDamageIntent) -> Unit, onCancel: () -> Unit) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    if (!state.roomFixed) {
        Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            FieldLabel(text = stringResource(Res.string.report_room))
            RoomField(
                chosen = state.chosenRoom,
                prompt = stringResource(Res.string.report_pick_room),
                summary = when {
                    state.roomsFailed -> stringResource(Res.string.report_rooms_failed)
                    state.rooms == null -> stringResource(Res.string.report_rooms_loading)
                    else -> pluralStringResource(Res.plurals.report_rooms_count, state.rooms.size, state.rooms.size)
                },
                enabled = !state.rooms.isNullOrEmpty(),
                onClick = { onIntent(ReportDamageIntent.RoomPickerChange(RoomPickerIntent.Open)) },
            )
            if (state.error == TaskError.MissingRoom) {
                Text(text = stringResource(TaskError.MissingRoom.message()), style = typography.caption, color = colors.danger)
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        FieldLabel(text = stringResource(Res.string.report_category))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            DamageCategory.entries.forEach { category ->
                MajesticChip(
                    text = stringResource(category.label()),
                    selected = state.category == category,
                    onClick = { onIntent(ReportDamageIntent.SelectCategory(category)) },
                )
            }
        }
        if (state.error == TaskError.MissingCategory) {
            Text(text = stringResource(TaskError.MissingCategory.message()), style = typography.caption, color = colors.danger)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        FieldLabel(text = stringResource(Res.string.report_priority))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            TaskPriority.entries.forEach { priority ->
                MajesticChip(
                    text = stringResource(priority.label()),
                    selected = state.priority == priority,
                    onClick = { onIntent(ReportDamageIntent.SelectPriority(priority)) },
                )
            }
        }
        Text(text = stringResource(Res.string.report_priority_help), style = typography.caption, color = colors.inkMuted)
    }
    MajesticTextField(
        value = state.description,
        onValueChange = { onIntent(ReportDamageIntent.DescriptionChange(it)) },
        label = stringResource(Res.string.report_description),
        help = stringResource(Res.string.report_description_help),
        error = state.error.takeIf { it == TaskError.BlankDescription }?.let { stringResource(it.message()) },
        singleLine = false,
        minLines = 3,
        modifier = Modifier.fillMaxWidth(),
    )
    TaskPhotoField(
        photo = state.photo,
        isPreparing = state.isPreparingPhoto,
        onPicked = { onIntent(ReportDamageIntent.PhotoPicked(it)) },
        onView = { onIntent(ReportDamageIntent.ViewPhoto) },
        hint = stringResource(Res.string.report_photo_hint),
        onRemove = { onIntent(ReportDamageIntent.RemovePhoto) },
        enabled = !state.isSaving,
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2, Alignment.End)) {
        MajesticButton(text = stringResource(Res.string.cancel), onClick = onCancel, style = ButtonStyle.Text)
        MajesticButton(
            text = stringResource(Res.string.report_confirm),
            onClick = { onIntent(ReportDamageIntent.Submit) },
            enabled = !state.isSaving && !state.isPreparingPhoto,
            loading = state.isSaving,
        )
    }
}

/** The decision of 2026-12-12: the room of a damage is chosen among the active ones, inside the same sheet. */
@Composable
internal fun ReportRoomPicker(picker: RoomPicker, rooms: List<RoomOption>, selectedRoomId: String?, onIntent: (ReportDamageIntent) -> Unit) {
    RoomPickerFields(
        picker = picker,
        rooms = rooms,
        selectedRoomId = selectedRoomId,
        onPickerIntent = { onIntent(ReportDamageIntent.RoomPickerChange(it)) },
        onSelect = { onIntent(ReportDamageIntent.SelectRoom(it)) },
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        MajesticButton(
            text = stringResource(Res.string.payment_form_back),
            onClick = { onIntent(ReportDamageIntent.RoomPickerChange(RoomPickerIntent.Dismiss)) },
            style = ButtonStyle.Text,
        )
    }
}
