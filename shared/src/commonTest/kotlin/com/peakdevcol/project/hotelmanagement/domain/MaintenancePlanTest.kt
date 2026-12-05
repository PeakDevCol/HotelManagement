package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.PlanScope
import com.peakdevcol.project.hotelmanagement.domain.model.RoomNight
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.model.covers
import com.peakdevcol.project.hotelmanagement.domain.model.freeDays
import com.peakdevcol.project.hotelmanagement.domain.model.latestDueDate
import com.peakdevcol.project.hotelmanagement.domain.model.nextDueDate
import com.peakdevcol.project.hotelmanagement.domain.model.pendingDueDate
import com.peakdevcol.project.hotelmanagement.domain.model.tasksDueOn
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.plan
import com.peakdevcol.project.hotelmanagement.fakes.room
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** RF-MAN-06 with decisions 2A and 3A of the fifth PR of M14. */
class MaintenancePlanTest {
    private val start = CalendarDate(2026, 12, 1)
    private val every30 = plan("filters", startDate = start, everyDays = 30)

    @Test
    fun aPlanIsDueOnAFixedCalendarFromItsFirstDay() {
        assertNull(every30.latestDueDate(CalendarDate(2026, 11, 30)))
        assertEquals(start, every30.nextDueDate(CalendarDate(2026, 11, 30)))
        assertEquals(start, every30.latestDueDate(start))
        assertEquals(start, every30.nextDueDate(start))
        assertEquals(start, every30.latestDueDate(CalendarDate(2026, 12, 15)))
        assertEquals(CalendarDate(2026, 12, 31), every30.nextDueDate(CalendarDate(2026, 12, 15)))
        assertEquals(CalendarDate(2027, 1, 30), every30.latestDueDate(CalendarDate(2027, 2, 1)))
    }

    @Test
    fun aDayWhoseTasksWereCreatedIsNotPendingAgain() {
        val created = every30.copy(createdThrough = start)

        assertEquals(start, every30.pendingDueDate(CalendarDate(2026, 12, 15)))
        assertNull(created.pendingDueDate(CalendarDate(2026, 12, 15)))
        assertEquals(CalendarDate(2026, 12, 31), created.pendingDueDate(CalendarDate(2026, 12, 31)))
        assertNull(created.copy(active = false).pendingDueDate(CalendarDate(2026, 12, 31)))
        assertNull(every30.pendingDueDate(CalendarDate(2026, 11, 30)))
    }

    @Test
    fun aPlanCoversAllTheActiveRoomsATypeOrSomeOfThem() {
        val double = room("r-305", 305, roomTypeId = "double")
        val suite = room("r-401", 401, roomTypeId = "suite")
        val inactive = room("r-501", 501).copy(active = false)

        assertEquals(listOf(double, suite), listOf(double, suite, inactive).filter(every30::covers))
        assertTrue(every30.copy(scope = PlanScope.OfType("suite")).covers(suite))
        assertFalse(every30.copy(scope = PlanScope.OfType("suite")).covers(double))
        assertTrue(every30.copy(scope = PlanScope.SomeRooms(setOf("r-305"))).covers(double))
        assertFalse(every30.copy(scope = PlanScope.SomeRooms(setOf("r-305"))).covers(suite))
    }

    @Test
    fun eachRoomGetsANormalPreventiveTaskWithAFixedIdUnlessItsTaskIsStillOpen() {
        val rooms = listOf(room("r-305", 305), room("r-401", 401))
        val stillOpen = damageTask("old", roomId = "r-401").copy(planId = "filters")
        val otherPlan = damageTask("other", roomId = "r-305").copy(planId = "paint")

        val tasks = every30.tasksDueOn(start, rooms, listOf(stillOpen, otherPlan), createdBy = "carlos")

        val task = tasks.single()
        assertEquals("r-305_2026-12-01_filters", task.id)
        assertEquals(TaskType.PREVENTIVE, task.type)
        assertEquals(TaskPriority.NORMAL, task.priority)
        assertEquals(TaskState.PENDING, task.state)
        assertEquals("Limpiar los filtros del aire", task.description)
        assertEquals("filters" to start, task.planId to task.dueDate)
        assertNull(task.category)
        assertNull(task.assignedTo)
    }

    @Test
    fun theFreeDaysAreTheNextTwoWeeksWithoutANightHeld() {
        val held = listOf(RoomNight("r-305", CalendarDate(2026, 12, 3), "res-1"), RoomNight("r-305", CalendarDate(2026, 12, 4), blockId = "b-1"))

        val days = freeDays(CalendarDate(2026, 12, 2), held)

        assertEquals(12, days.size)
        assertEquals(CalendarDate(2026, 12, 2), days.first())
        assertEquals(CalendarDate(2026, 12, 15), days.last())
        assertFalse(CalendarDate(2026, 12, 3) in days)
    }
}
