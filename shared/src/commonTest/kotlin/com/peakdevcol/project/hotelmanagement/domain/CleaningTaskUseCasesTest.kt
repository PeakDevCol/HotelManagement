package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.fakes.FakeChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.HousekeepingChange
import com.peakdevcol.project.hotelmanagement.domain.model.NotDoneReason
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.RoomNight
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEventType
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskStep
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.BeginCleaningUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CancelTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CreateDailyCleaningTasksUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishCleaningUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishDetails
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.HotelToday
import com.peakdevcol.project.hotelmanagement.domain.usecase.MarkNotDoneUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskBoardUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.PrioritizeTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReturnTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.StartTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TakeTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TaskStepRunner
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCleaningRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomBlockRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.cleaning
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.housekeeper
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.technician
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** RF-LIM-01 to RF-LIM-05 and the touch-up of RF-MAN-05, with the decisions of M15 and of its first PR. */
class CleaningTaskUseCasesTest {
    // 10:00 in Bogotá: the operational day of December 2.
    private val clock = clockAt("2026-12-02T15:00:00Z")
    private val today = CalendarDate(2026, 12, 2)
    private val settings = FakeSettingsRepository()
    private val hotelToday = HotelToday(settings, clock)
    private val users = FakeUserRepository(
        housekeeper("lina", "Lina Torres"),
        housekeeper("sara", "Sara Díaz"),
        technician("carlos", "Carlos Pérez"),
        employee("rita", "Rita Gómez", area = UserArea.RECEPTION),
        employee("admin", "Laura Méndez", UserType.ADMIN).copy(area = UserArea.MANAGEMENT),
    )
    private val rooms = FakeRoomRepository(
        room("r-101", 101).copy(occupancy = Occupancy.OCCUPIED, expectedCheckOutDate = today.plusDays(2)),
        room("r-102", 102).copy(deepCleaningSince = today.plusDays(-30)),
        room("r-305", 305),
    )
    private val reservations = FakeReservationRepository()
    private val tasks = FakeRoomTaskRepository(nights = reservations.nights)
    private val cleanings = FakeCleaningRepository(tasks, rooms)

    private fun runner(userId: String) = TaskStepRunner(FakeAuthRepository(userId = userId), users, tasks)

    private fun task(id: String) = tasks.tasks.value.first { it.id == id }

    private fun lastStep() = tasks.steps.last().second

    private fun createDaily(userId: String = "lina") =
        CreateDailyCleaningTasksUseCase(FakeAuthRepository(userId = userId), cleanings, rooms, tasks, reservations, settings, FakeChecklistTemplateRepository(), hotelToday)

    @Test
    fun theFirstOneOfTheDayCreatesItsCleaningsOnce() = runTest {
        assertEquals(2, createDaily().invoke().getOrThrow())

        assertEquals(setOf("r-101_2026-12-02_stayover", "r-102_2026-12-02_deep"), tasks.tasks.value.map { it.id }.toSet())
        assertEquals(today, rooms.rooms.value.first { it.id == "r-305" }.deepCleaningSince)
        assertEquals(0, createDaily("rita").invoke().getOrThrow())
        assertEquals(2, tasks.tasks.value.size)
    }

    @Test
    fun aRoomWithAGuestArrivingTonightGetsNoDeepCleaning() = runTest {
        reservations.nights.value = listOf(RoomNight("r-102", today, "res-1", arrival = true))

        createDaily().invoke().getOrThrow()

        assertEquals(listOf("r-101_2026-12-02_stayover"), tasks.tasks.value.map { it.id })
    }

    @Test
    fun withoutConnectionItWaitsForTheNextTime() = runTest {
        cleanings.failure = IllegalStateException("offline")

        assertTrue(createDaily().invoke().isFailure)
        assertTrue(tasks.tasks.value.isEmpty())
    }

    @Test
    fun startingFinishingAndGivingBackMoveTheRoom() = runTest {
        tasks.tasks.value = listOf(cleaning("c1", assignedTo = "lina"))

        StartTaskUseCase(runner("lina")).invoke(task("c1")).getOrThrow()
        assertEquals(HousekeepingChange("r-305", Housekeeping.CLEANING), (lastStep() as TaskStep.Start).room)
        ReturnTaskUseCase(runner("lina")).invoke(task("c1"), "Falta jabón").getOrThrow()
        assertEquals(HousekeepingChange("r-305", Housekeeping.DIRTY), (lastStep() as TaskStep.Return).room)
        StartTaskUseCase(runner("lina")).invoke(task("c1")).getOrThrow()
        FinishCleaningUseCase(runner("lina"), hotelToday).invoke(task("c1")).getOrThrow()

        val finish = lastStep() as TaskStep.Finish
        assertNull(finish.resolution)
        // Decision 3A of the second PR of M15: a departure always changes the sheets.
        assertEquals(HousekeepingChange("r-305", Housekeeping.CLEAN, sheetsChangedOn = today), finish.room)
        assertEquals(TaskState.DONE, task("c1").state)
    }

    private fun begin(userId: String) = BeginCleaningUseCase(runner(userId), TakeTaskUseCase(runner(userId)), StartTaskUseCase(runner(userId)))

    @Test
    fun aFreeCleaningIsTakenAndStartedInOneStep() = runTest {
        tasks.tasks.value = listOf(cleaning("c1"))

        begin("lina")(task("c1")).getOrThrow()

        assertEquals("lina" to TaskState.IN_PROGRESS, task("c1").let { it.assignedTo to it.state })
        assertEquals(listOf(TaskEventType.TAKEN, TaskEventType.STARTED), tasks.events.value.getValue("c1").map { it.type })
        assertEquals(HousekeepingChange("r-305", Housekeeping.CLEANING), (lastStep() as TaskStep.Start).room)
    }

    @Test
    fun aCleaningThatCannotBeTakenIsNotStarted() = runTest {
        tasks.tasks.value = listOf(cleaning("c1"), cleaning("sara", assignedTo = "sara"), damageTask("d1"))

        assertEquals(TaskError.Changed, begin("lina")(task("sara")).exceptionOrNull())
        assertEquals(TaskError.Changed, begin("rita")(task("c1")).exceptionOrNull(), "reception does not clean")
        assertEquals(TaskError.Changed, begin("carlos")(task("d1")).exceptionOrNull(), "a maintenance is taken as always")
        tasks.stepFailure = TaskError.NoConnection
        assertEquals(TaskError.NoConnection, begin("lina")(task("c1")).exceptionOrNull())
        assertTrue(tasks.steps.isEmpty())
    }

    @Test
    fun aDeepCleaningRestartsItsDaysWhenItFinishes() = runTest {
        tasks.tasks.value = listOf(cleaning("deep", TaskType.DEEP, roomId = "r-102", state = TaskState.IN_PROGRESS, assignedTo = "lina"))

        FinishCleaningUseCase(runner("lina"), hotelToday).invoke(task("deep")).getOrThrow()

        assertEquals(HousekeepingChange("r-102", Housekeeping.CLEAN, deepCleanedOn = today, sheetsChangedOn = today), (lastStep() as TaskStep.Finish).room)
    }

    @Test
    fun aMaintenanceIsNotFinishedAsACleaning() = runTest {
        tasks.tasks.value = listOf(damageTask("d1", state = TaskState.IN_PROGRESS, assignedTo = "carlos"))

        assertEquals(TaskError.Changed, FinishCleaningUseCase(runner("carlos"), hotelToday).invoke(task("d1")).exceptionOrNull())
    }

    @Test
    fun whoHasTheCleaningSaysItWasNotDoneAndStartsAgainAfterDoNotDisturb() = runTest {
        tasks.tasks.value = listOf(cleaning("c1", assignedTo = "lina"), cleaning("c2", TaskType.STAYOVER, roomId = "r-101", state = TaskState.IN_PROGRESS, assignedTo = "lina"))
        val notDone = MarkNotDoneUseCase(runner("lina"))

        assertEquals(TaskError.Changed, MarkNotDoneUseCase(runner("sara")).invoke(task("c1"), NotDoneReason.REFUSED).exceptionOrNull())
        assertEquals(TaskError.NotAllowed, notDone(task("c1"), NotDoneReason.GUEST_LEFT).exceptionOrNull())
        notDone(task("c1"), NotDoneReason.DO_NOT_DISTURB).getOrThrow()
        assertNull((lastStep() as TaskStep.NotDone).room)
        assertEquals(NotDoneReason.DO_NOT_DISTURB, tasks.events.value.getValue("c1").last().notDoneReason)
        notDone(task("c2"), NotDoneReason.REFUSED).getOrThrow()
        assertEquals(HousekeepingChange("r-101", Housekeeping.DIRTY), (lastStep() as TaskStep.NotDone).room)

        StartTaskUseCase(runner("lina")).invoke(task("c1")).getOrThrow()

        assertTrue((lastStep() as TaskStep.Start).retry)
        assertEquals(TaskState.IN_PROGRESS, task("c1").state)
        assertNull(task("c1").notDoneReason)
        // Decision 4A of the fourth PR of M15: its time counts from here.
        assertNotNull(task("c1").restartedAt)
    }

    @Test
    fun onlyReceptionAndTheAdministratorsPutACleaningFirst() = runTest {
        tasks.tasks.value = listOf(cleaning("c1"))

        assertEquals(TaskError.Changed, PrioritizeTaskUseCase(runner("lina")).invoke(task("c1")).exceptionOrNull())
        PrioritizeTaskUseCase(runner("rita")).invoke(task("c1")).getOrThrow()

        assertEquals(TaskPriority.URGENT, task("c1").priority)
    }

    @Test
    fun cancellingACleaningInProgressLeavesItsRoomToBeCleaned() = runTest {
        tasks.tasks.value = listOf(cleaning("c1", state = TaskState.IN_PROGRESS, assignedTo = "lina"), cleaning("c2"))

        CancelTaskUseCase(runner("admin"), hotelToday).invoke(task("c1"), "Duplicada").getOrThrow()
        assertEquals(HousekeepingChange("r-305", Housekeeping.DIRTY), (lastStep() as TaskStep.Cancel).room)
        CancelTaskUseCase(runner("admin"), hotelToday).invoke(task("c2"), "Duplicada").getOrThrow()
        assertNull((lastStep() as TaskStep.Cancel).room)
    }

    @Test
    fun aMaintenanceThatLeavesAFreeRoomToCleanCreatesItsTouchUp() = runTest {
        tasks.tasks.value = listOf(damageTask("d1", state = TaskState.IN_PROGRESS, assignedTo = "carlos"))

        FinishTaskUseCase(runner("carlos"), hotelToday, cleanings, FakeChecklistTemplateRepository())
            .invoke(task("d1"), FinishDetails("Cambié el empaque", "", null, 30, roomNeedsCleaning = true), room = rooms.rooms.value.first { it.id == "r-305" })
            .getOrThrow()

        val touchUp = cleanings.touchUps.single()
        assertEquals("d1_touch_up", touchUp.id)
        assertEquals(TaskType.TOUCH_UP to "d1", touchUp.type to touchUp.sourceTaskId)
        assertEquals(Housekeeping.DIRTY, rooms.rooms.value.first { it.id == "r-305" }.housekeeping)
    }

    @Test
    fun theBoardKnowsTheArrivalsOfTodayAndTheRoomsLeftForDoNotDisturb() = runTest {
        reservations.nights.value = listOf(RoomNight("r-305", today, "res-1", arrival = true), RoomNight("r-101", today, "res-2"))
        val left = cleaning("c1", assignedTo = "lina").copy(state = TaskState.NOT_DONE, notDoneReason = NotDoneReason.DO_NOT_DISTURB, notDoneAt = Instant.parse("2026-12-02T14:00:00Z"))
        val yesterday = left.copy(id = "c0", notDoneAt = Instant.parse("2026-12-01T14:00:00Z"))
        tasks.tasks.value = listOf(cleaning("c2"), left, yesterday, damageTask("d1"))
        val observe = ObserveTaskBoardUseCase(FakeAuthRepository(userId = "lina"), users, users, rooms, tasks, settings, FakeRoomBlockRepository(), reservations, clock)

        val board = observe().first()

        assertEquals(setOf("r-305"), board.arrivalsToday)
        assertEquals(listOf("c2"), board.tasks.map { it.task.id })
        assertEquals(listOf("c1"), board.waiting.map { it.task.id })
    }
}
