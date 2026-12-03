package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskBoard
import com.peakdevcol.project.hotelmanagement.domain.model.TaskGroup
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.actionsFor
import com.peakdevcol.project.hotelmanagement.domain.model.sees
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.technician
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Sections 3, 6.11 and 6.13: who sees and does each task, and in what order the list shows them. */
class RoomTaskTest {
    private val carlos = technician("carlos", "Carlos Pérez")
    private val mario = technician("mario", "Mario Díaz")
    private val reception = employee("rita", "Rita Gómez", UserType.RECEPTION).copy(area = UserArea.RECEPTION)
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
        assertEquals(listOf(TaskAction.START), taken.actionsFor(carlos))
        assertEquals(listOf(TaskAction.FINISH, TaskAction.RETURN), inProgress.actionsFor(carlos))
        assertTrue(taken.actionsFor(mario).isEmpty())
        assertTrue(inProgress.actionsFor(mario).isEmpty())
    }

    @Test
    fun receptionAndTheOtherAreasDoNotDoMaintenanceTasks() {
        val free = damageTask("free")

        assertTrue(free.actionsFor(reception).isEmpty())
        assertTrue(free.actionsFor(waiter).isEmpty())
        assertTrue(free.actionsFor(technician("ana", "Ana").copy(area = UserArea.HOUSEKEEPING)).isEmpty())
    }

    @Test
    fun anAdministratorTakesFreeTasksAndCancelsAnyOpenOne() {
        assertEquals(listOf(TaskAction.TAKE, TaskAction.CANCEL), damageTask("free").actionsFor(admin))
        assertEquals(listOf(TaskAction.CANCEL), damageTask("doing", state = TaskState.IN_PROGRESS, assignedTo = "carlos").actionsFor(admin))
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
}
