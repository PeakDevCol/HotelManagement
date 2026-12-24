package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.PlanError
import com.peakdevcol.project.hotelmanagement.domain.model.PlanScope
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.TaskResolution
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.usecase.CurrentReportMonthUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.HotelToday
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadMaintenanceReportUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadRoomHistoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveMaintenancePlansUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveOpenTaskIdsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRoomsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveMaintenancePlanUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeMaintenancePlanRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomBlockRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTaskQueryRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.plan
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.roomType
import com.peakdevcol.project.hotelmanagement.ui.maintenance.MaintenanceEffect
import com.peakdevcol.project.hotelmanagement.ui.maintenance.MaintenanceIntent
import com.peakdevcol.project.hotelmanagement.ui.maintenance.MaintenanceReportIntent
import com.peakdevcol.project.hotelmanagement.ui.maintenance.MaintenanceReportViewModel
import com.peakdevcol.project.hotelmanagement.ui.maintenance.MaintenanceTab
import com.peakdevcol.project.hotelmanagement.ui.maintenance.MaintenanceViewModel
import com.peakdevcol.project.hotelmanagement.ui.maintenance.PlanScopeKind
import com.peakdevcol.project.hotelmanagement.ui.maintenance.RoomHistoryIntent
import com.peakdevcol.project.hotelmanagement.ui.maintenance.RoomHistoryViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** RF-MAN-06, RF-TAR-08 and RF-TAR-09 with decisions 1A to 5A of the fifth PR of M14. */
class MaintenanceViewModelsTest : MainDispatcherTest() {
    private val clock = clockAt("2026-12-02T15:00:00Z")
    private val settings = FakeSettingsRepository()
    private val rooms = FakeRoomRepository(room("r-305", 305), room("r-401", 401, roomTypeId = "suite"))
    private val plans = FakeMaintenancePlanRepository(plan("filters", startDate = CalendarDate(2026, 11, 2)))

    private fun maintenance() = MaintenanceViewModel(
        ObserveMaintenancePlansUseCase(plans, rooms, FakeRoomTypeRepository(roomType("suite", "Suite")), settings, clock),
        SaveMaintenancePlanUseCase(FakeAuthRepository(userId = "admin"), plans, HotelToday(settings, clock)),
    ).also { it.state.shown() }

    @Test
    fun theSectionOpensOnThePlansAndChangesTab() {
        val viewModel = maintenance()

        assertEquals(MaintenanceTab.PLANS, viewModel.state.value.tab)
        assertEquals(listOf("filters"), viewModel.state.value.board.plans.map { it.id })
        viewModel.onIntent(MaintenanceIntent.SelectTab(MaintenanceTab.REPORTS))
        assertEquals(MaintenanceTab.REPORTS, viewModel.state.value.tab)
    }

    @Test
    fun aNewPlanStartsTodayAndAMissingFieldStaysWithItsError() = runTest {
        val viewModel = maintenance()
        viewModel.onIntent(MaintenanceIntent.NewPlan)
        assertEquals(CalendarDate(2026, 12, 2), viewModel.state.value.editor?.startDate)

        viewModel.onIntent(MaintenanceIntent.EveryDaysChange("90 días"))
        viewModel.onIntent(MaintenanceIntent.Save)

        assertEquals(PlanError.BlankTitle, viewModel.state.value.editor?.error)
        assertEquals("90", viewModel.state.value.editor?.everyDaysText)
        viewModel.onIntent(MaintenanceIntent.TitleChange("Revisar duchas"))
        assertNull(viewModel.state.value.editor?.error)
        viewModel.onIntent(MaintenanceIntent.ScopeChange(PlanScopeKind.SOME_ROOMS))
        viewModel.onIntent(MaintenanceIntent.Save)
        assertEquals(PlanError.NoRooms, viewModel.state.value.editor?.error)

        viewModel.onIntent(MaintenanceIntent.ToggleRoom("r-305"))
        viewModel.onIntent(MaintenanceIntent.ToggleRoom("r-401"))
        viewModel.onIntent(MaintenanceIntent.ToggleRoom("r-401"))
        viewModel.onIntent(MaintenanceIntent.PickStart)
        assertTrue(viewModel.state.value.isPickingStart)
        viewModel.onIntent(MaintenanceIntent.StartChosen(CalendarDate(2026, 12, 9).epochDay))
        viewModel.onIntent(MaintenanceIntent.Save)

        assertEquals(MaintenanceEffect.Saved("Revisar duchas"), viewModel.effects.first())
        assertNull(viewModel.state.value.editor)
        val saved = plans.plans.value.first { it.title == "Revisar duchas" }
        assertEquals(PlanScope.SomeRooms(setOf("r-305")), saved.scope)
        assertEquals(90 to CalendarDate(2026, 12, 9), saved.everyDays to saved.startDate)
    }

    @Test
    fun aPlanIsEditedFromWhatItHasAndCanBeDeactivated() = runTest {
        plans.plans.value = listOf(plan("suites", scope = PlanScope.OfType("suite"), everyDays = 60, startDate = CalendarDate(2026, 11, 2)))
        val viewModel = maintenance()

        viewModel.onIntent(MaintenanceIntent.EditPlan("suites"))
        val editor = assertNotNull(viewModel.state.value.editor)
        assertEquals(PlanScopeKind.ROOM_TYPE to "suite", editor.scopeKind to editor.roomTypeId)
        assertEquals("60", editor.everyDaysText)
        viewModel.onIntent(MaintenanceIntent.ActiveChange(false))
        viewModel.onIntent(MaintenanceIntent.Save)

        assertEquals(MaintenanceEffect.Saved("Limpiar los filtros del aire"), viewModel.effects.first())
        assertFalse(plans.plans.value.single().active)
        assertEquals(CalendarDate(2026, 11, 2), plans.plans.value.single().startDate)
    }

    @Test
    fun closingThePlanLeavesItAsItWas() {
        val viewModel = maintenance()
        viewModel.onIntent(MaintenanceIntent.EditPlan("filters"))
        viewModel.onIntent(MaintenanceIntent.TitleChange("Otra cosa"))

        viewModel.onIntent(MaintenanceIntent.CloseEditor)

        assertNull(viewModel.state.value.editor)
        assertEquals("Limpiar los filtros del aire", plans.plans.value.single().title)
    }

    @Test
    fun plansThatCannotBeReadOfferToTryAgain() {
        plans.readFailure = IllegalStateException("offline")
        val viewModel = maintenance()
        assertTrue(viewModel.state.value.loadFailed)

        plans.readFailure = null
        viewModel.onIntent(MaintenanceIntent.Retry)
        assertEquals(1, viewModel.state.value.board.plans.size)
    }

    private val history = FakeTaskQueryRepository(
        *(1..23).map { damageTask("t-$it", createdAt = Instant.parse("2026-11-01T13:00:00Z").plus(kotlin.time.Duration.parse("${it}h"))) }.toTypedArray(),
        damageTask("in-401", roomId = "r-401"),
    )

    private fun roomHistory() = RoomHistoryViewModel(ObserveRoomsUseCase(rooms), LoadRoomHistoryUseCase(history, FakeUserRepository(employee("ana", "Ana Rojas")))).also { it.state.shown() }

    @Test
    fun aRoomShowsItsTasksAndMoreOnRequest() {
        val viewModel = roomHistory()
        assertEquals(listOf(305, 401), viewModel.state.value.rooms.map { it.number })

        viewModel.onIntent(RoomHistoryIntent.SelectRoom("r-305"))
        assertEquals(20, viewModel.state.value.entries.size)
        assertTrue(viewModel.state.value.hasMore)

        viewModel.onIntent(RoomHistoryIntent.LoadMore)
        assertEquals(23, viewModel.state.value.entries.size)
        assertFalse(viewModel.state.value.hasMore)
        assertEquals("Ana Rojas", viewModel.state.value.entries.first().reportedByName)

        viewModel.onIntent(RoomHistoryIntent.ChangeRoom)
        assertNull(viewModel.state.value.roomId)
        viewModel.onIntent(RoomHistoryIntent.SelectRoom("r-401"))
        assertEquals(listOf("in-401"), viewModel.state.value.entries.map { it.task.id })
    }

    @Test
    fun aTaskReportedWhileTheScreenWasLeftShowsWhenItComesBack() {
        val viewModel = roomHistory()
        viewModel.onIntent(RoomHistoryIntent.SelectRoom("r-401"))

        history.tasks.value += damageTask("new-401", roomId = "r-401", createdAt = Instant.parse("2026-12-02T14:00:00Z"))
        viewModel.state.leftAndShownAgain()

        assertEquals(listOf("new-401", "in-401"), viewModel.state.value.entries.map { it.task.id })
    }

    @Test
    fun theOlderPagesAreNotReadAgainWhenTheScreenComesBack() {
        val viewModel = roomHistory()
        viewModel.onIntent(RoomHistoryIntent.SelectRoom("r-305"))
        viewModel.onIntent(RoomHistoryIntent.LoadMore)

        viewModel.state.leftAndShownAgain()

        assertEquals(2, history.historyReads.size)
        assertEquals(23, viewModel.state.value.entries.size)
    }

    @Test
    fun aHistoryThatCannotBeReadOffersToTryAgain() {
        history.readFailure = IllegalStateException("offline")
        val viewModel = roomHistory()

        viewModel.onIntent(RoomHistoryIntent.SelectRoom("r-305"))
        assertTrue(viewModel.state.value.loadFailed)

        history.readFailure = null
        viewModel.onIntent(RoomHistoryIntent.Retry)
        assertFalse(viewModel.state.value.loadFailed)
        assertEquals(20, viewModel.state.value.entries.size)
    }

    private val reportTasks = FakeTaskQueryRepository(
        damageTask("done", state = TaskState.DONE, createdAt = Instant.parse("2026-10-05T13:00:00Z"))
            .copy(finishedAt = Instant.parse("2026-11-10T15:00:00Z"), resolution = TaskResolution(work = "Listo", cost = 80_000, minutes = 30)),
    )

    private val openReportTasks = FakeRoomTaskRepository()

    private fun report() = MaintenanceReportViewModel(
        CurrentReportMonthUseCase(settings, clock),
        LoadMaintenanceReportUseCase(reportTasks, openReportTasks, FakeRoomBlockRepository(), rooms, FakeSettingsRepository(HotelSettings()), clock),
        ObserveOpenTaskIdsUseCase(openReportTasks),
    )

    @Test
    fun theReportOpensOnThisMonthAndGoesBackButNotPastIt() {
        val viewModel = report()
        assertEquals(ReportMonth(2026, 12), viewModel.state.value.report?.month)
        assertEquals(80_000, viewModel.state.value.report?.costs?.single { it.month == ReportMonth(2026, 11) }?.cost)
        assertFalse(viewModel.state.value.canGoForward)

        viewModel.onIntent(MaintenanceReportIntent.NextMonth)
        assertEquals(ReportMonth(2026, 12), viewModel.state.value.month)

        viewModel.onIntent(MaintenanceReportIntent.PreviousMonth)
        assertEquals(ReportMonth(2026, 11), viewModel.state.value.report?.month)
        assertEquals(80_000, viewModel.state.value.report?.monthCost)
        assertTrue(viewModel.state.value.canGoForward)
    }

    @Test
    fun aRepairFinishedWhileTheScreenWasLeftShowsWhenItComesBack() {
        val damage = damageTask("repaired", createdAt = Instant.parse("2026-12-01T13:00:00Z"))
        openReportTasks.tasks.value = listOf(damage)
        val viewModel = report().also { it.state.shown() }

        val repaired = damage.copy(state = TaskState.DONE, finishedAt = Instant.parse("2026-12-02T14:00:00Z"), resolution = TaskResolution(work = "Listo", cost = 20_000, minutes = 15))
        reportTasks.tasks.value += repaired
        openReportTasks.tasks.value = listOf(repaired)
        viewModel.state.leftAndShownAgain()

        assertEquals(20_000, viewModel.state.value.report?.monthCost)
    }

    @Test
    fun withNoMaintenanceFinishedOrCreatedComingBackReadsNothing() {
        val viewModel = report().also { it.state.shown() }

        viewModel.state.leftAndShownAgain()

        assertEquals(1, reportTasks.reportReads)
    }

    @Test
    fun aReportThatCannotBeReadOffersToTryAgain() {
        reportTasks.readFailure = IllegalStateException("offline")
        val viewModel = report()
        assertTrue(viewModel.state.value.loadFailed)

        reportTasks.readFailure = null
        viewModel.onIntent(MaintenanceReportIntent.Retry)
        assertFalse(viewModel.state.value.loadFailed)
        assertNotNull(viewModel.state.value.report)
    }
}
