package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import kotlinx.coroutines.flow.Flow

/** Every room of the hotel, active or not, and its changes: RF-TAR-08 chooses one to see its history. */
class ObserveRoomsUseCase(private val roomRepository: RoomRepository) {
    operator fun invoke(): Flow<List<Room>> = roomRepository.observeRooms()
}
