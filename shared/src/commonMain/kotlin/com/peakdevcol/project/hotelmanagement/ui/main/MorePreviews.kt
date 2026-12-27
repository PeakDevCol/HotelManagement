package com.peakdevcol.project.hotelmanagement.ui.main

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAlerts
import com.peakdevcol.project.hotelmanagement.domain.model.navigationFor
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview

@PhonePreviews
@Composable
private fun MorePreview() = ScreenPreview {
    MoreScreen(
        state = MainState(
            employee = PreviewPeople.admin,
            navigation = navigationFor(PreviewPeople.admin),
            pendingOrderCount = 3,
            taskAlerts = TaskAlerts(urgentNotStarted = 1, needingAttention = 4),
            lowStockCount = 7,
        ),
        onOpenSection = {},
        onIntent = {},
    )
}
