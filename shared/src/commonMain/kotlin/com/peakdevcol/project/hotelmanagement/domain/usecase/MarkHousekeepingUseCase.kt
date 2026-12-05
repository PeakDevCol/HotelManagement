package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.RoomError
import com.peakdevcol.project.hotelmanagement.domain.model.markableAs
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.HousekeepingRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.UserRepository
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import kotlinx.coroutines.flow.first

/**
 * RF-HAB-03 with decision 9A of M15: the cleaning tasks change the housekeeping of the rooms, and
 * an administrator corrects a free room by hand, clean or back to be cleaned. It works without
 * connection (RNF-04): the rules only take it if the room is still free and as it was seen.
 */
class MarkHousekeepingUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val housekeepingRepository: HousekeepingRepository,
) {
    /** [room] is the room as the administrator saw it. */
    suspend operator fun invoke(room: Room, housekeeping: Housekeeping): Result<Unit> {
        val userId = authRepository.currentUserId() ?: return Result.failure(RoomError.NoSession)
        if (userRepository.observeUser(userId).first()?.type != UserType.ADMIN) return Result.failure(RoomError.NotAllowed)
        if (room.markableAs != housekeeping) return Result.failure(RoomError.Changed)
        return housekeepingRepository.mark(room.id, housekeeping, markedBy = userId)
    }
}
