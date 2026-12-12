package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.AvailableRoom
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.takingPeople

/** RF-RES-03: the free rooms of the stay that take this many people. */
class FindAvailableRoomsUseCase(private val findFreeRooms: FindFreeRoomsUseCase) {
    /** The rooms by number. */
    suspend operator fun invoke(stay: Stay, adults: Int, children: Int, changing: Reservation? = null): Result<List<AvailableRoom>> =
        findFreeRooms(stay, changing).map { it.takingPeople(adults, children) }
}
