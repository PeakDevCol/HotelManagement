package com.peakdevcol.project.hotelmanagement.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.resources.task_free_days
import com.peakdevcol.project.hotelmanagement.resources.task_free_days_failed
import com.peakdevcol.project.hotelmanagement.resources.task_free_days_help
import com.peakdevcol.project.hotelmanagement.resources.task_free_days_loading
import com.peakdevcol.project.hotelmanagement.resources.task_free_days_none
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.stringResource

/**
 * RF-MAN-06 with decision 3A of the fifth PR of M14: the days of the next two weeks when the room
 * has no reservation nor block, to do the preventive maintenance without bothering a guest.
 */
@Composable
internal fun PreventiveFreeDays(load: FreeDaysLoad?, onIntent: (TasksIntent) -> Unit) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1)) {
        FieldLabel(text = stringResource(Res.string.task_free_days))
        when (load) {
            null, is FreeDaysLoad.Loading -> Text(text = stringResource(Res.string.task_free_days_loading), style = typography.body, color = colors.inkMuted)
            is FreeDaysLoad.Failed -> {
                Text(text = stringResource(Res.string.task_free_days_failed), style = typography.body, color = colors.inkMuted)
                MajesticButton(text = stringResource(Res.string.retry), onClick = { onIntent(TasksIntent.RetryFreeDays) }, style = ButtonStyle.Text)
            }
            is FreeDaysLoad.Loaded -> if (load.days.isEmpty()) {
                Text(text = stringResource(Res.string.task_free_days_none), style = typography.body, color = colors.ink)
            } else {
                Text(text = load.days.joinToString(", ") { formatWeekday(it) }, style = typography.body, color = colors.ink)
                Text(text = stringResource(Res.string.task_free_days_help), style = typography.caption, color = colors.inkMuted)
            }
        }
    }
}
