package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.usecase.CurrentReportMonthUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadCleaningReportUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveOpenTaskIdsUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTaskQueryRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.cleaning
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.ui.cleaningreports.CleaningReportIntent
import com.peakdevcol.project.hotelmanagement.ui.cleaningreports.CleaningReportViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** RF-TAR-09 for cleaning with decisions 2A and 5A of the fourth PR of M15. */
class CleaningReportViewModelTest : MainDispatcherTest() {
    private val stayover = cleaning("c1", TaskType.STAYOVER, createdAt = Instant.parse("2026-12-03T12:00:00Z"))
    private val queries = FakeTaskQueryRepository(stayover)
    private val openTasks = FakeRoomTaskRepository(stayover)
    private val settings = FakeSettingsRepository()

    private fun viewModel() = CleaningReportViewModel(
        CurrentReportMonthUseCase(settings, clockAt("2026-12-05T15:00:00Z")),
        LoadCleaningReportUseCase(queries, openTasks, FakeRoomRepository(room("r-305", 305)), FakeUserRepository(), settings, clockAt("2026-12-05T15:00:00Z")),
        ObserveOpenTaskIdsUseCase(openTasks),
    )

    @Test
    fun itOpensOnTheCurrentMonthAndGoesBackButNotPastIt() {
        val viewModel = viewModel()
        assertEquals(ReportMonth(2026, 12), viewModel.state.value.report?.month)
        assertFalse(viewModel.state.value.canGoForward)

        viewModel.onIntent(CleaningReportIntent.NextMonth)
        assertEquals(ReportMonth(2026, 12), viewModel.state.value.month)
        viewModel.onIntent(CleaningReportIntent.PreviousMonth)

        assertEquals(ReportMonth(2026, 11), viewModel.state.value.report?.month)
        assertTrue(viewModel.state.value.canGoForward)
    }

    @Test
    fun aDayOpensWithItsRoomsAndClosesWhenTheMonthChanges() {
        val viewModel = viewModel()

        viewModel.onIntent(CleaningReportIntent.OpenDay(CalendarDate(2026, 12, 4)))
        assertEquals(listOf(305), viewModel.state.value.openPending?.cleanings?.map { it.roomNumber })
        viewModel.onIntent(CleaningReportIntent.CloseDay)
        assertNull(viewModel.state.value.openPending)

        viewModel.onIntent(CleaningReportIntent.OpenDay(CalendarDate(2026, 12, 4)))
        viewModel.onIntent(CleaningReportIntent.PreviousMonth)
        assertNull(viewModel.state.value.openDay)
    }

    @Test
    fun aCleaningDoneWhileTheScreenWasLeftLeavesThePendingWhenItComesBack() {
        val viewModel = viewModel().also { it.state.shown() }
        assertEquals(1, viewModel.state.value.report?.pendingByDay?.first()?.count)

        val done = stayover.copy(state = TaskState.DONE, finishedAt = Instant.parse("2026-12-05T14:00:00Z"))
        queries.tasks.value = listOf(done)
        openTasks.tasks.value = listOf(done)
        viewModel.state.leftAndShownAgain()

        assertEquals(0, viewModel.state.value.report?.pendingByDay?.first()?.count)
        assertEquals(2, queries.reportReads)
    }

    @Test
    fun withNoCleaningFinishedOrCreatedComingBackReadsNothing() {
        val viewModel = viewModel().also { it.state.shown() }

        viewModel.state.leftAndShownAgain()

        assertEquals(1, queries.reportReads)
    }

    @Test
    fun aFailedReadSaysSoAndIsRetried() {
        queries.readFailure = IllegalStateException("offline")
        val viewModel = viewModel()
        assertTrue(viewModel.state.value.loadFailed)

        queries.readFailure = null
        viewModel.onIntent(CleaningReportIntent.Retry)

        assertFalse(viewModel.state.value.loadFailed)
        assertEquals(1, viewModel.state.value.report?.pendingByDay?.first()?.count)
    }
}
