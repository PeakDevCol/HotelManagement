package com.peakdevcol.project.hotelmanagement.ui.main

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAlerts
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.tasks_urgent_strip
import com.peakdevcol.project.hotelmanagement.resources.tasks_urgent_strip_one
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.UrgentStrip
import com.peakdevcol.project.hotelmanagement.ui.tasks.TasksRequest
import com.peakdevcol.project.hotelmanagement.ui.tasks.roomLabel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * RF-MAN-02 with the redesign of 2026-12-26: above the other screens, the urgent task nobody has
 * started, or how many there are. Push notifications wait for the Blaze plan (P34).
 */
@Composable
fun UrgentTasksStrip(alerts: TaskAlerts, onOpen: (TasksRequest) -> Unit, modifier: Modifier = Modifier) {
    val onlyUrgent = alerts.onlyUrgent
    if (onlyUrgent != null) {
        UrgentStrip(
            text = stringResource(Res.string.tasks_urgent_strip_one, roomLabel(onlyUrgent.roomNumber)),
            onClick = { onOpen(TasksRequest.Detail(onlyUrgent.id)) },
            modifier = modifier,
        )
    } else {
        UrgentStrip(
            text = pluralStringResource(Res.plurals.tasks_urgent_strip, alerts.urgentNotStarted, alerts.urgentNotStarted),
            onClick = { onOpen(TasksRequest.Urgent) },
            modifier = modifier,
        )
    }
}
