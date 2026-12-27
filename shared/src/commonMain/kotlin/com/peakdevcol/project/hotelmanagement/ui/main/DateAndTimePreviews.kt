package com.peakdevcol.project.hotelmanagement.ui.main

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.plan_pick_start
import com.peakdevcol.project.hotelmanagement.resources.settings_day_start_title
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.previewToday

@PhonePreviews
@Composable
private fun DaysRangePickerPreview() = ScreenPreview {
    DaysRangePicker(state = rememberDaysRangePickerState(CalendarDate(2026, 12, 1), previewToday))
}

@PhonePreviews
@Composable
private fun DayDialogPreview() = ScreenPreview {
    DayDialog(day = previewToday, title = Res.string.plan_pick_start, onConfirm = {}, onDismiss = {})
}

@PhonePreviews
@Composable
private fun TimeDialogPreview() = ScreenPreview {
    TimeDialog(minuteOfDay = 6 * 60, title = Res.string.settings_day_start_title, onConfirm = {}, onDismiss = {})
}
