package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.OrderRooms
import com.peakdevcol.project.hotelmanagement.domain.model.RoomChoice
import com.peakdevcol.project.hotelmanagement.domain.model.isReceptionOrAdmin
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ReservationRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTypeRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

/**
 * RF-ORD-03 with the decision of 2026-12-12: an order goes to a room that is occupied, chosen from
 * a list, so a mistyped number never leaves it out of the check-out (P16). Reception and the
 * administrators also get the guest of each room (RNF-14): the rules let only them read the stays.
 */
class ObserveOrderRoomsUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val roomRepository: RoomRepository,
    private val roomTypeRepository: RoomTypeRepository,
    private val reservationRepository: ReservationRepository,
) {
    operator fun invoke(): Flow<OrderRooms> = flow {
        val user = authRepository.currentUserId()?.let { userRepository.observeUser(it).first() }
        val withGuests = user?.isReceptionOrAdmin == true
        val stays = if (withGuests) reservationRepository.observeCheckedIn() else flowOf(emptyList())
        emitAll(
            combine(roomRepository.observeOccupiedRooms(), roomTypeRepository.observeRoomTypes(), stays) { rooms, types, checkedIn ->
                val typesById = types.associateBy { it.id }
                val guests = checkedIn.associate { it.roomId to it.guestName }
                val choices = rooms
                    .filter { it.active }
                    .sortedBy { it.number }
                    .map { room -> RoomChoice(room = room, type = typesById[room.roomTypeId], guestName = guests[room.id]) }
                OrderRooms(rooms = choices, withGuests = withGuests)
            },
        )
    }
}
