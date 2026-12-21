package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.Guest
import com.peakdevcol.project.hotelmanagement.domain.repository.GuestRepository

/** RF-RES-01: before anything is typed, the last guests created, to choose one with a tap. */
class GetRecentGuestsUseCase(
    private val guestRepository: GuestRepository,
) {
    suspend operator fun invoke(): Result<List<Guest>> = guestRepository.recent(RECENT_LIMIT)

    companion object {
        const val RECENT_LIMIT = 10
    }
}
