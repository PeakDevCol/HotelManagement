package com.peakdevcol.project.hotelmanagement.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.peakdevcol.project.hotelmanagement.domain.model.formatTimeOfDay
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.cancel
import com.peakdevcol.project.hotelmanagement.resources.dialog_accept
import com.peakdevcol.project.hotelmanagement.resources.time_pick
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticRadius
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Chooses a time of the day, in minutes after midnight, on a clock with a. m. and p. m., the way
 * the hotel reads times. Times are chosen, never typed, so none can be written wrong.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(
    minuteOfDay: Int,
    title: StringResource,
    onConfirm: (minuteOfDay: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberTimePickerState(initialHour = minuteOfDay / 60, initialMinute = minuteOfDay % 60, is24Hour = false)
    val colors = MajesticTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(MajesticRadius.extraLarge),
        containerColor = colors.surfaceRaised,
        titleContentColor = colors.ink,
        title = {
            Text(text = stringResource(title), style = MajesticTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        },
        text = { TimePicker(state = pickerState) },
        confirmButton = {
            MajesticButton(
                text = stringResource(Res.string.dialog_accept),
                onClick = { onConfirm(pickerState.hour * MINUTES_PER_HOUR + pickerState.minute) },
                style = ButtonStyle.Text,
            )
        },
        dismissButton = {
            MajesticButton(text = stringResource(Res.string.cancel), onClick = onDismiss, style = ButtonStyle.Text)
        },
    )
}

/** A time of a form: its label and the time chosen, which opens [TimeDialog] when tapped. */
@Composable
fun TimeButton(
    label: String,
    minuteOfDay: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasError: Boolean = false,
    enabled: Boolean = true,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1)) {
        FieldLabel(text = label)
        MajesticButton(
            text = minuteOfDay?.let(::formatTimeOfDay) ?: stringResource(Res.string.time_pick),
            onClick = onClick,
            style = if (hasError) ButtonStyle.DangerOutline else ButtonStyle.Outline,
            icon = MajesticIcons.schedule,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private const val MINUTES_PER_HOUR = 60
