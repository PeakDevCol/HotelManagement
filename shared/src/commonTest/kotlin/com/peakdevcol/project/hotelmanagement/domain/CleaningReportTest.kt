package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.CleaningOutcome
import com.peakdevcol.project.hotelmanagement.domain.model.CleaningReportData
import com.peakdevcol.project.hotelmanagement.domain.model.EndedCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.NotDoneReason
import com.peakdevcol.project.hotelmanagement.domain.model.PendingCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.model.cleaningReport
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadCleaningReportUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTaskQueryRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.cleaning
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.housekeeper
import com.peakdevcol.project.hotelmanagement.fakes.room
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** RF-TAR-09 for cleaning with decisions 2A to 5A of the fourth PR of M15. Bogotá is UTC-5 and the day starts at 6:00 a. m. */
class CleaningReportTest {
    private val december = ReportMonth(2026, 12)
    private val now = Instant.parse("2026-12-05T15:00:00Z")
    private val rooms = listOf(room("r-305", 305), room("r-401", 401))
    private val names = mapOf("lina" to "Lina Torres", "rosa" to "Rosa Díaz")

    private fun at(text: String) = Instant.parse(text)

    private fun done(id: String, type: TaskType, by: String, created: String, started: String, finished: String, restarted: String? = null) =
        cleaning(id, type, state = TaskState.DONE, assignedTo = by, createdAt = at(created))
            .copy(startedAt = at(started), restartedAt = restarted?.let(::at), finishedAt = at(finished))

    private fun notDone(id: String, by: String?, reason: NotDoneReason, created: String, notDoneAt: String) =
        cleaning(id, TaskType.STAYOVER, state = TaskState.NOT_DONE, assignedTo = by, createdAt = at(created)).copy(notDoneReason = reason, notDoneAt = at(notDoneAt))

    private val month = listOf(
        done("d1", TaskType.DEPARTURE, "lina", "2026-12-02T12:00:00Z", "2026-12-02T13:00:00Z", "2026-12-02T13:40:00Z"),
        // Left for "no molestar" once started: four hours of waiting do not count.
        done("d2", TaskType.STAYOVER, "lina", "2026-12-03T11:00:00Z", "2026-12-03T13:00:00Z", "2026-12-03T17:20:00Z", restarted = "2026-12-03T17:00:00Z"),
        done("d3", TaskType.STAYOVER, "rosa", "2026-12-03T11:00:00Z", "2026-12-03T14:00:00Z", "2026-12-03T14:30:00Z"),
        notDone("n1", "rosa", NotDoneReason.REFUSED, "2026-12-03T11:00:00Z", "2026-12-03T15:00:00Z"),
        notDone("n2", "lina", NotDoneReason.GUEST_LEFT, "2026-12-03T11:00:00Z", "2026-12-04T12:00:00Z"),
        notDone("dnd", "lina", NotDoneReason.DO_NOT_DISTURB, "2026-12-04T11:00:00Z", "2026-12-04T14:00:00Z"),
        cleaning("c1", TaskType.DEEP, state = TaskState.CANCELLED, createdAt = at("2026-12-02T11:00:00Z")).copy(cancelledAt = at("2026-12-04T16:00:00Z")),
        // Finished on the last day of November, 6:00 a. m. of December 1 not reached yet.
        done("november", TaskType.DEPARTURE, "rosa", "2026-11-30T12:00:00Z", "2026-11-30T13:00:00Z", "2026-12-01T10:00:00Z"),
        cleaning("carried", TaskType.STAYOVER, roomId = "r-401", createdAt = at("2026-11-30T12:00:00Z")),
    )

    private fun report(tasks: List<RoomTask> = month) = cleaningReport(december, CleaningReportData(tasks, rooms, names), HotelSettings(), now)

    @Test
    fun eachCleaningCountsForWhoHadItWithItsTimeWithoutTheWaitOfDoNotDisturb() {
        val report = report()

        assertEquals(listOf("lina", "rosa"), report.byPerson.map { it.userId })
        val lina = report.byPerson.first()
        assertEquals(mapOf(TaskType.DEPARTURE to 1, TaskType.STAYOVER to 1), lina.doneByType)
        // Who left closed n2, so only the "no molestar" one is hers.
        assertEquals(Triple("Lina Torres", 1, 30), Triple(lina.name, lina.notDone, lina.averageMinutes))
        assertEquals(Triple(1, 1, 30), report.byPerson.last().let { Triple(it.done, it.notDone, it.averageMinutes) })
        assertEquals(30 to 3, report.averageMinutes to report.measured)
    }

    @Test
    fun eachKindSaysWhatWasDoneNotDoneAndCancelled() {
        val byType = report().byType.associateBy { it.type }

        assertEquals(listOf(TaskType.DEPARTURE, TaskType.STAYOVER, TaskType.DEEP, TaskType.TOUCH_UP), report().byType.map { it.type })
        assertEquals(listOf(1, 0, 0, 40), byType.getValue(TaskType.DEPARTURE).let { listOf(it.done, it.notDone, it.cancelled, it.averageMinutes) })
        assertEquals(listOf(2, 3, 0, 25), byType.getValue(TaskType.STAYOVER).let { listOf(it.done, it.notDone, it.cancelled, it.averageMinutes) })
        assertEquals(1, byType.getValue(TaskType.DEEP).cancelled)
        assertEquals(null, byType.getValue(TaskType.TOUCH_UP).averageMinutes)
        assertEquals(3 to 3, report().let { it.done to it.notDone })
    }

    @Test
    fun eachDayShowsWhatWasLeftAtItsCloseAlsoFromDaysBefore() {
        val report = report()

        assertEquals((5 downTo 1).map { CalendarDate(2026, 12, it) }, report.pendingByDay.map { it.day })
        assertEquals(listOf(1, 2, 3, 2, 1), report.pendingByDay.map { it.count })
        assertTrue(report.pendingByDay.first().isToday)
        val thirdOfDecember = report.pendingByDay.first { it.day == CalendarDate(2026, 12, 3) }
        assertEquals(
            listOf(
                PendingCleaning(305, TaskType.STAYOVER, EndedCleaning(CleaningOutcome.NOT_DONE, CalendarDate(2026, 12, 4))),
                PendingCleaning(305, TaskType.DEEP, EndedCleaning(CleaningOutcome.CANCELLED, CalendarDate(2026, 12, 4))),
                PendingCleaning(401, TaskType.STAYOVER),
            ),
            thirdOfDecember.cleanings,
        )
        // Today has not closed: it is left out of the average per day.
        assertEquals(2 to 3, report.averagePendingAtClose to report.mostPendingAtClose)
    }

    @Test
    fun aClosedDayKeepsACleaningDoneTheNextMorningAndSaysWhenItWasDone() {
        val stayover = cleaning("s1", TaskType.STAYOVER, createdAt = at("2026-12-04T12:00:00Z"))
        val doneNextMorning = stayover.copy(state = TaskState.DONE, startedAt = at("2026-12-05T13:00:00Z"), finishedAt = at("2026-12-05T13:30:00Z"))

        val days = report(listOf(doneNextMorning)).pendingByDay.associateBy { it.day }

        assertEquals(0, days.getValue(CalendarDate(2026, 12, 5)).count)
        assertEquals(
            listOf(PendingCleaning(305, TaskType.STAYOVER, EndedCleaning(CleaningOutcome.DONE, CalendarDate(2026, 12, 5)))),
            days.getValue(CalendarDate(2026, 12, 4)).cleanings,
        )
    }

    @Test
    fun aMonthThatHasNotStartedHasNoDays() {
        val report = cleaningReport(ReportMonth(2027, 1), CleaningReportData(month, rooms, names), HotelSettings(), now)

        assertTrue(report.pendingByDay.isEmpty())
        assertEquals(null, report.averagePendingAtClose)
    }

    @Test
    fun theReportReadsTheMonthTheWeekBeforeAndWhatIsOpenNow() = runTest {
        val queries = FakeTaskQueryRepository(
            done("week-before", TaskType.DEPARTURE, "rosa", "2026-11-28T12:00:00Z", "2026-12-02T13:00:00Z", "2026-12-02T13:30:00Z"),
            done("too-old", TaskType.DEPARTURE, "rosa", "2026-11-20T12:00:00Z", "2026-12-02T14:00:00Z", "2026-12-02T14:30:00Z"),
        )
        val load = LoadCleaningReportUseCase(
            taskReportRepository = queries,
            roomTaskRepository = FakeRoomTaskRepository(cleaning("open", TaskType.STAYOVER, createdAt = at("2026-10-01T12:00:00Z"))),
            roomRepository = FakeRoomRepository(*rooms.toTypedArray()),
            employeeDirectoryRepository = FakeUserRepository(housekeeper("rosa", "Rosa Díaz")),
            settingsRepository = FakeSettingsRepository(),
            clock = clockAt("2026-12-05T15:00:00Z"),
        )

        val report = load(december).getOrThrow()

        assertEquals(listOf("Rosa Díaz" to 1), report.byPerson.map { it.name to it.done })
        // The one open since October stays every day; the one of the week before, until December 2.
        assertEquals(listOf(1, 1, 1, 1, 2), report.pendingByDay.map { it.count })
        queries.readFailure = IllegalStateException("denied")
        assertTrue(load(december).isFailure)
    }
}
