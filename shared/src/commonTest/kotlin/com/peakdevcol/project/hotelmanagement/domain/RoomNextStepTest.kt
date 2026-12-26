package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.BoardRoom
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDestination
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.RoomAccount
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBoard
import com.peakdevcol.project.hotelmanagement.domain.model.RoomMainAction
import com.peakdevcol.project.hotelmanagement.domain.model.RoomNextStep
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.mainActionOf
import com.peakdevcol.project.hotelmanagement.domain.model.nextStepOn
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRoomBoardUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeOrderRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomBlockRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.cleaning
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.day
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.order
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.roomActivity
import com.peakdevcol.project.hotelmanagement.fakes.roomType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** RF-HAB-04 with the redesign of 2026-12-26: what comes next in each room, and its main button. */
class RoomNextStepTest {
    private val rooms = FakeRoomRepository(room("r-204", 204))
    private val users = FakeUserRepository(
        employee("admin", "Laura Méndez", UserType.ADMIN),
        employee("reception", "Carlos Gómez", area = UserArea.RECEPTION),
        employee("rosa", "Rosa Díaz", area = UserArea.HOUSEKEEPING),
        employee("waiter", "Ana Rojas"),
    )
    private val reservations = FakeReservationRepository()
    private val tasks = FakeRoomTaskRepository()
    private val orders = FakeOrderRepository()
    private val blocks = FakeRoomBlockRepository(
        RoomBlock("b", "r-305", Stay(day("2026-12-25"), day("2026-12-29")), "Aire", "repair", "carlos"),
    )
    private val today = day("2026-12-26")

    private suspend fun board(userId: String = "reception"): RoomBoard = ObserveRoomBoardUseCase(
        FakeAuthRepository(userId), users, users, rooms, FakeRoomTypeRepository(roomType("double", "Doble")),
        roomActivity(reservations, tasks, orders), blocks, FakeSettingsRepository(), clockAt("2026-12-26T15:00:00Z"),
    )().first()

    private fun RoomBoard.room204(): BoardRoom = roomOf("r-204")!!

    private suspend fun nextStep(userId: String = "reception"): RoomNextStep? = board(userId).room204().nextStepOn(today)

    private suspend fun mainAction(userId: String = "reception"): RoomMainAction? = board(userId).let { it.mainActionOf(it.room204()) }

    /** Marta, two nights of $80.000. */
    private fun host(checkIn: String, checkOut: String, paid: Long = 0) {
        rooms.rooms.value = listOf(room("r-204", 204).copy(occupancy = Occupancy.OCCUPIED, stayReservationId = "marta", expectedCheckOutDate = day(checkOut)))
        reservations.reservations.value += reservation("marta", "r-204", checkIn, checkOut, guestName = "Marta Lucía Peña", rate = 80_000)
            .copy(state = ReservationState.CHECKED_IN, paidAmount = paid)
    }

    private fun reserve(checkIn: String, checkOut: String) {
        val andrea = reservation("andrea", "r-204", checkIn, checkOut, guestName = "Andrea Castillo")
        reservations.reservations.value += andrea
        reservations.nights.value += andrea.roomNights
    }

    private fun leaveRoom(housekeeping: Housekeeping) {
        rooms.rooms.value = listOf(room("r-204", 204).copy(housekeeping = housekeeping))
    }

    @Test
    fun aGuestWhoLeavesTodayOwesTheStayAndTheOrdersToTheRoom() = runTest {
        host("2026-12-24", "2026-12-26")
        orders.openOrders.value = listOf(order("o1", destination = OrderDestination.Room(204)), order("o2", destination = OrderDestination.Room(205)))

        val room = board().room204()

        assertEquals(RoomAccount(stayBalance = 160_000, unpaidOrderCount = 1, unpaidOrdersAmount = 7_000), room.account)
        assertEquals(RoomNextStep.LeavesToday(due = 167_000), room.nextStepOn(today))
        assertEquals(RoomMainAction.CheckOut("marta", owes = true), mainAction())
    }

    @Test
    fun aGuestWhoPaidEverythingLeavesWithoutACharge() = runTest {
        host("2026-12-24", "2026-12-26", paid = 160_000)

        assertEquals(RoomNextStep.LeavesToday(due = 0), nextStep())
        assertEquals(RoomMainAction.CheckOut("marta", owes = false), mainAction())
    }

    @Test
    fun whatIsPaidInAdvanceNeverPaysTheOrders() {
        val account = RoomAccount(stayBalance = -50_000, unpaidOrderCount = 1, unpaidOrdersAmount = 46_000)

        assertEquals(46_000, account.due)
        assertEquals(50_000, account.credit)
    }

    @Test
    fun aGuestWhoShouldHaveLeftSaysSinceWhenAndIsCheckedOut() = runTest {
        host("2026-12-23", "2026-12-25")

        assertEquals(RoomNextStep.ShouldHaveLeft(day("2026-12-25")), nextStep())
        assertEquals(RoomMainAction.CheckOut("marta", owes = true), mainAction())
    }

    @Test
    fun aGuestWhoStaysSaysWhenTheyLeaveAndOnlyOpensTheStay() = runTest {
        host("2026-12-25", "2026-12-27")
        assertEquals(RoomNextStep.LeavesTomorrow, nextStep())
        assertEquals(RoomMainAction.OpenStay("marta"), mainAction())

        reservations.reservations.value = emptyList()
        host("2026-12-25", "2026-12-28")
        assertEquals(RoomNextStep.LeavesOn(day("2026-12-28")), nextStep())
    }

    @Test
    fun aFreeRoomNamesWhoArrivesTodayAndChecksThemIn() = runTest {
        reserve("2026-12-26", "2026-12-28")

        assertEquals("Andrea Castillo", board().room204().guestName)
        assertEquals(RoomNextStep.ArrivesToday, nextStep())
        assertEquals(RoomMainAction.CheckIn("andrea"), mainAction())
    }

    @Test
    fun aRoomStillOccupiedNamesTheGuestInItAndNotTheOneWhoArrives() = runTest {
        host("2026-12-24", "2026-12-26")
        reserve("2026-12-26", "2026-12-28")

        val room = board().room204()

        assertEquals("Marta Lucía Peña", room.guestName)
        assertEquals("andrea", room.arrival?.id)
        assertEquals(RoomNextStep.LeavesToday(due = 160_000), room.nextStepOn(today))
    }

    @Test
    fun aMissedArrivalHoldsTheNightAndHasNoCheckIn() = runTest {
        reserve("2026-12-25", "2026-12-27")

        assertEquals(RoomNextStep.ArrivalMissed, nextStep())
        assertNull(mainAction())
    }

    @Test
    fun aMissedArrivalWhoseNightsAreOverLeavesTheRoomFree() = runTest {
        reserve("2026-12-25", "2026-12-26")

        assertEquals(RoomNextStep.FreeTonight, nextStep())
        assertEquals(RoomMainAction.WalkIn, mainAction())
    }

    @Test
    fun theOtherEmployeesKnowTheDaysButNeitherTheGuestsNorTheMoney() = runTest {
        reserve("2026-12-26", "2026-12-28")
        val arriving = board("waiter").room204()
        assertEquals(RoomNextStep.ArrivesToday, arriving.nextStepOn(today))
        assertNull(arriving.arrival)
        assertNull(arriving.guestName)

        host("2026-12-24", "2026-12-26")
        val leaving = board("waiter").room204()
        assertEquals(RoomNextStep.LeavesToday(due = null), leaving.nextStepOn(today))
        assertNull(leaving.account)
        assertNull(mainAction("waiter"))
    }

    @Test
    fun onlyWhoKnowsTheReservationsReadsThatTheNightIsFree() = runTest {
        assertEquals(RoomNextStep.FreeTonight, nextStep())
        assertNull(nextStep("waiter"))
    }

    @Test
    fun anUrgentDamageGoesBeforeADepartureUntilItIsFinished() = runTest {
        host("2026-12-24", "2026-12-26")
        tasks.tasks.value = listOf(damageTask("d", "r-204", TaskPriority.URGENT, state = TaskState.IN_PROGRESS))
        assertEquals(RoomNextStep.UrgentDamage, nextStep())

        tasks.tasks.value = listOf(damageTask("d", "r-204", TaskPriority.URGENT, state = TaskState.DONE))
        assertEquals(RoomNextStep.LeavesToday(due = 160_000), nextStep())
    }

    @Test
    fun aRoomInMaintenanceSaysWhenItIsFreeEvenWithAnUrgentDamage() = runTest {
        rooms.rooms.value = listOf(room("r-305", 305))
        tasks.tasks.value = listOf(damageTask("repair", "r-305", TaskPriority.URGENT))

        val board = board()
        val room = board.roomOf("r-305")!!

        assertEquals(RoomNextStep.InMaintenance(room.block!!), room.nextStepOn(today))
        assertEquals(RoomMainAction.OpenMaintenance("repair"), board.mainActionOf(room))
    }

    @Test
    fun aRoomBeingCleanedSaysByWhomUnlessSomeoneArrivesToday() = runTest {
        leaveRoom(Housekeeping.CLEANING)
        tasks.tasks.value = listOf(cleaning("c", roomId = "r-204", state = TaskState.IN_PROGRESS, assignedTo = "rosa"))
        assertEquals(RoomNextStep.BeingCleaned("Rosa Díaz"), nextStep())
        assertEquals(RoomMainAction.OpenCleaning("c"), mainAction())
        assertEquals(RoomMainAction.OpenCleaning("c"), mainAction("rosa"))

        reserve("2026-12-26", "2026-12-28")
        assertEquals(RoomNextStep.ArrivesToday, nextStep())
    }

    @Test
    fun aRoomToCleanWithoutATaskIsMarkedCleanOnlyByAnAdministrator() = runTest {
        leaveRoom(Housekeeping.DIRTY)

        assertEquals(RoomMainAction.MarkClean, mainAction("admin"))
        assertNull(mainAction("reception"))
        assertNull(mainAction("rosa"))
    }

    @Test
    fun anInactiveRoomHasNothingNext() = runTest {
        rooms.rooms.value = listOf(room("r-204", 204).copy(active = false))

        assertNull(nextStep("admin"))
        assertNull(mainAction("admin"))
    }
}
