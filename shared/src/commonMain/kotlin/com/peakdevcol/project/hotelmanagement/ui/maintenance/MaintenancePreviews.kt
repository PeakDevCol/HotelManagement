package com.peakdevcol.project.hotelmanagement.ui.maintenance

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.BlockedNights
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenancePlan
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenanceReport
import com.peakdevcol.project.hotelmanagement.domain.model.MonthCost
import com.peakdevcol.project.hotelmanagement.domain.model.OpenTasksOfPriority
import com.peakdevcol.project.hotelmanagement.domain.model.PlanBoard
import com.peakdevcol.project.hotelmanagement.domain.model.PlanScope
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.RoomHistoryEntry
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskResolution
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewRooms
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewTasks
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.SheetPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.previewNow
import com.peakdevcol.project.hotelmanagement.ui.preview.previewToday
import kotlin.time.Duration.Companion.hours

@PhonePreviews
@WidePreviews
@Composable
private fun MaintenancePlansPreview() = ScreenPreview {
    MaintenanceContent(state = maintenanceState, onIntent = {}, onBack = {}) { MaintenancePlansContent(state = maintenanceState, onIntent = {}) }
}

@ComponentPreviews
@Composable
private fun PlanEditorPreview() = SheetPreview {
    val editor = PlanEditor(planId = "filters", title = "Limpiar los filtros del aire", scopeKind = PlanScopeKind.ROOM_TYPE, roomTypeId = "double", everyDaysText = "30", startDate = previewToday)
    PlanEditorFields(editor = editor, state = maintenanceState.copy(editor = editor), onIntent = {})
}

@PhonePreviews
@Composable
private fun RoomHistoryPickerPreview() = ScreenPreview {
    RoomHistoryContent(state = RoomHistoryState(rooms = rooms), onIntent = {})
}

@PhonePreviews
@Composable
private fun RoomHistoryPreview() = ScreenPreview {
    val done = PreviewTasks.inProgress.task.copy(
        state = TaskState.DONE,
        finishedAt = previewNow,
        resolution = TaskResolution(work = "Se cambió el cable de corriente", materials = "Cable", cost = 25_000, minutes = 30),
    )
    RoomHistoryContent(
        state = RoomHistoryState(
            rooms = rooms,
            roomId = rooms.first().id,
            entries = listOf(RoomHistoryEntry(done, PreviewPeople.receptionist.fullName, PreviewPeople.technician.fullName)),
        ),
        onIntent = {},
    )
}

@PhonePreviews
@Composable
private fun MaintenanceReportPreview() = ScreenPreview {
    MaintenanceReportContent(state = MaintenanceReportState(month = month, currentMonth = month, report = report, isLoading = false), onIntent = {})
}

private val month = ReportMonth(2026, 12)
private val rooms = PreviewRooms.board.rooms.map { it.room }

private val maintenanceState = MaintenanceState(
    isLoading = false,
    board = PlanBoard(
        plans = listOf(
            MaintenancePlan("filters", "Limpiar los filtros del aire", PlanScope.AllRooms, everyDays = 30, startDate = CalendarDate(2026, 12, 1)),
            MaintenancePlan("paint", "Pintar", PlanScope.OfType("suite"), everyDays = 365, startDate = CalendarDate(2026, 11, 2), active = false),
        ),
        rooms = rooms,
        roomTypes = PreviewRooms.types,
        today = previewToday,
    ),
)

private val report = MaintenanceReport(
    month = month,
    openByPriority = TaskPriority.entries.mapIndexed { index, priority -> OpenTasksOfPriority(priority, index + 1, previewNow - ((index + 1) * 5).hours) },
    startedOnTimePercent = 80,
    startedOnTime = 12,
    startedLate = 3,
    blockedNights = listOf(BlockedNights(305, 3)),
    costs = (7..12).map { MonthCost(ReportMonth(2026, it), it * 45_000L, it) },
    readAt = previewNow,
)
