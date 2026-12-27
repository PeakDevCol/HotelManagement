package com.peakdevcol.project.hotelmanagement.ui.schedules

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.toEmployee
import com.peakdevcol.project.hotelmanagement.domain.model.weekDays
import com.peakdevcol.project.hotelmanagement.domain.usecase.ScheduleDay
import com.peakdevcol.project.hotelmanagement.domain.usecase.ScheduledShift
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewAttendance
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.previewToday

@PhonePreviews
@WidePreviews
@Composable
private fun SchedulesPreview() = ScreenPreview {
    SchedulesContent(state = schedulesState, onIntent = {})
}

@PhonePreviews
@Composable
private fun ShiftFormPreview() = ScreenPreview {
    ShiftFormSheet(
        form = ShiftForm(
            employeeId = PreviewPeople.receptionist.id,
            days = setOf(previewToday),
            startMinutes = 6 * 60,
            endMinutes = 14 * 60,
            area = UserArea.RECEPTION,
        ),
        state = schedulesState,
        onIntent = {},
    )
}

private val monday = CalendarDate(2026, 12, 21)

private val schedulesState = SchedulesState(
    monday = monday,
    thisMonday = monday,
    isLoading = false,
    days = weekDays(monday).map { day ->
        val shifts = listOf(PreviewAttendance.morning, PreviewAttendance.night).filter { day == previewToday }
        ScheduleDay(day, shifts.map { ScheduledShift(it, overlapsAnother = false) })
    },
    employees = PreviewPeople.employees.map(User::toEmployee),
)
