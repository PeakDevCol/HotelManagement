package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.CHECKLIST_TYPES
import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistTemplates
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_CHECKLIST_ITEMS
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_CHECKLIST_TEXT_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.SettingsError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The values of the cleaning an administrator writes (decision 10A of M15). Null when the field is not a number. */
data class CleaningSettingsDraft(
    val dailyStayover: Boolean,
    val sheetChangeEveryNights: Int?,
    val deepCleaningEveryDays: Int?,
    val doNotDisturbHours: Int?,
    val lostItemDays: Int?,
)

/** RF-EMP-06 with decision 10A of M15: an administrator changes the parameters of the cleaning, each within its range. */
class SaveCleaningSettingsUseCase(
    private val authRepository: AuthRepository,
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(draft: CleaningSettingsDraft): Result<Unit> {
        val sheets = draft.sheetChangeEveryNights?.takeIf { it in HotelSettings.SHEET_CHANGE_NIGHTS_RANGE }
        val deep = draft.deepCleaningEveryDays?.takeIf { it in HotelSettings.DEEP_CLEANING_DAYS_RANGE }
        val hours = draft.doNotDisturbHours?.takeIf { it in HotelSettings.DO_NOT_DISTURB_HOURS_RANGE }
        val lostItems = draft.lostItemDays?.takeIf { it in HotelSettings.LOST_ITEM_DAYS_RANGE }
        if (sheets == null || deep == null || hours == null || lostItems == null) return Result.failure(SettingsError.InvalidCleaningSettings)
        val administratorId = authRepository.currentUserId() ?: return Result.failure(SettingsError.NoSession)
        // The other parameters stay as they are: the document is written whole.
        val current = settingsRepository.observeSettings().first()
        val updated = current.copy(
            dailyStayover = draft.dailyStayover,
            sheetChangeEveryNights = sheets,
            deepCleaningEveryDays = deep,
            doNotDisturbHours = hours,
            lostItemDays = lostItems,
        )
        return settingsRepository.save(updated, updatedBy = administratorId)
    }
}

/** RF-LIM-04: the list of each kind of cleaning, the saved one or the basic one (decision 2A of the second PR of M15). */
class ObserveChecklistTemplatesUseCase(private val checklistTemplateRepository: ChecklistTemplateRepository) {
    operator fun invoke(): Flow<ChecklistTemplates> = checklistTemplateRepository.observeTemplates().map(::ChecklistTemplates)
}

/**
 * RF-LIM-04 with decision 1A of the second PR of M15: an administrator saves the list of a kind of
 * cleaning, each point with its text. It applies to the cleanings created from then on (5A).
 */
class SaveChecklistUseCase(
    private val authRepository: AuthRepository,
    private val checklistTemplateRepository: ChecklistTemplateRepository,
) {
    suspend operator fun invoke(type: TaskType, items: List<ChecklistItem>): Result<Unit> {
        if (type !in CHECKLIST_TYPES) return Result.failure(SettingsError.InvalidChecklist)
        val clean = items.map { it.copy(text = it.text.trim().take(MAX_CHECKLIST_TEXT_LENGTH)) }
        if (clean.size > MAX_CHECKLIST_ITEMS || clean.any { it.text.isEmpty() }) return Result.failure(SettingsError.InvalidChecklist)
        val administratorId = authRepository.currentUserId() ?: return Result.failure(SettingsError.NoSession)
        return checklistTemplateRepository.save(type, clean, updatedBy = administratorId)
    }
}
