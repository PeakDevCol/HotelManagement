package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.RoomChoice
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTypeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * RF-MAN-01 with the decision of 2026-12-12: a damage is reported on an active room chosen from a
 * list, not on a number typed by hand, by number.
 */
class ObserveRoomsToReportUseCase(
    private val roomRepository: RoomRepository,
    private val roomTypeRepository: RoomTypeRepository,
) {
    operator fun invoke(): Flow<List<RoomChoice>> =
        combine(roomRepository.observeRooms(), roomTypeRepository.observeRoomTypes()) { rooms, types ->
            val typesById = types.associateBy { it.id }
            rooms.filter { it.active }.sortedBy { it.number }.map { room -> RoomChoice(room = room, type = typesById[room.roomTypeId]) }
        }
}
