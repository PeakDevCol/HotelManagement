package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistTemplates
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.NotDoneReason
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskBoard
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEventType
import com.peakdevcol.project.hotelmanagement.domain.model.TaskGroup
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.model.UrgentTask
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.actionsFor
import com.peakdevcol.project.hotelmanagement.domain.model.dailyCleaningOf
import com.peakdevcol.project.hotelmanagement.domain.model.departureCleaningOf
import com.peakdevcol.project.hotelmanagement.domain.model.sees
import com.peakdevcol.project.hotelmanagement.domain.model.showsAgainAt
import com.peakdevcol.project.hotelmanagement.fakes.cleaning
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.housekeeper
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.technician
import com.peakdevcol.project.hotelmanagement.domain.model.isLate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** RF-LIM-01 to RF-LIM-05 with the decisions of M15 and of its first PR. */
class CleaningTaskTest {
    private val lina = housekeeper("lina", "Lina Torres")
    private val carlos = technician("carlos", "Carlos Pérez")
    private val rita = employee("rita", "Rita Gómez", area = UserArea.RECEPTION)
    private val today = CalendarDate(2026, 12, 2)

    @Test
    fun housekeepingTakesTheFreeCleaningsAndMaintenanceDoesNot() {
        val free = cleaning("c1")

        assertEquals(listOf(TaskAction.TAKE), free.actionsFor(lina))
        assertTrue(lina.sees(free))
        assertFalse(carlos.sees(free))
        assertTrue(free.actionsFor(carlos).isEmpty())
    }

    @Test
    fun whoHasTheCleaningSaysItWasNotDoneAndNobodyBlocksItsRoom() {
        val mine = cleaning("c1", assignedTo = "lina", state = TaskState.IN_PROGRESS)

        assertEquals(listOf(TaskAction.FINISH, TaskAction.RETURN, TaskAction.NOT_DONE, TaskAction.ATTACH_PHOTO), mine.actionsFor(lina))
        assertFalse(TaskAction.BLOCK in mine.actionsFor(rita))
    }

    @Test
    fun receptionPutsACleaningFirstButNotADamage() {
        assertTrue(TaskAction.PRIORITIZE in cleaning("c1").actionsFor(rita))
        assertFalse(TaskAction.PRIORITIZE in cleaning("c1").copy(priority = TaskPriority.URGENT).actionsFor(rita))
        assertFalse(TaskAction.PRIORITIZE in damageTask("d1").actionsFor(rita))
        assertFalse(TaskAction.PRIORITIZE in cleaning("c1").actionsFor(lina))
    }

    @Test
    fun aCleaningLeftForDoNotDisturbStartsAgainAfterItsHours() {
        val left = cleaning("c1", assignedTo = "lina").copy(
            state = TaskState.NOT_DONE,
            notDoneReason = NotDoneReason.DO_NOT_DISTURB,
            notDoneAt = Instant.parse("2026-12-02T15:00:00Z"),
        )
        val refused = left.copy(notDoneReason = NotDoneReason.REFUSED)

        assertEquals(listOf(TaskAction.START), left.actionsFor(lina))
        assertTrue(refused.actionsFor(lina).isEmpty())
        assertEquals(Instant.parse("2026-12-02T17:00:00Z"), left.showsAgainAt(HotelSettings()))
        assertNull(refused.showsAgainAt(HotelSettings()))
    }

    @Test
    fun theDayGivesAStayoverToTheOccupiedRoomsThatDoNotLeaveToday() {
        val rooms = listOf(
            room("r-101", 101).copy(occupancy = Occupancy.OCCUPIED, expectedCheckOutDate = today.plusDays(2)),
            room("r-102", 102).copy(occupancy = Occupancy.OCCUPIED, expectedCheckOutDate = today),
            room("r-103", 103).copy(occupancy = Occupancy.OCCUPIED, expectedCheckOutDate = today.plusDays(1)),
            room("r-104", 104).copy(occupancy = Occupancy.OCCUPIED, active = false),
        )
        val yesterdaysStillOpen = cleaning("old", TaskType.STAYOVER, roomId = "r-103", dueDate = today.plusDays(-1))

        val day = dailyCleaningOf(today, rooms, listOf(yesterdaysStillOpen), emptySet(), HotelSettings(), ChecklistTemplates(), createdBy = "lina")

        val stayover = day.tasks.single()
        assertEquals("r-101_2026-12-02_stayover", stayover.id)
        assertEquals(TaskType.STAYOVER to today, stayover.type to stayover.dueDate)
        assertEquals(TaskState.PENDING to TaskPriority.NORMAL, stayover.state to stayover.priority)
        assertTrue(dailyCleaningOf(today, rooms, emptyList(), emptySet(), HotelSettings(dailyStayover = false), ChecklistTemplates(), "lina").tasks.isEmpty())
    }

    @Test
    fun theDeepCleaningComesToAFreeRoomAfterItsDaysAndTheRestStartCounting() {
        val due = today.plusDays(-30)
        val rooms = listOf(
            room("r-201", 201).copy(deepCleaningSince = due),
            room("r-202", 202).copy(deepCleaningSince = today.plusDays(-29)),
            room("r-203", 203).copy(deepCleaningSince = due),
            room("r-204", 204).copy(deepCleaningSince = due, occupancy = Occupancy.OCCUPIED, expectedCheckOutDate = today),
            room("r-205", 205).copy(deepCleaningSince = due),
            room("r-206", 206),
        )
        val stillOpen = cleaning("deep-205", TaskType.DEEP, roomId = "r-205")

        val day = dailyCleaningOf(today, rooms, listOf(stillOpen), heldTonight = setOf("r-203"), HotelSettings(), ChecklistTemplates(), createdBy = "lina")

        assertEquals(listOf("r-201_2026-12-02_deep"), day.tasks.map { it.id })
        assertEquals(listOf("r-206"), day.startingToCount.filter { it.deepCleaning }.map { it.roomId })
        assertEquals("lina", day.createdBy)
    }

    @Test
    fun aStayThatLeavesGivesItsRoomADepartureAndClosesItsStayover() {
        val stayover = cleaning("s1", TaskType.STAYOVER, roomId = "r-305")

        val cleaning = departureCleaningOf("r-305", "res-1", listOf(stayover, cleaning("s2", TaskType.STAYOVER, roomId = "r-401")), by = "rita")

        assertEquals("r-305_res-1_departure", cleaning.departure.id)
        assertEquals(TaskType.DEPARTURE to "res-1", cleaning.departure.type to cleaning.departure.reservationId)
        assertEquals("s1", cleaning.closedStayover?.id)
        assertEquals(TaskEventType.NOT_DONE to NotDoneReason.GUEST_LEFT, cleaning.closingEvent?.type to cleaning.closingEvent?.notDoneReason)
        assertNull(departureCleaningOf("r-305", "res-2", emptyList(), by = "rita").closedStayover)
    }

    @Test
    fun theUrgentOnesGoFirstThenTheRoomsWithAnArrivalThenByType() {
        fun listing(id: String, type: TaskType, roomId: String, priority: TaskPriority = TaskPriority.NORMAL) =
            TaskListing(cleaning(id, type, roomId = roomId).copy(priority = priority), null, null)
        val board = TaskBoard(
            user = lina,
            tasks = listOf(
                listing("stayover", TaskType.STAYOVER, "r-1"),
                listing("deep", TaskType.DEEP, "r-2"),
                listing("departure", TaskType.DEPARTURE, "r-3"),
                listing("arrival", TaskType.STAYOVER, "r-4"),
                listing("urgent", TaskType.STAYOVER, "r-5", TaskPriority.URGENT),
            ),
            arrivalsToday = setOf("r-4"),
        )

        assertEquals(listOf("urgent", "arrival", "departure", "deep", "stayover"), board.groups.single { it.first == TaskGroup.UNASSIGNED }.second.map { it.task.id })
    }

    @Test
    fun aRoomLeftForDoNotDisturbShowsAgainOnlyOnceItsHoursPass() {
        val left = cleaning("c1", assignedTo = "lina").copy(
            state = TaskState.NOT_DONE,
            notDoneReason = NotDoneReason.DO_NOT_DISTURB,
            notDoneAt = Instant.parse("2026-12-02T15:00:00Z"),
        )
        val board = TaskBoard(user = lina, waiting = listOf(TaskListing(left, 305, null)))

        assertTrue(board.retryAt(Instant.parse("2026-12-02T16:59:00Z")).isEmpty())
        assertEquals(listOf("c1"), board.retryAt(Instant.parse("2026-12-02T17:00:00Z")).map { it.task.id })
        assertEquals("c1", board.listingOf("c1")?.task?.id)
    }

    @Test
    fun anUrgentCleaningRaisesTheWarningOfUrgencyButIsNeverLate() {
        val urgent = cleaning("c1", createdAt = Instant.parse("2026-11-01T11:00:00Z")).copy(priority = TaskPriority.URGENT)
        val board = TaskBoard(user = rita, tasks = listOf(TaskListing(urgent, 305, null)))

        assertFalse(urgent.isLate(Instant.parse("2026-12-02T15:00:00Z"), HotelSettings()))
        assertEquals(1, board.alerts.urgentNotStarted)
        assertEquals(UrgentTask("c1", 305), board.alerts.onlyUrgent)
        assertEquals(1, board.alerts.needingAttention)
    }
}
