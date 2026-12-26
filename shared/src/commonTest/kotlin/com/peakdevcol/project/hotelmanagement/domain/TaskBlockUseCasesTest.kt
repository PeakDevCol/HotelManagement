package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.fakes.roomActivity
import com.peakdevcol.project.hotelmanagement.fakes.FakeChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCleaningRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.DepartureCleaningPlanner
import com.peakdevcol.project.hotelmanagement.domain.model.BlockDays
import com.peakdevcol.project.hotelmanagement.domain.model.BoardRoom
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyPeriod
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.RoomNight
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.TakenNight
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEventType
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.actionsFor
import com.peakdevcol.project.hotelmanagement.domain.model.isValidBlockDays
import com.peakdevcol.project.hotelmanagement.domain.usecase.BlockRoomUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CancelTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ExtendBlockUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishDetails
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.HotelToday
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveOccupancyUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRoomBoardUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TakenNightsFinder
import com.peakdevcol.project.hotelmanagement.domain.usecase.TaskStepRunner
import com.peakdevcol.project.hotelmanagement.domain.usecase.UnblockRoomUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.day
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.roomType
import com.peakdevcol.project.hotelmanagement.fakes.technician
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** RF-MAN-03, RF-TAR-04 and RF-MAN-05, with decisions 1A to 6A of the third PR of M14. */
class TaskBlockUseCasesTest {
    private val users = FakeUserRepository(
        technician("carlos", "Carlos Pérez"),
        technician("mario", "Mario Díaz"),
        employee("rita", "Rita Gómez", area = UserArea.RECEPTION),
        employee("admin", "Laura Méndez", UserType.ADMIN).copy(area = UserArea.MANAGEMENT),
    )

    // 10:00 a. m. of Wednesday, December 2, in Colombia: the operational day is the 2nd.
    private val clock = clockAt("2026-12-02T15:00:00Z")
    private val settings = FakeSettingsRepository()
    private val today = HotelToday(settings, clock)
    private val reservations = FakeReservationRepository(reservation("r-ana", "r-305", "2026-12-06", "2026-12-08", guestName = "Ana Rojas"))
    private val tasks = FakeRoomTaskRepository(
        damageTask("mine", assignedTo = "carlos", state = TaskState.IN_PROGRESS),
        nights = reservations.nights,
    )
    private val rooms = FakeRoomRepository(room("r-305", 305))

    private fun runner(userId: String = "carlos") = TaskStepRunner(FakeAuthRepository(userId = userId), users, tasks)

    private fun finder() = TakenNightsFinder(reservations, reservations)

    private fun block(userId: String = "carlos") = BlockRoomUseCase(runner(userId), finder(), today)

    private fun task(id: String = "mine") = tasks.tasks.value.first { it.id == id }

    private fun blockOf(id: String = "mine") = tasks.blocks.value.first { it.taskId == id }

    @Test
    fun aBlockHoldsFromOneToThirtyNightsFromToday() {
        val today = day("2026-12-02")

        assertTrue(isValidBlockDays(BlockDays(today, day("2026-12-03")), today))
        assertTrue(isValidBlockDays(BlockDays(today, day("2027-01-01")), today))
        assertFalse(isValidBlockDays(BlockDays(today, day("2027-01-02")), today))
        assertFalse(isValidBlockDays(BlockDays(today, today), today))
        assertFalse(isValidBlockDays(BlockDays(day("2026-12-01"), day("2026-12-03")), today))
        assertTrue(isValidBlockDays(BlockDays(today, until = null), today), "with no end date")
        assertFalse(isValidBlockDays(BlockDays(day("2026-12-01"), until = null), today))
    }

    @Test
    fun whoHasTheTaskReceptionAndTheAdministratorsBlockAndOthersDoNot() = runTest {
        val mine = task()

        assertTrue(TaskAction.BLOCK in mine.actionsFor(users.employeeOf("carlos")))
        assertTrue(TaskAction.BLOCK in mine.actionsFor(users.employeeOf("rita")))
        assertTrue(TaskAction.BLOCK in mine.actionsFor(users.employeeOf("admin")))
        assertTrue(mine.actionsFor(users.employeeOf("mario")).isEmpty())
        val blocked = mine.copy(blockId = "b")
        assertEquals(
            listOf(TaskAction.FINISH, TaskAction.RETURN, TaskAction.EXTEND_BLOCK, TaskAction.UNBLOCK, TaskAction.ATTACH_PHOTO),
            blocked.actionsFor(users.employeeOf("carlos")),
        )
    }

    @Test
    fun blockingHoldsTheNightsSoNobodyReservesThem() = runTest {
        block().invoke(task(), BlockDays(day("2026-12-02"), day("2026-12-05"))).getOrThrow()

        val block = blockOf()
        assertEquals(block.id, task().blockId)
        assertEquals("r-305", block.roomId)
        assertEquals("carlos", block.createdBy)
        assertEquals(listOf(day("2026-12-02"), day("2026-12-03"), day("2026-12-04")), reservations.nights.value.filter { it.blockId == block.id }.map { it.date })
        val (_, step) = tasks.steps.single()
        assertEquals(TaskEventType.BLOCKED, step.event.type)
        assertEquals(block.days, step.event.block)
    }

    @Test
    fun aBlockWithNoEndDateHoldsNoNightsAndCannotBeExtended() = runTest {
        // The fixture holds nights of this room on the 6th and 7th, so it starts after them.
        block().invoke(task(), BlockDays(day("2026-12-09"), until = null)).getOrThrow()

        val block = blockOf()
        assertTrue(block.isOpenEnded)
        assertTrue(block.holdsNight(day("2027-06-01")))
        assertTrue(reservations.nights.value.none { it.blockId == block.id }, "the room itself says it is blocked")
        assertEquals(BlockDays(day("2026-12-09"), null), tasks.steps.single().second.event.block)
        assertEquals(TaskError.InvalidBlockDates, ExtendBlockUseCase(runner(), finder())(task(), block, 1).exceptionOrNull())
    }

    @Test
    fun aBlockWithNoEndDateLooksAtEveryNightAheadAndAsksNothingOnTheTask() = runTest {
        reservations.nights.value += RoomNight(roomId = "r-305", date = day("2027-03-10"), reservationId = "later")

        val error = block().invoke(task(), BlockDays(day("2026-12-09"), until = null)).exceptionOrNull() as TaskError.NightsTaken

        assertEquals(listOf(day("2027-03-10")), error.nights.map { it.date })
        assertFalse(error.requested)
        assertNull(task().blockRequest)
        assertTrue(tasks.steps.isEmpty())
    }

    @Test
    fun aBlockStartsTodayOrLaterAndHasAtMostThirtyNights() = runTest {
        assertEquals(TaskError.InvalidBlockDates, block().invoke(task(), BlockDays(day("2026-12-01"), day("2026-12-03"))).exceptionOrNull())
        assertEquals(TaskError.InvalidBlockDates, block().invoke(task(), BlockDays(day("2026-12-02"), day("2027-01-02"))).exceptionOrNull())
        assertTrue(tasks.steps.isEmpty())
    }

    @Test
    fun takenNightsLeaveTheBlockPendingForReceptionWithoutTheNamesForMaintenance() = runTest {
        val error = block().invoke(task(), BlockDays(day("2026-12-05"), day("2026-12-08"))).exceptionOrNull()

        assertEquals(
            TaskError.NightsTaken(listOf(TakenNight(day("2026-12-06"), byBlock = false), TakenNight(day("2026-12-07"), byBlock = false)), requested = true),
            error,
        )
        assertEquals(Stay(day("2026-12-05"), day("2026-12-08")), task().blockRequest)
        assertNull(task().blockId)
        assertTrue(tasks.blocks.value.isEmpty())
        assertEquals(TaskEventType.BLOCK_REQUESTED, tasks.steps.single().second.event.type)
    }

    @Test
    fun receptionSeesWhoHoldsTheTakenNights() = runTest {
        val error = block(userId = "rita").invoke(task(), BlockDays(day("2026-12-06"), day("2026-12-07"))).exceptionOrNull() as TaskError.NightsTaken

        assertEquals(listOf("Ana Rojas"), error.nights.map { it.guestName })
    }

    @Test
    fun extendingAddsNightsUpToThirtyIfNobodyHoldsThem() = runTest {
        block().invoke(task(), BlockDays(day("2026-12-02"), day("2026-12-04"))).getOrThrow()
        val extend = ExtendBlockUseCase(runner(), finder())

        extend(task(), blockOf(), 1).getOrThrow()
        assertEquals(day("2026-12-05"), blockOf().days.until)
        assertTrue(reservations.nights.value.any { it.blockId != null && it.date == day("2026-12-04") })

        val taken = extend(task(), blockOf(), 2).exceptionOrNull()
        assertEquals(TaskError.NightsTaken(listOf(TakenNight(day("2026-12-06"), byBlock = false)), requested = false), taken)
        assertEquals(TaskError.InvalidBlockDates, extend(task(), blockOf(), 28).exceptionOrNull())
    }

    @Test
    fun liftingFreesTheNightsFromTodayAndKeepsTheOnesGone() = runTest {
        tasks.blocks.value = listOf(RoomBlock("b", "r-305", Stay(day("2026-11-30"), day("2026-12-04")), "Aire", "mine", "carlos"))
        tasks.tasks.value = tasks.tasks.value.map { it.copy(blockId = "b") }
        reservations.nights.value += tasks.blocks.value.single().roomNights

        UnblockRoomUseCase(runner(), today).invoke(task(), blockOf()).getOrThrow()

        val block = blockOf()
        assertFalse(block.active)
        assertEquals(BlockDays(day("2026-11-30"), day("2026-12-02")), block.days)
        assertEquals(listOf(day("2026-11-30"), day("2026-12-01")), reservations.nights.value.filter { it.blockId == "b" }.map { it.date })
        assertNull(task().blockId)
    }

    @Test
    fun finishingLiftsTheBlockAndLeavesTheFreeRoomToBeCleaned() = runTest {
        block().invoke(task(), BlockDays(day("2026-12-02"), day("2026-12-04"))).getOrThrow()
        val finish = FinishTaskUseCase(runner(), today, FakeCleaningRepository(tasks, rooms), FakeChecklistTemplateRepository())

        finish(task(), FinishDetails("Cambié el compresor", "", null, 120, roomNeedsCleaning = true), blockOf(), rooms.rooms.value.single()).getOrThrow()

        assertEquals(TaskState.DONE, task().state)
        assertFalse(blockOf().active)
        assertTrue(reservations.nights.value.none { it.blockId != null })
        assertEquals(Housekeeping.DIRTY, rooms.rooms.value.single().housekeeping)
        assertEquals("carlos", rooms.rooms.value.single().housekeepingChangedBy)
    }

    @Test
    fun theRoomStaysCleanWhenUncheckedOrOccupied() = runTest {
        val finish = FinishTaskUseCase(runner(), today, FakeCleaningRepository(tasks, rooms), FakeChecklistTemplateRepository())
        val details = FinishDetails("Cambié el control", "", null, 5, roomNeedsCleaning = false)

        finish(task(), details, room = rooms.rooms.value.single()).getOrThrow()
        assertEquals(Housekeeping.CLEAN, rooms.rooms.value.single().housekeeping)

        val occupied = rooms.rooms.value.single().copy(occupancy = Occupancy.OCCUPIED)
        tasks.tasks.value += damageTask("other", assignedTo = "carlos", state = TaskState.IN_PROGRESS)
        finish(task("other"), details.copy(roomNeedsCleaning = true), room = occupied).getOrThrow()
        assertEquals(Housekeeping.CLEAN, rooms.rooms.value.single().housekeeping)
    }

    @Test
    fun cancellingLiftsTheBlock() = runTest {
        block().invoke(task(), BlockDays(day("2026-12-03"), day("2026-12-05"))).getOrThrow()

        CancelTaskUseCase(runner("admin"), today).invoke(task(), "Duplicada", blockOf()).getOrThrow()

        assertFalse(blockOf().active)
        // It had not started, so every night is freed.
        assertEquals(BlockDays(day("2026-12-03"), day("2026-12-03")), blockOf().days)
        assertTrue(reservations.nights.value.none { it.blockId != null })
    }

    @Test
    fun theBoardShowsInMaintenanceOnlyTheNightsTheBlockHolds() = runTest {
        val types = FakeRoomTypeRepository(roomType("double", "Doble"))
        fun board() = ObserveRoomBoardUseCase(FakeAuthRepository("rita"), users, users, rooms, types, roomActivity(reservations, tasks), tasks, settings, clock)
        tasks.blocks.value = listOf(RoomBlock("b", "r-305", Stay(day("2026-12-03"), day("2026-12-05")), "Aire", "mine", "carlos"))

        assertEquals(RoomStatus.AVAILABLE, board().invoke().first().roomOf("r-305")?.status)

        tasks.blocks.value = listOf(RoomBlock("b", "r-305", Stay(day("2026-12-02"), day("2026-12-05")), "Aire", "mine", "carlos"))
        val room: BoardRoom? = board().invoke().first().roomOf("r-305")
        assertEquals(RoomStatus.MAINTENANCE, room?.status)
        assertEquals("b", room?.block?.id)
    }

    @Test
    fun theCalendarShowsTheBlocksThatTouchThePeriod() = runTest {
        tasks.blocks.value = listOf(
            RoomBlock("in", "r-305", Stay(day("2026-12-03"), day("2026-12-05")), "Aire", "mine", "carlos"),
            RoomBlock("lifted-before-starting", "r-305", Stay(day("2026-12-04"), day("2026-12-04")), "Aire", "mine", "carlos", active = false),
            RoomBlock("after", "r-305", Stay(day("2027-01-20"), day("2027-01-22")), "Aire", "mine", "carlos"),
        )

        val calendar = ObserveOccupancyUseCase(reservations, rooms, FakeRoomTypeRepository(roomType("double", "Doble")), tasks)
            .invoke(OccupancyPeriod.from(day("2026-12-02")), today = day("2026-12-02"))
            .first()

        assertEquals(listOf("in"), calendar.rooms.single().blocks.map { it.id })
    }

    private suspend fun FakeUserRepository.employeeOf(id: String) = observeUser(id).first()!!
}
