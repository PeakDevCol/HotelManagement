package com.peakdevcol.project.hotelmanagement.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoError
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.photo_error_unknown
import com.peakdevcol.project.hotelmanagement.resources.photo_error_unreadable
import com.peakdevcol.project.hotelmanagement.resources.task_change_photo
import com.peakdevcol.project.hotelmanagement.resources.task_choose_photo
import com.peakdevcol.project.hotelmanagement.resources.task_photo
import com.peakdevcol.project.hotelmanagement.resources.task_photo_close
import com.peakdevcol.project.hotelmanagement.resources.task_photo_description
import com.peakdevcol.project.hotelmanagement.resources.task_photo_preparing
import com.peakdevcol.project.hotelmanagement.resources.task_remove_photo
import com.peakdevcol.project.hotelmanagement.resources.task_take_photo
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.PhotoThumbnail
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.PhotoViewer
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

fun PhotoError.message(): StringResource = when (this) {
    PhotoError.Unreadable -> Res.string.photo_error_unreadable
    PhotoError.Unknown -> Res.string.photo_error_unknown
}

/**
 * RF-TAR-07 with decision 9A of M14: a photo with the camera on a phone and a file on the desktop.
 * Touching it calls [onView]. [onRemove] null means it can only be changed, not left without one.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskPhotoField(
    photo: ByteArray?,
    isPreparing: Boolean,
    onPicked: (ByteArray) -> Unit,
    onView: () -> Unit,
    hint: String? = null,
    onRemove: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val picker = rememberPhotoPicker(onPicked)
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        FieldLabel(text = stringResource(Res.string.task_photo))
        if (photo != null) {
            PhotoThumbnail(jpeg = photo, contentDescription = stringResource(Res.string.task_photo_description), onClick = onView)
        }
        if (isPreparing) {
            Text(text = stringResource(Res.string.task_photo_preparing), style = MajesticTheme.typography.caption, color = MajesticTheme.colors.inkMuted)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            if (picker.canTakePhoto) {
                MajesticButton(
                    text = stringResource(Res.string.task_take_photo),
                    onClick = picker::takePhoto,
                    style = ButtonStyle.Outline,
                    icon = MajesticIcons.photo,
                    enabled = enabled && !isPreparing,
                )
            }
            MajesticButton(
                text = stringResource(if (photo == null) Res.string.task_choose_photo else Res.string.task_change_photo),
                onClick = picker::choosePhoto,
                style = ButtonStyle.Outline,
                icon = MajesticIcons.image,
                enabled = enabled && !isPreparing,
            )
            if (photo != null && onRemove != null) {
                MajesticButton(text = stringResource(Res.string.task_remove_photo), onClick = onRemove, style = ButtonStyle.Text, enabled = enabled && !isPreparing)
            }
        }
        if (hint != null) {
            Text(text = hint, style = MajesticTheme.typography.caption, color = MajesticTheme.colors.inkMuted)
        }
    }
}

/** RF-TAR-07: the photo as large as the window. */
@Composable
fun TaskPhotoViewer(photo: ByteArray, onDismiss: () -> Unit) {
    PhotoViewer(
        jpeg = photo,
        contentDescription = stringResource(Res.string.task_photo_description),
        closeText = stringResource(Res.string.task_photo_close),
        onDismiss = onDismiss,
    )
}
