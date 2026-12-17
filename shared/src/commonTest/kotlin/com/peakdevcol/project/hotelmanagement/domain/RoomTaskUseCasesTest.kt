package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.fakes.FakeChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCleaningRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.DepartureCleaningPlanner
import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_MINUTES
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_TEXT_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEventType
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskResolution
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskStep
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.CancelTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.DamageReport
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishDetails
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskBoardUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskHistoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReportDamageUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReturnTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.StartTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TakeTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TaskStepRunner
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.technician
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import com.peakdevcol.project.hotelmanagement.domain.usecase.HotelToday
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** RF-MAN-01, RF-TAR-01, RF-TAR-03, RF-TAR-05, RF-TAR-06 and RF-MAN-05, with decisions 3A to 5A of M14. */
class RoomTaskUseCasesTest {
    private val users = FakeUserRepository(
        employee("ana", "Ana Rojas"),
        technician("carlos", "Carlos Pérez"),
        technician("mario", "Mario Díaz"),
        employee("rita", "Rita Gómez", area = UserArea.RECEPTION),
        employee("admin", "Laura Méndez", UserType.ADMIN).copy(area = UserArea.MANAGEMENT),
        employee("gone", "Pedro Ruiz").copy(active = false),
    )
    private val rooms = FakeRoomRepository(room("r-305", 305), room("r-401", 401).copy(active = false))
    private val tasks = FakeRoomTaskRepository()
    private val today = HotelToday(FakeSettingsRepository(), clockAt("2026-12-02T15:00:00Z"))

    private fun runner(userId: String?) = TaskStepRunner(FakeAuthRepository(userId = userId), users, tasks)

    private fun report(userId: String? = "ana") = ReportDamageUseCase(runner(userId), rooms, tasks)

    private val airConditioning = DamageReport(roomNumber = 305, category = DamageCategory.AIR_CONDITIONING, priority = TaskPriority.HIGH, description = "  El aire gotea  ")

    @Test
    fun anyEmployeeReportsADamageThatStartsPendingAndFree() = runTest {
        val task = report().invoke(airConditioning).getOrThrow()

        assertEquals("r-305", task.roomId)
        assertEquals(TaskType.CORRECTIVE, task.type)
        assertEquals(TaskState.PENDING, task.state)
        assertEquals(TaskPriority.HIGH, task.priority)
        assertEquals("El aire gotea", task.description)
        assertEquals("ana", task.createdBy)
        assertNull(task.assignedTo)
        assertEquals(listOf(task), tasks.reported)
    }

    @Test
    fun aReportNeedsAnActiveRoomACategoryAndADescription() = runTest {
        assertEquals(TaskError.MissingRoom, report().invoke(airConditioning.copy(roomNumber = null)).exceptionOrNull())
        assertEquals(TaskError.MissingRoom, report().invoke(airConditioning.copy(roomNumber = 999)).exceptionOrNull())
        assertEquals(TaskError.MissingRoom, report().invoke(airConditioning.copy(roomNumber = 401)).exceptionOrNull())
        assertEquals(TaskError.MissingCategory, report().invoke(airConditioning.copy(category = null)).exceptionOrNull())
        assertEquals(TaskError.BlankDescription, report().invoke(airConditioning.copy(description = "   ")).exceptionOrNull())
        assertTrue(tasks.reported.isEmpty())
    }

    @Test
    fun aLongDescriptionIsCutToItsLimit() = runTest {
        val task = report().invoke(airConditioning.copy(description = "a".repeat(MAX_TASK_TEXT_LENGTH + 20))).getOrThrow()

        assertEquals(MAX_TASK_TEXT_LENGTH, task.description.length)
    }

    @Test
    fun onlyAnActiveEmployeeWithASessionReports() = runTest {
        assertEquals(TaskError.NoSession, report(userId = null).invoke(airConditioning).exceptionOrNull())
        assertEquals(TaskError.NotAllowed, report(userId = "gone").invoke(airConditioning).exceptionOrNull())
    }

    @Test
    fun maintenanceSeesTheFreeTasksAndItsOwnWithTheirRoomAndWhoHasThem() = runTest {
        tasks.tasks.value = listOf(
            damageTask("free"),
            damageTask("mine", assignedTo = "carlos"),
            damageTask("another", assignedTo = "mario"),
            damageTask("done", state = TaskState.DONE, assignedTo = "carlos"),
        )

        val board = ObserveTaskBoardUseCase(FakeAuthRepository(userId = "carlos"), users, users, rooms, tasks, FakeSettingsRepository(), tasks, FakeReservationRepository()).invoke().first()

        assertEquals(setOf("free", "mine"), board.tasks.map { it.task.id }.toSet())
        assertEquals(305, board.listingOf("mine")?.roomNumber)
        assertEquals("Carlos Pérez", board.listingOf("mine")?.assignedToName)
    }

    @Test
    fun receptionSeesEveryOpenTaskAndAWaiterNone() = runTest {
        tasks.tasks.value = listOf(damageTask("free"), damageTask("another", assignedTo = "mario"))

        val reception = ObserveTaskBoardUseCase(FakeAuthRepository(userId = "rita"), users, users, rooms, tasks, FakeSettingsRepository(), tasks, FakeReservationRepository()).invoke().first()
        val waiter = ObserveTaskBoardUseCase(FakeAuthRepository(userId = "ana"), users, users, rooms, tasks, FakeSettingsRepository(), tasks, FakeReservationRepository()).invoke().first()

        assertEquals(2, reception.tasks.size)
        assertTrue(waiter.tasks.isEmpty())
    }

    @Test
    fun maintenanceTakesAFreeTaskInItsName() = runTest {
        val free = damageTask("free")
        tasks.tasks.value = listOf(free)

        TakeTaskUseCase(runner("carlos")).invoke(free).getOrThrow()

        assertEquals("carlos", tasks.tasks.value.single().assignedTo)
        val (_, step) = tasks.steps.single()
        assertIs<TaskStep.Take>(step)
        assertEquals(TaskEventType.TAKEN, step.event.type)
        assertEquals("carlos", step.event.by)
    }

    @Test
    fun aTaskSomeoneElseTookOrThatReceptionLooksAtCannotBeTaken() = runTest {
        val takenMeanwhile = damageTask("taken", assignedTo = "mario")

        assertEquals(TaskError.Changed, TakeTaskUseCase(runner("carlos")).invoke(takenMeanwhile).exceptionOrNull())
        assertEquals(TaskError.Changed, TakeTaskUseCase(runner("rita")).invoke(damageTask("free")).exceptionOrNull())
        assertTrue(tasks.steps.isEmpty())
    }

    @Test
    fun theServerSaysWhenSomeoneTookItFirst() = runTest {
        tasks.stepFailure = TaskError.Changed

        assertEquals(TaskError.Changed, TakeTaskUseCase(runner("carlos")).invoke(damageTask("free")).exceptionOrNull())
    }

    @Test
    fun startingAgainAfterGivingItBackKeepsTheFirstStart() = runTest {
        val start = StartTaskUseCase(runner("carlos"))

        start(damageTask("first", assignedTo = "carlos")).getOrThrow()
        start(damageTask("again", assignedTo = "carlos", startedAt = Instant.parse("2026-12-02T14:00:00Z"))).getOrThrow()

        val (first, again) = tasks.steps.map { (_, step) -> step as TaskStep.Start }
        assertTrue(first.firstStart)
        assertFalse(again.firstStart)
    }

    @Test
    fun givingBackNeedsANoteAndKeepsTheTaskInTheSameHands() = runTest {
        val doing = damageTask("doing", state = TaskState.IN_PROGRESS, assignedTo = "carlos")
        tasks.tasks.value = listOf(doing)
        val giveBack = ReturnTaskUseCase(runner("carlos"))

        assertEquals(TaskError.BlankNote, giveBack(doing, "  ").exceptionOrNull())
        giveBack(doing, " Falta un repuesto ").getOrThrow()

        val task = tasks.tasks.value.single()
        assertEquals(TaskState.PENDING, task.state)
        assertEquals("carlos", task.assignedTo)
        assertEquals("Falta un repuesto", task.notes)
    }

    @Test
    fun finishingRecordsWhatWasDoneAndTheTime() = runTest {
        val doing = damageTask("doing", state = TaskState.IN_PROGRESS, assignedTo = "carlos")
        tasks.tasks.value = listOf(doing)
        val finish = FinishTaskUseCase(runner("carlos"), today, FakeCleaningRepository(tasks, rooms), FakeChecklistTemplateRepository())
        val details = FinishDetails(work = " Cambié el empaque ", materials = " Empaque ", cost = 0, minutes = 45)

        assertEquals(TaskError.BlankWork, finish(doing, details.copy(work = " ")).exceptionOrNull())
        assertEquals(TaskError.InvalidMinutes, finish(doing, details.copy(minutes = null)).exceptionOrNull())
        assertEquals(TaskError.InvalidMinutes, finish(doing, details.copy(minutes = 0)).exceptionOrNull())
        assertEquals(TaskError.InvalidMinutes, finish(doing, details.copy(minutes = MAX_TASK_MINUTES + 1)).exceptionOrNull())
        finish(doing, details).getOrThrow()

        val task = tasks.tasks.value.single()
        assertEquals(TaskState.DONE, task.state)
        // A cost of zero is no cost.
        assertEquals(TaskResolution(work = "Cambié el empaque", materials = "Empaque", cost = null, minutes = 45), task.resolution)
    }

    @Test
    fun onlyAnAdministratorCancelsAndAlwaysWithAReason() = runTest {
        val free = damageTask("free")
        tasks.tasks.value = listOf(free)

        assertEquals(TaskError.Changed, CancelTaskUseCase(runner("rita"), today).invoke(free, "Duplicada").exceptionOrNull())
        assertEquals(TaskError.BlankReason, CancelTaskUseCase(runner("admin"), today).invoke(free, " ").exceptionOrNull())
        CancelTaskUseCase(runner("admin"), today).invoke(free, "Duplicada").getOrThrow()

        assertEquals(TaskState.CANCELLED, tasks.tasks.value.single().state)
        assertEquals("Duplicada", tasks.tasks.value.single().cancelReason)
    }

    @Test
    fun theListNamesWhoReportedAndTheHistoryWhoMadeEachChange() = runTest {
        val free = damageTask("free", createdBy = "ana")
        tasks.tasks.value = listOf(free)
        TakeTaskUseCase(runner("carlos")).invoke(free).getOrThrow()

        val history = ObserveTaskHistoryUseCase(tasks, users).invoke("free").first()
        val board = ObserveTaskBoardUseCase(FakeAuthRepository(userId = "carlos"), users, users, rooms, tasks, FakeSettingsRepository(), tasks, FakeReservationRepository()).invoke().first()

        assertEquals("Ana Rojas", board.listingOf("free")?.reportedByName)
        assertEquals(listOf("Carlos Pérez"), history.entries.map { it.byName })
    }
}
