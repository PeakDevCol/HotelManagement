package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.repository.EmployeeDirectoryRepository
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettingsDetail
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** RF-EMP-06: the settings of the hotel, with who changed them last. */
class ObserveHotelSettingsUseCase(
    private val settingsRepository: SettingsRepository,
    private val employeeDirectoryRepository: EmployeeDirectoryRepository,
) {
    operator fun invoke(): Flow<HotelSettingsDetail> =
        combine(settingsRepository.observeSettings(), employeeDirectoryRepository.observeDirectory()) { settings, employees ->
            HotelSettingsDetail(
                settings = settings,
                updatedByName = employees.firstOrNull { it.id == settings.updatedBy }?.fullName,
            )
        }
}
