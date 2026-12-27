package com.peakdevcol.project.hotelmanagement.ui.main

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAlerts
import com.peakdevcol.project.hotelmanagement.domain.model.UrgentTask
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews

@ComponentPreviews
@Composable
private fun UrgentTasksStripPreview() = ComponentPreview {
    UrgentTasksStrip(alerts = TaskAlerts(urgentNotStarted = 1, onlyUrgent = UrgentTask("air", 304)), onOpen = {})
    UrgentTasksStrip(alerts = TaskAlerts(urgentNotStarted = 3), onOpen = {})
}
