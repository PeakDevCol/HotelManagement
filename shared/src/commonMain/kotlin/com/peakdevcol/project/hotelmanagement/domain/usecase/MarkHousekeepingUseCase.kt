package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistTemplates
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.RoomError
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.housekeepingMarkOf
import com.peakdevcol.project.hotelmanagement.domain.model.markableAs
import com.peakdevcol.project.hotelmanagement.domain.model.pendingCleanings
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.HousekeepingRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.UserRepository
import kotlinx.coroutines.flow.first

/**
 * RF-HAB-03 with decision 9A of M15: the cleaning tasks change the housekeeping of the rooms, and
 * an administrator corrects a free room by hand, clean or back to be cleaned. It works without
 * connection (RNF-04): the rules only take it if the room is still free and as it was seen.
 * Item 1 of the review of 2026-12-21: left to be cleaned, the room gets its cleaning; marked
 * clean, its pending cleanings are cancelled, once the administrator confirms it.
 */
class MarkHousekeepingUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val housekeepingRepository: HousekeepingRepository,
    private val checklistTemplateRepository: ChecklistTemplateRepository,
) {
    /**
     * [room] is the room as the administrator saw it. Marking it clean fails with
     * [RoomError.PendingCleaning] while it has a pending cleaning, unless [cancelPendingCleaning].
     */
    suspend operator fun invoke(room: Room, housekeeping: Housekeeping, cancelPendingCleaning: Boolean = false): Result<Unit> {
        val userId = authRepository.currentUserId() ?: return Result.failure(RoomError.NoSession)
        if (userRepository.observeUser(userId).first()?.type != UserType.ADMIN) return Result.failure(RoomError.NotAllowed)
        if (room.markableAs != housekeeping) return Result.failure(RoomError.Changed)
        val openCleanings = housekeepingRepository.openCleanings(room.id).getOrElse { return Result.failure(it) }
        if (housekeeping == Housekeeping.CLEAN && !cancelPendingCleaning && openCleanings.pendingCleanings().isNotEmpty()) {
            return Result.failure(RoomError.PendingCleaning)
        }
        val templates = ChecklistTemplates(runCatching { checklistTemplateRepository.observeTemplates().first() }.getOrDefault(emptyMap()))
        return housekeepingRepository.mark(housekeepingMarkOf(room, housekeeping, userId, openCleanings, templates))
    }
}
