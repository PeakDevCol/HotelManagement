package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.ScheduleError
import com.peakdevcol.project.hotelmanagement.domain.model.ShiftDraft
import com.peakdevcol.project.hotelmanagement.domain.model.newId
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ShiftRepository

/**
 * RF-ASI-01: an administrator creates a shift on one or several days at once, all saved or none,
 * or changes the one with [shiftId], which has one day. A shift that crosses another of the same
 * employee is saved anyway: the schedule warns about it.
 */
class SaveShiftUseCase(
    private val authRepository: AuthRepository,
    private val shiftRepository: ShiftRepository,
) {
    suspend operator fun invoke(shiftId: String?, drafts: List<ShiftDraft>): Result<Unit> {
        if (drafts.isEmpty()) return Result.failure(ScheduleError.MissingDay)
        require(shiftId == null || drafts.size == 1) { "A shift that is changed has one day" }
        val shifts = drafts.map { draft -> draft.toShift(id = shiftId ?: newId()).getOrElse { return Result.failure(it) } }
        val administratorId = authRepository.currentUserId() ?: return Result.failure(ScheduleError.NoSession)
        return shiftRepository.save(shifts, savedBy = administratorId)
    }
}
