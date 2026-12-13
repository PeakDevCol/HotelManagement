package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveOrderRoomsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRoomsToReportUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.roomType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** RF-ORD-03 and RF-MAN-01 with the decision of 2026-12-12: the rooms an order or a damage is chosen from. */
class RoomChoiceUseCasesTest {
    private val rooms = FakeRoomRepository(
        occupied(room("r-204", 204)),
        occupied(room("r-101", 101, roomTypeId = "suite")),
        occupied(room("r-999", 999)).copy(active = false),
        room("r-305", 305),
    )
    private val types = FakeRoomTypeRepository(roomType("double", "Doble"), roomType("suite", "Suite"))
    private val reservations = FakeReservationRepository(
        reservation("ana", "r-204", "2026-12-11", "2026-12-14", guestName = "Ana Rojas").copy(state = ReservationState.CHECKED_IN),
        reservation("luis", "r-305", "2026-12-20", "2026-12-21", guestName = "Luis Pérez"),
    )
    private val users = FakeUserRepository(
        employee("waiter", "Mario Mesero"),
        employee("reception", "Carlos Gómez", area = UserArea.RECEPTION),
        employee("admin", "Laura Méndez", UserType.ADMIN, area = UserArea.MANAGEMENT),
    )

    private fun occupied(room: Room) = room.copy(occupancy = Occupancy.OCCUPIED)

    private fun orderRoomsFor(userId: String) = ObserveOrderRoomsUseCase(FakeAuthRepository(userId), users, rooms, types, reservations)

    @Test
    fun anOrderGoesOnlyToAnActiveOccupiedRoomByNumber() = runTest {
        val orderRooms = orderRoomsFor("waiter")().first()

        assertEquals(listOf(101, 204), orderRooms.rooms.map { it.room.number })
        assertEquals(listOf("Suite", "Doble"), orderRooms.rooms.map { it.type?.name })
    }

    @Test
    fun onlyReceptionAndTheAdministratorsSeeTheGuests() = runTest {
        val forService = orderRoomsFor("waiter")().first()
        assertFalse(forService.withGuests)
        assertTrue(forService.rooms.all { it.guestName == null }, "RNF-14")

        listOf("reception", "admin").forEach { userId ->
            val withGuests = orderRoomsFor(userId)().first()
            assertTrue(withGuests.withGuests)
            assertEquals(listOf(null, "Ana Rojas"), withGuests.rooms.map { it.guestName }, "the 101 has no stay in the hotel")
        }
    }

    @Test
    fun aDamageIsReportedOnAnyActiveRoomByNumber() = runTest {
        val choices = ObserveRoomsToReportUseCase(rooms, types)().first()

        assertEquals(listOf(101, 204, 305), choices.map { it.room.number })
        assertTrue(choices.all { it.guestName == null })
    }
}
