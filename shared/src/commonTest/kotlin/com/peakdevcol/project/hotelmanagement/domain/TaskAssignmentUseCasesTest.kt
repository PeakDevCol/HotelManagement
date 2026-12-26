package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.toEmployee
import com.peakdevcol.project.hotelmanagement.domain.model.TaskLoad
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.model.TaskBoard
import com.peakdevcol.project.hotelmanagement.domain.usecase.rankedBy
import com.peakdevcol.project.hotelmanagement.domain.usecase.AssigneeOption
import com.peakdevcol.project.hotelmanagement.fakes.FakeCleaningRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.DepartureCleaningPlanner
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.SettingsError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAlerts
import com.peakdevcol.project.hotelmanagement.domain.model.UrgentTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAssignee
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEventType
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskProvider
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskStep
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.AssignChoice
import com.peakdevcol.project.hotelmanagement.domain.usecase.AssignTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveAssigneesUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskAlertsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskBoardUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveMaintenanceTimesUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TaskStepRunner
import com.peakdevcol.project.hotelmanagement.fakes.FakeAttendanceRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTeamAttendanceRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.entry
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.technician
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** RF-TAR-02, RF-MAN-02 and RF-MAN-04, with decisions 1A to 7A of the second PR of M14. */
class TaskAssignmentUseCasesTest {
    private val users = FakeUserRepository(
        employee("ana", "Ana Rojas"),
        technician("carlos", "Carlos Pérez"),
        technician("mario", "Mario Díaz"),
        technician("pedro", "Pedro Ruiz").copy(active = false),
        technician("lina", "Lina Ortiz").copy(area = UserArea.HOUSEKEEPING),
        employee("rita", "Rita Gómez", area = UserArea.RECEPTION),
        employee("admin", "Laura Méndez", UserType.ADMIN).copy(area = UserArea.MAINTENANCE),
    )
    private val startedAt = Instant.parse("2026-12-02T14:00:00Z")
    private val tasks = FakeRoomTaskRepository(
        damageTask("free"),
        damageTask("doing", state = TaskState.IN_PROGRESS, assignedTo = "carlos", startedAt = startedAt),
    )
    private val settings = FakeSettingsRepository()

    private fun assign(userId: String = "rita") = AssignTaskUseCase(TaskStepRunner(FakeAuthRepository(userId = userId), users, tasks), users)

    @Test
    fun receptionGivesAFreeTaskToAnEmployeeOfMaintenance() = runTest {
        assign().invoke(damageTask("free"), AssignChoice.Employee("mario")).getOrThrow()

        val task = tasks.tasks.value.first { it.id == "free" }
        assertEquals("mario", task.assignedTo)
        assertEquals(TaskState.PENDING, task.state)
        val step = tasks.steps.single().second
        assertIs<TaskStep.Assign>(step)
        assertEquals(TaskEventType.ASSIGNED, step.event.type)
        assertEquals("mario", step.event.assignedTo)
        assertEquals("rita", step.event.by)
    }

    @Test
    fun aTaskInProgressGoesBackToPendingInItsNewHandsAndKeepsItsFirstStart() = runTest {
        val doing = tasks.tasks.value.first { it.id == "doing" }

        assign(userId = "admin").invoke(doing, AssignChoice.Employee("mario")).getOrThrow()

        val task = tasks.tasks.value.first { it.id == "doing" }
        assertEquals(TaskState.PENDING, task.state)
        assertEquals("mario", task.assignedTo)
        assertEquals(startedAt, task.startedAt)
    }

    @Test
    fun onlyAnActiveBasicEmployeeOfTheAreaGetsATask() = runTest {
        listOf("admin", "pedro", "lina", "ana", "nobody").forEach { employeeId ->
            assertEquals(TaskError.InvalidAssignee, assign().invoke(damageTask("free"), AssignChoice.Employee(employeeId)).exceptionOrNull(), employeeId)
        }
        assertTrue(tasks.steps.isEmpty())
    }

    @Test
    fun aProviderNeedsANameAndAPhoneOfSevenToFifteenDigits() = runTest {
        val free = damageTask("free")

        assertEquals(TaskError.BlankProviderName, assign().invoke(free, AssignChoice.Provider(" ", "3001234567")).exceptionOrNull())
        assertEquals(TaskError.InvalidProviderPhone, assign().invoke(free, AssignChoice.Provider("Refrigeración Andina", "300 12")).exceptionOrNull())
        assertEquals(TaskError.InvalidProviderPhone, assign().invoke(free, AssignChoice.Provider("Refrigeración Andina", "1".repeat(16))).exceptionOrNull())
        assign().invoke(free, AssignChoice.Provider(" Refrigeración Andina ", "(300) 123-4567")).getOrThrow()

        val task = tasks.tasks.value.first { it.id == "free" }
        assertEquals(TaskProvider("Refrigeración Andina", "3001234567"), task.provider)
        assertNull(task.assignedTo)
        assertEquals("Refrigeración Andina", (tasks.steps.single().second as TaskStep.Assign).event.providerName)
    }

    @Test
    fun aTaskCanBeLeftFreeAgain() = runTest {
        val doing = tasks.tasks.value.first { it.id == "doing" }

        assign().invoke(doing, AssignChoice.Nobody).getOrThrow()

        val task = tasks.tasks.value.first { it.id == "doing" }
        assertTrue(task.isFree)
        assertNull(task.takenAt)
        assertEquals(TaskAssignee.Nobody, (tasks.steps.single().second as TaskStep.Assign).assignee)
    }

    @Test
    fun givingAPendingTaskToWhoAlreadyHasItWritesNothing() = runTest {
        assign().invoke(damageTask("free", assignedTo = "carlos"), AssignChoice.Employee("carlos")).getOrThrow()

        assertTrue(tasks.steps.isEmpty())
    }

    @Test
    fun maintenanceDoesNotAssign() = runTest {
        assertEquals(TaskError.Changed, assign(userId = "carlos").invoke(damageTask("free"), AssignChoice.Employee("mario")).exceptionOrNull())
    }

    @Test
    fun whoIsOnShiftAndFreeGoesFirstAndWhoIsNotOnShiftLast() {
        val options = listOf("away", "busy", "waiting", "free").map { id -> AssigneeOption(technician(id, id).toEmployee(), onShift = id != "away") }
        val board = TaskBoard(
            tasks = listOf(
                damageTask("t1", state = TaskState.IN_PROGRESS, assignedTo = "busy"),
                damageTask("t2", assignedTo = "waiting"),
                damageTask("t3"),
            ).map { TaskListing(it, roomNumber = 305, assignedToName = null) },
        )

        val ranked = options.rankedBy(board)

        assertEquals(listOf("free", "waiting", "busy", "away"), ranked.map { it.option.employee.id })
        assertEquals(listOf(TaskLoad(), TaskLoad(pending = 1), TaskLoad(inProgress = 1), TaskLoad()), ranked.map { it.load })
    }

    @Test
    fun theFormOffersTheActiveEmployeesOfMaintenanceWithWhoIsOnShiftFirst() = runTest {
        val attendance = FakeAttendanceRepository(
            entry("e-mario", "mario", at = "2026-12-02T12:00:00Z"),
            // An entry open for longer than the parameter is a forgotten exit, not someone at work.
            entry("e-carlos", "carlos", at = "2026-12-01T12:00:00Z"),
        )
        val clock = object : Clock {
            override fun now() = Instant.parse("2026-12-02T15:00:00Z")
        }

        val options = ObserveAssigneesUseCase(users, FakeTeamAttendanceRepository(attendance), settings, clock).invoke(TaskKind.MAINTENANCE).first()

        assertEquals(listOf("mario" to true, "carlos" to false), options.map { it.employee.id to it.onShift })
    }

    @Test
    fun maintenanceIsWarnedOfTheUrgentTasksItSeesAndReceptionOfEveryOne() = runTest {
        tasks.tasks.value = listOf(
            damageTask("urgent-free", priority = TaskPriority.URGENT),
            damageTask("urgent-mario", priority = TaskPriority.URGENT, assignedTo = "mario"),
            damageTask("mine", assignedTo = "carlos"),
        )
        fun alerts(userId: String) = ObserveTaskAlertsUseCase(
            FakeAuthRepository(userId = userId),
            users,
            ObserveTaskBoardUseCase(FakeAuthRepository(userId = userId), users, users, FakeRoomRepository(room("r-305", 305)), tasks, settings, tasks, FakeReservationRepository()),
        ).invoke()

        assertEquals(TaskAlerts(urgentNotStarted = 1, needingAttention = 2, onlyUrgent = UrgentTask("urgent-free", 305)), alerts("carlos").first())
        assertEquals(TaskAlerts(urgentNotStarted = 2, needingAttention = 1), alerts("rita").first())
        assertEquals(TaskAlerts(), alerts("ana").first())
    }

    @Test
    fun anAdministratorChangesTheTimesToStartAMaintenance() = runTest {
        val save = SaveMaintenanceTimesUseCase(FakeAuthRepository(userId = "admin"), settings)

        assertEquals(SettingsError.InvalidMaintenanceTimes, save(0, 3).exceptionOrNull())
        assertEquals(SettingsError.InvalidMaintenanceTimes, save(2, 31).exceptionOrNull())
        assertEquals(SettingsError.InvalidMaintenanceTimes, save(null, 3).exceptionOrNull())
        save(2, 5).getOrThrow()

        val saved = settings.observeSettings().first()
        assertEquals(2, saved.maintenanceUrgentHours)
        assertEquals(5, saved.maintenanceNormalDays)
        assertEquals(HotelSettings().operationalDayStartMinutes, saved.operationalDayStartMinutes)
    }
}
