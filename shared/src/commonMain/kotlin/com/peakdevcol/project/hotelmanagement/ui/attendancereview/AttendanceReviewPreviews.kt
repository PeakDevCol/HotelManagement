package com.peakdevcol.project.hotelmanagement.ui.attendancereview

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.MarkKind
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewAttendance
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.SheetPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews

@PhonePreviews
@WidePreviews
@Composable
private fun AttendanceReviewPreview() = ScreenPreview {
    AttendanceReviewContent(state = PreviewAttendance.review, onIntent = {})
}

@PhonePreviews
@Composable
private fun AttendanceReviewHoursPreview() = ScreenPreview {
    AttendanceReviewContent(state = PreviewAttendance.review.copy(tab = ReviewTab.HOURS), onIntent = {})
}

@PhonePreviews
@Composable
private fun EmployeeAttendancePreview() = ScreenPreview {
    EmployeeAttendanceContent(state = PreviewAttendance.review, employeeId = PreviewPeople.receptionist.id, onIntent = {}, onBack = {})
}

@ComponentPreviews
@Composable
private fun RecordEditorPreview() = SheetPreview {
    RecordEditorFields(editor = forgottenExitEditor, state = PreviewAttendance.review, onIntent = {})
}

@ComponentPreviews
@Composable
private fun RecordEditorOtherTimePreview() = SheetPreview {
    RecordEditorFields(
        editor = forgottenExitEditor.copy(form = EditorForm.MarkTime(MarkKind.EXIT, 14 * 60, reasonText = "Olvidó marcar la salida")),
        state = PreviewAttendance.review,
        onIntent = {},
    )
}

private val forgottenExitEditor = RecordEditor(
    employeeId = PreviewPeople.waiter.id,
    record = PreviewAttendance.forgottenExit,
    shift = PreviewAttendance.data.shifts.first(),
)
