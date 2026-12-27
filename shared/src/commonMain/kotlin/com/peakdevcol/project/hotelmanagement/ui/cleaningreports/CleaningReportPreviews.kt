package com.peakdevcol.project.hotelmanagement.ui.cleaningreports

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.CLEANING_REPORT_TYPES
import com.peakdevcol.project.hotelmanagement.domain.model.CleanerSummary
import com.peakdevcol.project.hotelmanagement.domain.model.CleaningReport
import com.peakdevcol.project.hotelmanagement.domain.model.CleaningTypeSummary
import com.peakdevcol.project.hotelmanagement.domain.model.PendingAtClose
import com.peakdevcol.project.hotelmanagement.domain.model.PendingCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.SheetPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.previewNow
import com.peakdevcol.project.hotelmanagement.ui.preview.previewToday

@PhonePreviews
@WidePreviews
@Composable
private fun CleaningReportPreview() = ScreenPreview {
    CleaningReportContent(state = CleaningReportState(month = month, currentMonth = month, report = report, isLoading = false), onIntent = {}, onBack = {})
}

@ComponentPreviews
@Composable
private fun PendingDayPreview() = SheetPreview {
    PendingDayFields(pending = report.pendingByDay.first())
}

private val month = ReportMonth(2026, 12)

private val report = CleaningReport(
    month = month,
    byPerson = listOf(CleanerSummary(PreviewPeople.housekeeper.id, PreviewPeople.housekeeper.fullName, CLEANING_REPORT_TYPES.associateWith { 12 }, notDone = 2, averageMinutes = 32)),
    byType = CLEANING_REPORT_TYPES.map { CleaningTypeSummary(it, done = 12, notDone = 2, cancelled = 1, averageMinutes = 32) },
    pendingByDay = listOf(
        PendingAtClose(previewToday, listOf(PendingCleaning(203, TaskType.DEPARTURE), PendingCleaning(301, TaskType.STAYOVER)), isToday = true),
        PendingAtClose(previewToday.plusDays(-1), emptyList(), isToday = false),
    ),
    averageMinutes = 32,
    measured = 48,
    readAt = previewNow,
)
