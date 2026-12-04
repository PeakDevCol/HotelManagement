package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.SettingsError
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

/**
 * RF-EMP-06 with decision 6A of the second PR of M14: an administrator changes the hours an urgent
 * maintenance has to start and the days a normal one has.
 */
class SaveMaintenanceTimesUseCase(
    private val authRepository: AuthRepository,
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(urgentHours: Int?, normalDays: Int?): Result<Unit> {
        if (urgentHours == null || urgentHours !in HotelSettings.MAINTENANCE_URGENT_HOURS_RANGE ||
            normalDays == null || normalDays !in HotelSettings.MAINTENANCE_NORMAL_DAYS_RANGE
        ) {
            return Result.failure(SettingsError.InvalidMaintenanceTimes)
        }
        val administratorId = authRepository.currentUserId() ?: return Result.failure(SettingsError.NoSession)
        // The other parameters stay as they are: the document is written whole.
        val current = settingsRepository.observeSettings().first()
        return settingsRepository.save(
            current.copy(maintenanceUrgentHours = urgentHours, maintenanceNormalDays = normalDays),
            updatedBy = administratorId,
        )
    }
}
