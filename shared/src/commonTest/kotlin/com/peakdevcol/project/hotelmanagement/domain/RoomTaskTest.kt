package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.toEmployee
import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskBoard
import com.peakdevcol.project.hotelmanagement.domain.model.TaskGroup
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAlerts
import com.peakdevcol.project.hotelmanagement.domain.model.UrgentTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.TaskProvider
import com.peakdevcol.project.hotelmanagement.domain.model.canBeAssigned
import com.peakdevcol.project.hotelmanagement.domain.model.isLate
import com.peakdevcol.project.hotelmanagement.domain.model.startDeadline
import com.peakdevcol.project.hotelmanagement.domain.model.actionsFor
import com.peakdevcol.project.hotelmanagement.domain.model.sees
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.technician
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Sections 3, 6.11 and 6.13: who sees and does each task, and in what order the list shows them. */
class RoomTaskTest {
    private val carlos = technician("carlos", "Carlos Pérez")
    private val mario = technician("mario", "Mario Díaz")
    private val reception = employee("rita", "Rita Gómez", area = UserArea.RECEPTION)
    private val admin = employee("admin", "Laura Méndez", UserType.ADMIN).copy(area = UserArea.MANAGEMENT)
    private val waiter = employee("ana", "Ana Rojas")

    @Test
    fun eachCategorySuggestsThePriorityOfTheTableOfTheMaintenance() {
        assertEquals(TaskPriority.URGENT, DamageCategory.ELECTRICITY.suggestedPriority)
        assertEquals(TaskPriority.URGENT, DamageCategory.PLUMBING.suggestedPriority)
        assertEquals(TaskPriority.URGENT, DamageCategory.LOCKSMITH.suggestedPriority)
        assertEquals(TaskPriority.HIGH, DamageCategory.AIR_CONDITIONING.suggestedPriority)
        assertEquals(TaskPriority.HIGH, DamageCategory.TV_OR_INTERNET.suggestedPriority)
        assertEquals(TaskPriority.NORMAL, DamageCategory.FURNITURE.suggestedPriority)
        assertEquals(TaskPriority.NORMAL, DamageCategory.OTHER.suggestedPriority)
    }

    @Test
    fun maintenanceTakesAFreeTaskAndOnlyWhoHasItMovesIt() {
        val free = damageTask("free")
        val taken = damageTask("taken", assignedTo = "carlos")
        val inProgress = damageTask("doing", state = TaskState.IN_PROGRESS, assignedTo = "carlos")

        assertEquals(listOf(TaskAction.TAKE), free.actionsFor(carlos))
        assertEquals(listOf(TaskAction.START, TaskAction.BLOCK, TaskAction.ATTACH_PHOTO), taken.actionsFor(carlos))
        assertEquals(listOf(TaskAction.FINISH, TaskAction.RETURN, TaskAction.BLOCK, TaskAction.ATTACH_PHOTO), inProgress.actionsFor(carlos))
        assertTrue(taken.actionsFor(mario).isEmpty())
        assertTrue(inProgress.actionsFor(mario).isEmpty())
    }

    @Test
    fun receptionAndTheOtherAreasDoNotDoMaintenanceTasks() {
        val free = damageTask("free")

        assertEquals(listOf(TaskAction.BLOCK, TaskAction.ATTACH_PHOTO, TaskAction.ASSIGN), free.actionsFor(reception))
        // Who reported it only adds its photo (decision 1A of the fourth PR of M14).
        assertEquals(listOf(TaskAction.ATTACH_PHOTO), free.actionsFor(waiter))
        assertTrue(free.actionsFor(technician("lina", "Lina").copy(area = UserArea.HOUSEKEEPING)).isEmpty())
    }

    @Test
    fun anAdministratorTakesFreeTasksAndCancelsAnyOpenOne() {
        assertEquals(listOf(TaskAction.TAKE, TaskAction.BLOCK, TaskAction.ATTACH_PHOTO, TaskAction.ASSIGN, TaskAction.CANCEL), damageTask("free").actionsFor(admin))
        assertEquals(
            listOf(TaskAction.BLOCK, TaskAction.ATTACH_PHOTO, TaskAction.ASSIGN, TaskAction.CANCEL),
            damageTask("doing", state = TaskState.IN_PROGRESS, assignedTo = "carlos").actionsFor(admin),
        )
        assertTrue(damageTask("done", state = TaskState.DONE, assignedTo = "carlos").actionsFor(admin).isEmpty())
    }

    @Test
    fun maintenanceSeesTheFreeTasksAndItsOwnAndReceptionSeesThemAll() {
        val free = damageTask("free")
        val mine = damageTask("mine", assignedTo = "carlos")
        val another = damageTask("another", assignedTo = "mario")

        assertTrue(carlos.sees(free))
        assertTrue(carlos.sees(mine))
        assertFalse(carlos.sees(another))
        assertTrue(listOf(free, mine, another).all(reception::sees))
        assertTrue(listOf(free, mine, another).all(admin::sees))
        assertFalse(waiter.sees(free))
    }

    @Test
    fun theListPutsTheEmployeesTasksFirstWithTheOnesInProgressOnTop() {
        val at = Instant.parse("2026-12-02T10:00:00Z")
        val oldNormal = damageTask("old-normal", createdAt = at)
        val newNormal = damageTask("new-normal", createdAt = Instant.parse("2026-12-02T12:00:00Z"))
        val urgent = damageTask("urgent", priority = TaskPriority.URGENT, createdAt = Instant.parse("2026-12-02T14:00:00Z"))
        val minePending = damageTask("mine-pending", priority = TaskPriority.URGENT, assignedTo = "carlos")
        val mineDoing = damageTask("mine-doing", priority = TaskPriority.LOW, state = TaskState.IN_PROGRESS, assignedTo = "carlos")
        val board = TaskBoard(
            user = carlos,
            tasks = listOf(newNormal, mineDoing, oldNormal, urgent, minePending).map { TaskListing(it, roomNumber = 305, assignedToName = null) },
        )

        val groups = board.groups.map { (group, listings) -> group to listings.map { it.task.id } }

        assertEquals(
            listOf(
                TaskGroup.MINE to listOf("mine-doing", "mine-pending"),
                TaskGroup.UNASSIGNED to listOf("urgent", "old-normal", "new-normal"),
            ),
            groups,
        )
    }

    @Test
    fun receptionSeesTheTasksOfOthersApart() {
        val board = TaskBoard(
            user = reception,
            tasks = listOf(damageTask("free"), damageTask("carlos", assignedTo = "carlos")).map { TaskListing(it, 305, null) },
        )

        assertEquals(listOf(TaskGroup.UNASSIGNED, TaskGroup.OTHERS), board.groups.map { it.first })
    }

    @Test
    fun receptionAndTheAdministratorsAssignAnyOpenTask() {
        val free = damageTask("free")

        assertEquals(listOf(TaskAction.BLOCK, TaskAction.ATTACH_PHOTO, TaskAction.ASSIGN), free.actionsFor(reception))
        assertEquals(listOf(TaskAction.TAKE, TaskAction.BLOCK, TaskAction.ATTACH_PHOTO, TaskAction.ASSIGN, TaskAction.CANCEL), free.actionsFor(admin))
        assertTrue(TaskAction.ASSIGN !in free.actionsFor(carlos))
        assertTrue(damageTask("done", state = TaskState.DONE).actionsFor(reception).isEmpty())
    }

    @Test
    fun aTaskWithAProviderIsMovedByReceptionAndNotTakenByMaintenance() {
        val provider = TaskProvider("Refrigeración Andina", "3001234567")
        val pending = damageTask("pending").copy(provider = provider)
        val inProgress = damageTask("doing", state = TaskState.IN_PROGRESS).copy(provider = provider)

        assertEquals(listOf(TaskAction.START, TaskAction.BLOCK, TaskAction.ATTACH_PHOTO, TaskAction.ASSIGN), pending.actionsFor(reception))
        assertEquals(listOf(TaskAction.FINISH, TaskAction.RETURN, TaskAction.BLOCK, TaskAction.ATTACH_PHOTO, TaskAction.ASSIGN), inProgress.actionsFor(reception))
        assertTrue(pending.actionsFor(carlos).isEmpty())
        assertFalse(carlos.sees(pending))
        assertFalse(pending.isFree)
    }

    @Test
    fun onlyActiveBasicEmployeesOfMaintenanceAreAssigned() {
        assertTrue(carlos.toEmployee().canBeAssigned(TaskKind.MAINTENANCE))
        assertFalse(carlos.copy(active = false).toEmployee().canBeAssigned(TaskKind.MAINTENANCE))
        assertFalse(admin.copy(area = UserArea.MAINTENANCE).toEmployee().canBeAssigned(TaskKind.MAINTENANCE))
        assertFalse(waiter.toEmployee().canBeAssigned(TaskKind.MAINTENANCE))
    }

    @Test
    fun eachPriorityHasItsOwnTimeToStart() {
        // Reported at 10:00 p. m. of Monday, December 1, in Colombia: the operational day starts at 6:00 a. m.
        val reportedAt = Instant.parse("2026-12-02T03:00:00Z")
        val settings = HotelSettings(maintenanceUrgentHours = 2, maintenanceNormalDays = 3)
        fun deadline(priority: TaskPriority) = damageTask("t", priority = priority, createdAt = reportedAt).startDeadline(settings)

        assertEquals(Instant.parse("2026-12-02T05:00:00Z"), deadline(TaskPriority.URGENT))
        assertEquals(Instant.parse("2026-12-02T11:00:00Z"), deadline(TaskPriority.HIGH))
        assertEquals(Instant.parse("2026-12-05T03:00:00Z"), deadline(TaskPriority.NORMAL))
        assertNull(deadline(TaskPriority.LOW))
    }

    @Test
    fun aTaskIsLateOnlyWhileNobodyHasStartedIt() {
        val reportedAt = Instant.parse("2026-12-02T13:00:00Z")
        val urgent = damageTask("t", priority = TaskPriority.URGENT, createdAt = reportedAt)
        val settings = HotelSettings()
        val later = Instant.parse("2026-12-02T14:30:00Z")

        assertFalse(urgent.isLate(Instant.parse("2026-12-02T13:30:00Z"), settings))
        assertTrue(urgent.isLate(later, settings))
        assertFalse(urgent.copy(state = TaskState.IN_PROGRESS).isLate(later, settings))
        assertFalse(urgent.copy(startedAt = reportedAt).isLate(later, settings))
        assertFalse(urgent.copy(priority = TaskPriority.LOW).isLate(later, settings))
    }

    @Test
    fun theAlertsCountTheUrgentOnesAndWhatWaitsForEachOne() {
        val tasks = listOf(
            damageTask("urgent-free", priority = TaskPriority.URGENT),
            damageTask("mine", assignedTo = "carlos"),
            damageTask("mine-doing", state = TaskState.IN_PROGRESS, assignedTo = "carlos"),
            damageTask("urgent-mario", priority = TaskPriority.URGENT, assignedTo = "mario"),
        ).map { TaskListing(it, 305, null) }

        val maintenance = TaskBoard(user = carlos, tasks = tasks.filter { carlos.sees(it.task) }).alerts
        val front = TaskBoard(user = reception, tasks = tasks).alerts

        assertEquals(TaskAlerts(urgentNotStarted = 1, needingAttention = 2, onlyUrgent = UrgentTask("urgent-free", 305)), maintenance)
        assertEquals(TaskAlerts(urgentNotStarted = 2, needingAttention = 1), front)
        assertEquals(TaskAlerts(), TaskBoard().alerts)
    }
}
