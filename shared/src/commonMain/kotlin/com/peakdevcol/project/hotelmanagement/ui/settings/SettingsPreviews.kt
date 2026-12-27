package com.peakdevcol.project.hotelmanagement.ui.settings

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.DEFAULT_CHECKLISTS
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettingsDetail
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.previewNow
import kotlin.time.Duration.Companion.hours

@PhonePreviews
@Composable
private fun SettingsPreview() = ScreenPreview {
    SettingsContent(
        state = SettingsState(
            isLoading = false,
            detail = HotelSettingsDetail(
                HotelSettings(zoneRadiusMeters = 150, updatedBy = PreviewPeople.admin.id, updatedAt = previewNow - 24.hours),
                PreviewPeople.admin.fullName,
            ),
            dayStartMinutes = 6 * 60,
            toleranceText = "10",
            maxOpenHoursText = "16",
            urgentHoursText = "24",
            normalDaysText = "7",
            photoKilobytesText = "150",
            photoDaysText = "180",
            sheetNightsText = "3",
            deepDaysText = "30",
            doNotDisturbHoursText = "2",
            lostItemDaysText = "90",
            backupSince = CalendarDate(2026, 12, 1),
            backupAvailable = true,
        ),
        onIntent = {},
        onBack = {},
    )
}

@PhonePreviews
@Composable
private fun ChecklistsPreview() = ScreenPreview {
    ChecklistsContent(
        state = ChecklistsState(isLoading = false, drafts = mapOf(TaskType.DEPARTURE to DEFAULT_CHECKLISTS.getValue(TaskType.DEPARTURE))),
        onIntent = {},
        onBack = {},
    )
}
