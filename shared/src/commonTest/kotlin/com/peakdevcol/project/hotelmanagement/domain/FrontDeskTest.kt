package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.ArrivalStep
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TodayArrival
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveFrontDeskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTodayReservationsUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeOrderRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomBlockRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.cleaning
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.day
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.fakes.room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** RF-RES-09 with the redesign of 2026-12-26: the button of an arrival, by how its room is. */
class FrontDeskTest {
    private val rooms = FakeRoomRepository(room("r-305", 305))
    private val tasks = FakeRoomTaskRepository()
    private val blocks = FakeRoomBlockRepository()
    private val reservations = FakeReservationRepository(reservation("marta", "r-305", "2026-12-26", "2026-12-28", roomNumber = 305))

    private suspend fun arrival(): TodayArrival = ObserveFrontDeskUseCase(
        ObserveTodayReservationsUseCase(reservations, rooms, FakeSettingsRepository(), clockAt("2026-12-26T15:00:00Z")),
        FakeOrderRepository(),
        tasks,
        blocks,
    )().first().arrivals.single()

    private fun leaveRoom(housekeeping: Housekeeping) {
        rooms.rooms.value = listOf(room("r-305", 305).copy(housekeeping = housekeeping))
    }

    @Test
    fun aReadyRoomTakesTheCheckIn() = runTest {
        assertEquals(ArrivalStep.CheckIn, arrival().step)
    }

    @Test
    fun aRoomToCleanAsksToPutItsCleaningFirstOnlyOnce() = runTest {
        leaveRoom(Housekeeping.DIRTY)
        val cleaning = cleaning("c1")
        tasks.tasks.value = listOf(damageTask("d1", roomId = "r-305"), cleaning)
        assertEquals(ArrivalStep.Prioritize(cleaning), arrival().step)

        tasks.tasks.value = listOf(cleaning("c0"), cleaning.copy(priority = TaskPriority.URGENT))
        assertEquals(ArrivalStep.Prioritized, arrival().step)
    }

    @Test
    fun aRoomToCleanWithoutAnOpenCleaningKeepsTheCheckIn() = runTest {
        leaveRoom(Housekeeping.DIRTY)
        tasks.tasks.value = listOf(cleaning("done", state = TaskState.DONE), cleaning("other", roomId = "r-101"))

        assertEquals(ArrivalStep.CheckIn, arrival().step)
    }

    @Test
    fun aRoomBeingCleanedOrStillOccupiedWaits() = runTest {
        leaveRoom(Housekeeping.CLEANING)
        assertEquals(ArrivalStep.Wait, arrival().step)

        rooms.rooms.value = listOf(room("r-305", 305).copy(occupancy = Occupancy.OCCUPIED))
        assertEquals(ArrivalStep.Wait, arrival().step)
    }

    @Test
    fun aRoomBlockedTonightAsksForAnotherOne() = runTest {
        blocks.blocks.value = listOf(RoomBlock("b", "r-305", Stay(day("2026-12-27"), day("2026-12-29")), "Aire", "d1", "carlos"))
        assertEquals(ArrivalStep.CheckIn, arrival().step, "it is blocked from tomorrow")

        blocks.blocks.value = listOf(RoomBlock("b", "r-305", Stay(day("2026-12-26"), day("2026-12-29")), "Aire", "d1", "carlos"))
        assertEquals(RoomStatus.MAINTENANCE, arrival().roomStatus)
        assertEquals(ArrivalStep.ChangeRoom, arrival().step)
    }
}
