package com.peakdevcol.project.hotelmanagement.ui.preview

import com.peakdevcol.project.hotelmanagement.domain.model.AttendanceData
import com.peakdevcol.project.hotelmanagement.domain.model.AttendancePeriod
import com.peakdevcol.project.hotelmanagement.domain.model.AttendanceRecord
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.Mark
import com.peakdevcol.project.hotelmanagement.domain.model.MarkSource
import com.peakdevcol.project.hotelmanagement.domain.model.OpenEntry
import com.peakdevcol.project.hotelmanagement.domain.model.ShiftDraft
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.at
import com.peakdevcol.project.hotelmanagement.domain.model.report
import com.peakdevcol.project.hotelmanagement.domain.model.toEmployee
import com.peakdevcol.project.hotelmanagement.domain.usecase.WorkingEntry
import com.peakdevcol.project.hotelmanagement.ui.attendancereview.AttendanceReviewState
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Made-up shifts and marks of the days before [previewToday]. */
internal object PreviewAttendance {
    val morning = shift("morning", PreviewPeople.receptionist.id, previewToday, startHour = 6, endHour = 14)
    val night = shift("night", PreviewPeople.waiter.id, previewToday, startHour = 22, endHour = 6)

    val openRecord = AttendanceRecord(id = "open", employeeId = PreviewPeople.receptionist.id, clockIn = phoneMark(previewNow - 5.hours))
    val openEntry = OpenEntry(openRecord, forgottenAt = previewNow + 11.hours)
    val working = listOf(WorkingEntry(openEntry, PreviewPeople.receptionist.fullName))

    /** An entry of yesterday whose exit nobody marked. */
    val forgottenExit = AttendanceRecord(id = "forgotten", employeeId = PreviewPeople.waiter.id, clockIn = phoneMark(previewNow - 29.hours))

    private val period = AttendancePeriod(CalendarDate(2026, 12, 16), CalendarDate(2026, 12, 31))
    private val yesterday = previewToday.plusDays(-1)
    val data = AttendanceData(
        period = period,
        shifts = listOf(
            shift("waiter-shift", PreviewPeople.waiter.id, yesterday, startHour = 6, endHour = 14),
            shift("reception-shift", PreviewPeople.receptionist.id, yesterday, startHour = 6, endHour = 14),
        ),
        records = listOf(
            forgottenExit,
            AttendanceRecord("complete", PreviewPeople.receptionist.id, clockIn = phoneMark(previewNow - 29.hours + 25.minutes), clockOut = phoneMark(previewNow - 21.hours)),
        ),
        lateToleranceMinutes = 10,
        maxOpenEntryHours = 16,
    )
    val review = AttendanceReviewState(
        today = previewToday,
        now = previewNow,
        period = period,
        isLoading = false,
        data = data,
        loadedAt = previewNow,
        report = data.report(previewNow),
        openEntries = listOf(forgottenExit),
        pendingExits = listOf(forgottenExit),
        employees = PreviewPeople.employees.map(User::toEmployee),
    )

    private fun phoneMark(at: Instant) = Mark(at = at, deviceTime = at, source = MarkSource.PHONE, distanceMeters = 20, accuracyMeters = 12)

    private fun shift(id: String, employeeId: String, day: CalendarDate, startHour: Int, endHour: Int) =
        ShiftDraft(employeeId, day, startHour * 60, endHour * 60).toShift(id).getOrThrow()
}
