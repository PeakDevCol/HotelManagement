package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenanceReportData
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskResolution
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.firstCostMonth
import com.peakdevcol.project.hotelmanagement.domain.model.maintenanceReport
import com.peakdevcol.project.hotelmanagement.domain.usecase.CurrentReportMonthUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadMaintenanceReportUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadRoomHistoryUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomBlockRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTaskQueryRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.technician
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** RF-TAR-08 and RF-TAR-09 for maintenance, with decisions 4A and 5A of the fifth PR of M14. */
class MaintenanceReportTest {
    private val december = ReportMonth(2026, 12)
    private val now = Instant.parse("2026-12-20T15:00:00Z")
    private val settings = HotelSettings(maintenanceUrgentHours = 2, maintenanceNormalDays = 3)
    private val rooms = listOf(room("r-305", 305), room("r-401", 401))

    private fun task(id: String, priority: TaskPriority, createdAt: String, startedAt: String? = null, state: TaskState = TaskState.PENDING) =
        damageTask(id, priority = priority, state = state, createdAt = Instant.parse(createdAt), startedAt = startedAt?.let(Instant::parse))

    // Reported long before, so the finished tasks never count in the month they are reported.
    private fun finished(id: String, at: String, cost: Long?) =
        damageTask(id, state = TaskState.DONE, createdAt = Instant.parse("2026-01-05T13:00:00Z")).copy(finishedAt = Instant.parse(at), resolution = TaskResolution(work = "Listo", cost = cost, minutes = 30))

    private fun block(id: String, roomId: String, from: CalendarDate, until: CalendarDate, active: Boolean = true) =
        RoomBlock(id = id, roomId = roomId, stay = Stay(from, until), reason = "Daño", taskId = "t-$id", createdBy = "carlos", active = active)

    private fun data(
        open: List<RoomTask> = emptyList(),
        created: List<RoomTask> = emptyList(),
        finished: List<RoomTask> = emptyList(),
        blocks: List<RoomBlock> = emptyList(),
    ) = MaintenanceReportData(open, created, finished, blocks, rooms)

    @Test
    fun theMonthsGoBackAndForthAcrossTheYears() {
        assertEquals(ReportMonth(2025, 12), ReportMonth(2026, 1).previous())
        assertEquals(ReportMonth(2027, 1), december.next())
        assertEquals(ReportMonth(2025, 10), ReportMonth(2026, 3).firstCostMonth())
        assertEquals(CalendarDate(2027, 1, 1), december.endDay)
    }

    @Test
    fun theOpenTasksAreCountedByPriorityWithTheOldestOne() {
        val open = listOf(
            task("u1", TaskPriority.URGENT, "2026-12-18T13:00:00Z"),
            task("u2", TaskPriority.URGENT, "2026-12-15T13:00:00Z"),
            task("h1", TaskPriority.HIGH, "2026-12-19T13:00:00Z", state = TaskState.IN_PROGRESS),
        )

        val report = maintenanceReport(december, data(open = open), settings, now)

        assertEquals(listOf(2, 1, 0, 0), report.openByPriority.map { it.count })
        assertEquals(Instant.parse("2026-12-15T13:00:00Z"), report.openByPriority.first().oldestReportedAt)
        assertNull(report.openByPriority.last().oldestReportedAt)
        assertEquals(3, report.openCount)
        assertEquals(now, report.readAt)
    }

    @Test
    fun startedInTimeCountsOnlyTheTasksWhoseDeadlineAlreadyCame() {
        val created = listOf(
            task("on-time", TaskPriority.URGENT, "2026-12-05T13:00:00Z", startedAt = "2026-12-05T14:00:00Z"),
            task("started-late", TaskPriority.URGENT, "2026-12-06T13:00:00Z", startedAt = "2026-12-06T16:00:00Z"),
            task("never-started", TaskPriority.NORMAL, "2026-12-07T13:00:00Z"),
            task("still-in-time", TaskPriority.NORMAL, "2026-12-19T13:00:00Z"),
            task("no-deadline", TaskPriority.LOW, "2026-12-08T13:00:00Z"),
            task("cancelled", TaskPriority.URGENT, "2026-12-09T13:00:00Z", state = TaskState.CANCELLED),
        )

        val report = maintenanceReport(december, data(created = created), settings, now)

        assertEquals(1 to 2, report.startedOnTime to report.startedLate)
        assertEquals(33, report.startedOnTimePercent)
        assertNull(maintenanceReport(december, data(), settings, now).startedOnTimePercent)
    }

    @Test
    fun theBlockedNightsAreOnlyThoseInsideTheMonth() {
        val blocks = listOf(
            block("b1", "r-305", CalendarDate(2026, 11, 28), CalendarDate(2026, 12, 3)),
            block("b2", "r-401", CalendarDate(2026, 12, 10), CalendarDate(2026, 12, 14), active = false),
            block("b3", "r-305", CalendarDate(2026, 12, 30), CalendarDate(2027, 1, 2)),
            block("b4", "r-401", CalendarDate(2026, 11, 1), CalendarDate(2026, 11, 5)),
        )

        val report = maintenanceReport(december, data(blocks = blocks), settings, now)

        assertEquals(listOf(305 to 4, 401 to 4), report.blockedNights.map { it.roomNumber to it.nights })
    }

    @Test
    fun theCostsGoByTheMonthOfTheOperationalDayTheTaskWasFinished() {
        val finished = listOf(
            finished("dec-1", "2026-12-03T15:00:00Z", 50_000),
            finished("dec-2", "2026-12-10T15:00:00Z", null),
            finished("nov-1", "2026-11-20T15:00:00Z", 120_000),
            // 5:00 a. m. in Bogotá of December 1 is still the operational day of November 30.
            finished("nov-2", "2026-12-01T10:00:00Z", 10_000),
        )

        val report = maintenanceReport(december, data(finished = finished), settings, now)

        assertEquals((7..12).map { ReportMonth(2026, it) }, report.costs.map { it.month })
        assertEquals(listOf(0L, 0L, 0L, 0L, 130_000L, 50_000L), report.costs.map { it.cost })
        assertEquals(listOf(0, 0, 0, 0, 2, 2), report.costs.map { it.finishedTasks })
        assertEquals(50_000, report.monthCost)
    }

    @Test
    fun theReportReadsOnlyTheRangesOfItsMonth() = runTest {
        val queries = FakeTaskQueryRepository(
            task("in-month", TaskPriority.URGENT, "2026-12-05T13:00:00Z", startedAt = "2026-12-05T14:00:00Z"),
            // 5:00 a. m. of December 1 in Bogotá belongs to November.
            task("november", TaskPriority.URGENT, "2026-12-01T10:00:00Z"),
            finished("dec-1", "2026-12-03T15:00:00Z", 50_000),
            finished("too-old", "2026-06-15T15:00:00Z", 999_000),
        )
        val load = LoadMaintenanceReportUseCase(
            taskReportRepository = queries,
            roomTaskRepository = FakeRoomTaskRepository(task("open", TaskPriority.HIGH, "2026-12-19T13:00:00Z")),
            roomBlockRepository = FakeRoomBlockRepository(block("b1", "r-305", CalendarDate(2026, 12, 1), CalendarDate(2026, 12, 3))),
            roomRepository = FakeRoomRepository(*rooms.toTypedArray()),
            settingsRepository = FakeSettingsRepository(settings),
            clock = clockAt("2026-12-20T15:00:00Z"),
        )

        val report = load(december).getOrThrow()

        assertEquals(1 to 0, report.startedOnTime to report.startedLate)
        assertEquals(listOf(0L, 0L, 0L, 0L, 0L, 50_000L), report.costs.map { it.cost })
        assertEquals(1, report.openCount)
        assertEquals(listOf(305 to 2), report.blockedNights.map { it.roomNumber to it.nights })
        assertEquals(december, CurrentReportMonthUseCase(FakeSettingsRepository(), clockAt("2026-12-20T15:00:00Z")).invoke())
    }

    @Test
    fun theHistoryOfARoomComesTwentyAtATimeFromTheNewest() = runTest {
        val tasks = (1..25).map { n ->
            damageTask("t-$n", createdBy = "ana", assignedTo = "carlos", createdAt = Instant.parse("2026-11-01T13:00:00Z").plus(kotlin.time.Duration.parse("${n}h")))
        } + damageTask("other-room", roomId = "r-401")
        val load = LoadRoomHistoryUseCase(FakeTaskQueryRepository(*tasks.toTypedArray()), FakeUserRepository(employee("ana", "Ana Rojas"), technician("carlos", "Carlos Pérez")))

        val first = load("r-305").getOrThrow()
        val second = load("r-305", after = first.entries.last().task).getOrThrow()

        assertEquals(20, first.entries.size)
        assertTrue(first.hasMore)
        assertEquals("t-25", first.entries.first().task.id)
        assertEquals("Ana Rojas" to "Carlos Pérez", first.entries.first().reportedByName to first.entries.first().assignedToName)
        assertEquals((5 downTo 1).map { "t-$it" }, second.entries.map { it.task.id })
        assertFalse(second.hasMore)
    }
}
