package com.peakdevcol.project.hotelmanagement.ui.attendance

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.MarkDelivery
import com.peakdevcol.project.hotelmanagement.domain.model.MarkKind
import com.peakdevcol.project.hotelmanagement.domain.model.MarkOutcome
import com.peakdevcol.project.hotelmanagement.domain.model.byStartDay
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewAttendance
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.previewNow
import com.peakdevcol.project.hotelmanagement.ui.preview.previewToday
import kotlin.time.Duration.Companion.hours

@PhonePreviews
@Composable
private fun AttendancePreview() = ScreenPreview {
    AttendanceContent(
        state = attendanceState.copy(marking = PhoneMarking(now = previewNow, isLoading = false, openEntry = PreviewAttendance.openEntry)),
        onIntent = {},
        reception = ReceptionMarkingState(isChecking = false),
        onReceptionIntent = {},
        working = WhoIsWorkingState(isVisible = true, now = previewNow, entries = PreviewAttendance.working),
    )
}

@PhonePreviews
@Composable
private fun AttendanceAtReceptionPreview() = ScreenPreview {
    AttendanceContent(
        state = attendanceState,
        onIntent = {},
        reception = ReceptionMarkingState(
            isAvailable = true,
            isChecking = false,
            emailText = PreviewPeople.waiter.email,
            result = ReceptionResult.Done(
                MarkOutcome(MarkKind.EXIT, MarkDelivery.SENT, previewNow, workedTime = 8.hours, employeeName = PreviewPeople.waiter.fullName),
            ),
        ),
        onReceptionIntent = {},
    )
}

private val attendanceState = AttendanceState(
    isLoading = false,
    today = previewToday,
    days = listOf(PreviewAttendance.morning, PreviewAttendance.night).byStartDay(),
)
