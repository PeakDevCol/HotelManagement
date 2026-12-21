package com.peakdevcol.project.hotelmanagement.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.BackupError
import com.peakdevcol.project.hotelmanagement.domain.model.BackupSummary
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettingsDetail
import com.peakdevcol.project.hotelmanagement.domain.model.SettingsError
import com.peakdevcol.project.hotelmanagement.domain.usecase.CleaningSettingsDraft
import com.peakdevcol.project.hotelmanagement.domain.usecase.ExportBackupUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveHotelSettingsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveAttendanceRulesUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveCleaningSettingsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveMaintenanceTimesUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveOperationalDayStartUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SavePhotoSettingsUseCase
import com.peakdevcol.project.hotelmanagement.ui.ScreenListeners
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.operationalDateOf
import kotlin.time.Clock

data class SettingsState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val detail: HotelSettingsDetail? = null,
    /** The start of the operational day as it was chosen, in minutes after midnight. */
    val dayStartMinutes: Int? = null,
    val isPickingDayStart: Boolean = false,
    val showTimeError: Boolean = false,
    /** RF-ASI-06 and RF-ASI-08, as they are being typed. */
    val toleranceText: String = "",
    val maxOpenHoursText: String = "",
    val showAttendanceError: Boolean = false,
    /** Decision 6A of the second PR of M14, as they are being typed. */
    val urgentHoursText: String = "",
    val normalDaysText: String = "",
    val showMaintenanceError: Boolean = false,
    /** Decision 3A of the fourth PR of M14, as they are being typed. */
    val photoKilobytesText: String = "",
    val photoDaysText: String = "",
    val showPhotoError: Boolean = false,
    val isSavingPhotos: Boolean = false,
    /** Decision 10A of M15, as they are being typed. */
    val dailyStayover: Boolean = true,
    val sheetNightsText: String = "",
    val deepDaysText: String = "",
    val doNotDisturbHoursText: String = "",
    val lostItemDaysText: String = "",
    val showCleaningError: Boolean = false,
    val isSavingCleaning: Boolean = false,
    val isSaving: Boolean = false,
    val isSavingRules: Boolean = false,
    val isSavingMaintenance: Boolean = false,
    /** RF-EMP-07: only the desktop app writes backups. */
    val backupAvailable: Boolean = false,
    /** The first day of the backup, or none for a whole one. */
    val backupSince: CalendarDate? = null,
    /** Where the calendar of the backup opens. */
    val today: CalendarDate? = null,
    val isPickingBackupDate: Boolean = false,
    val showBackupDateError: Boolean = false,
    val isExporting: Boolean = false,
    val lastBackup: BackupSummary? = null,
) {
    val isWorking: Boolean get() = isSaving || isSavingRules || isSavingMaintenance || isSavingPhotos || isSavingCleaning || isExporting
}

sealed interface SettingsIntent {
    data object PickDayStart : SettingsIntent
    data class DayStartChosen(val minuteOfDay: Int) : SettingsIntent
    data object DismissDayStart : SettingsIntent
    data object SaveOperationalDayStart : SettingsIntent
    data class ToleranceChange(val text: String) : SettingsIntent
    data class MaxOpenHoursChange(val text: String) : SettingsIntent
    data object SaveAttendanceRules : SettingsIntent
    data class UrgentHoursChange(val text: String) : SettingsIntent
    data class NormalDaysChange(val text: String) : SettingsIntent
    data object SaveMaintenanceTimes : SettingsIntent
    data class PhotoKilobytesChange(val text: String) : SettingsIntent
    data class PhotoDaysChange(val text: String) : SettingsIntent
    data object SavePhotoSettings : SettingsIntent
    data class DailyStayoverChange(val enabled: Boolean) : SettingsIntent
    data class SheetNightsChange(val text: String) : SettingsIntent
    data class DeepDaysChange(val text: String) : SettingsIntent
    data class DoNotDisturbHoursChange(val text: String) : SettingsIntent
    data class LostItemDaysChange(val text: String) : SettingsIntent
    data object SaveCleaningSettings : SettingsIntent
    data object OpenChecklists : SettingsIntent
    data object PickBackupDate : SettingsIntent
    data class BackupDateChosen(val epochDay: Long) : SettingsIntent
    data object DismissBackupDate : SettingsIntent

    /** Back to a whole backup. */
    data object ClearBackupDate : SettingsIntent
    data object ExportBackup : SettingsIntent
    data object OpenHotelZone : SettingsIntent
    data object OpenDevices : SettingsIntent
}

sealed interface SettingsEffect {
    data object Saved : SettingsEffect
    data class SaveFailed(val error: SettingsError) : SettingsEffect
    data class BackupFailed(val error: BackupError) : SettingsEffect
    data object NavigateToHotelZone : SettingsEffect
    data object NavigateToDevices : SettingsEffect

    /** RF-LIM-04 with decision 1A of the second PR of M15. */
    data object NavigateToChecklists : SettingsEffect
}

class SettingsViewModel(
    observeHotelSettings: ObserveHotelSettingsUseCase,
    private val saveOperationalDayStart: SaveOperationalDayStartUseCase,
    private val saveAttendanceRules: SaveAttendanceRulesUseCase,
    private val saveMaintenanceTimes: SaveMaintenanceTimesUseCase,
    private val savePhotoSettings: SavePhotoSettingsUseCase,
    private val saveCleaningSettings: SaveCleaningSettingsUseCase,
    private val exportBackup: ExportBackupUseCase,
    clock: Clock = Clock.System,
) : ViewModel() {

    private val _state = MutableStateFlow(
        SettingsState(backupAvailable = exportBackup.isAvailable, today = operationalDateOf(clock.now(), dayStartMinutes = 0)),
    )
    val state: StateFlow<SettingsState> = _state.asStateFlow()
    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)

    private val _effects = Channel<SettingsEffect>(Channel.BUFFERED)
    val effects: Flow<SettingsEffect> = _effects.receiveAsFlow()

    init {
        listeners.listen("hotelSettings") {
            observeHotelSettings()
                .catch { _state.update { it.copy(isLoading = false, loadFailed = true) } }
                .collect { detail -> _state.update { it.showing(detail) } }
        }
    }

    fun onIntent(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.PickDayStart -> _state.update { it.copy(isPickingDayStart = true) }
            is SettingsIntent.DayStartChosen -> _state.update { it.copy(dayStartMinutes = intent.minuteOfDay, isPickingDayStart = false, showTimeError = false) }
            SettingsIntent.DismissDayStart -> _state.update { it.copy(isPickingDayStart = false) }
            SettingsIntent.SaveOperationalDayStart -> save()
            is SettingsIntent.ToleranceChange ->
                _state.update { it.copy(toleranceText = intent.text.filter(Char::isDigit).take(3), showAttendanceError = false) }
            is SettingsIntent.MaxOpenHoursChange ->
                _state.update { it.copy(maxOpenHoursText = intent.text.filter(Char::isDigit).take(2), showAttendanceError = false) }
            SettingsIntent.SaveAttendanceRules -> saveRules()
            is SettingsIntent.UrgentHoursChange -> _state.update { it.copy(urgentHoursText = intent.text.digits(), showMaintenanceError = false) }
            is SettingsIntent.NormalDaysChange -> _state.update { it.copy(normalDaysText = intent.text.digits(), showMaintenanceError = false) }
            SettingsIntent.SaveMaintenanceTimes -> saveTimes()
            is SettingsIntent.PhotoKilobytesChange -> _state.update { it.copy(photoKilobytesText = intent.text.filter(Char::isDigit).take(3), showPhotoError = false) }
            is SettingsIntent.PhotoDaysChange -> _state.update { it.copy(photoDaysText = intent.text.filter(Char::isDigit).take(3), showPhotoError = false) }
            SettingsIntent.SavePhotoSettings -> savePhotos()
            is SettingsIntent.DailyStayoverChange -> _state.update { it.copy(dailyStayover = intent.enabled, showCleaningError = false) }
            is SettingsIntent.SheetNightsChange -> _state.update { it.copy(sheetNightsText = intent.text.digits(), showCleaningError = false) }
            is SettingsIntent.DeepDaysChange -> _state.update { it.copy(deepDaysText = intent.text.filter(Char::isDigit).take(3), showCleaningError = false) }
            is SettingsIntent.DoNotDisturbHoursChange -> _state.update { it.copy(doNotDisturbHoursText = intent.text.digits(), showCleaningError = false) }
            is SettingsIntent.LostItemDaysChange -> _state.update { it.copy(lostItemDaysText = intent.text.filter(Char::isDigit).take(3), showCleaningError = false) }
            SettingsIntent.SaveCleaningSettings -> saveCleaning()
            SettingsIntent.OpenChecklists -> _effects.trySend(SettingsEffect.NavigateToChecklists)
            SettingsIntent.PickBackupDate -> _state.update { it.copy(isPickingBackupDate = true) }
            is SettingsIntent.BackupDateChosen ->
                _state.update { it.copy(backupSince = CalendarDate.fromEpochDay(intent.epochDay), isPickingBackupDate = false, showBackupDateError = false) }
            SettingsIntent.DismissBackupDate -> _state.update { it.copy(isPickingBackupDate = false) }
            SettingsIntent.ClearBackupDate -> _state.update { it.copy(backupSince = null, showBackupDateError = false) }
            SettingsIntent.ExportBackup -> export()
            SettingsIntent.OpenHotelZone -> _effects.trySend(SettingsEffect.NavigateToHotelZone)
            SettingsIntent.OpenDevices -> _effects.trySend(SettingsEffect.NavigateToDevices)
        }
    }

    // The fields are filled the first time only: a change from the server must not overwrite what is being typed.
    private fun SettingsState.showing(detail: HotelSettingsDetail): SettingsState {
        val start = detail.settings.operationalDayStartMinutes
        return if (this.detail == null) {
            copy(
                isLoading = false,
                detail = detail,
                dayStartMinutes = start,
                toleranceText = detail.settings.lateToleranceMinutes.toString(),
                maxOpenHoursText = detail.settings.maxOpenEntryHours.toString(),
                urgentHoursText = detail.settings.maintenanceUrgentHours.toString(),
                normalDaysText = detail.settings.maintenanceNormalDays.toString(),
                photoKilobytesText = detail.settings.maxPhotoKilobytes.toString(),
                photoDaysText = detail.settings.photoRetentionDays.toString(),
                dailyStayover = detail.settings.dailyStayover,
                sheetNightsText = detail.settings.sheetChangeEveryNights.toString(),
                deepDaysText = detail.settings.deepCleaningEveryDays.toString(),
                doNotDisturbHoursText = detail.settings.doNotDisturbHours.toString(),
                lostItemDaysText = detail.settings.lostItemDays.toString(),
            )
        } else {
            copy(detail = detail)
        }
    }

    private fun String.digits() = filter(Char::isDigit).take(2)

    private fun save() {
        val state = _state.value
        if (state.isWorking || state.detail == null) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val error = saveOperationalDayStart(state.dayStartMinutes?.div(MINUTES_PER_HOUR), state.dayStartMinutes?.rem(MINUTES_PER_HOUR))
                .exceptionOrNull()?.let { it as? SettingsError ?: SettingsError.Unknown }
            _state.update { it.copy(isSaving = false, showTimeError = error == SettingsError.InvalidTime) }
            when (error) {
                null -> _effects.send(SettingsEffect.Saved)
                SettingsError.InvalidTime -> Unit
                else -> _effects.send(SettingsEffect.SaveFailed(error))
            }
        }
    }

    private fun saveRules() {
        val state = _state.value
        if (state.isWorking || state.detail == null) return
        _state.update { it.copy(isSavingRules = true) }
        viewModelScope.launch {
            val error = saveAttendanceRules(state.toleranceText.toIntOrNull(), state.maxOpenHoursText.toIntOrNull())
                .exceptionOrNull()?.let { it as? SettingsError ?: SettingsError.Unknown }
            _state.update { it.copy(isSavingRules = false, showAttendanceError = error == SettingsError.InvalidAttendanceRules) }
            when (error) {
                null -> _effects.send(SettingsEffect.Saved)
                SettingsError.InvalidAttendanceRules -> Unit
                else -> _effects.send(SettingsEffect.SaveFailed(error))
            }
        }
    }

    private fun saveTimes() {
        val state = _state.value
        if (state.isWorking || state.detail == null) return
        _state.update { it.copy(isSavingMaintenance = true) }
        viewModelScope.launch {
            val error = saveMaintenanceTimes(state.urgentHoursText.toIntOrNull(), state.normalDaysText.toIntOrNull())
                .exceptionOrNull()?.let { it as? SettingsError ?: SettingsError.Unknown }
            _state.update { it.copy(isSavingMaintenance = false, showMaintenanceError = error == SettingsError.InvalidMaintenanceTimes) }
            when (error) {
                null -> _effects.send(SettingsEffect.Saved)
                SettingsError.InvalidMaintenanceTimes -> Unit
                else -> _effects.send(SettingsEffect.SaveFailed(error))
            }
        }
    }

    private fun savePhotos() {
        val state = _state.value
        if (state.isWorking || state.detail == null) return
        _state.update { it.copy(isSavingPhotos = true) }
        viewModelScope.launch {
            val error = savePhotoSettings(state.photoKilobytesText.toIntOrNull(), state.photoDaysText.toIntOrNull())
                .exceptionOrNull()?.let { it as? SettingsError ?: SettingsError.Unknown }
            _state.update { it.copy(isSavingPhotos = false, showPhotoError = error == SettingsError.InvalidPhotoSettings) }
            when (error) {
                null -> _effects.send(SettingsEffect.Saved)
                SettingsError.InvalidPhotoSettings -> Unit
                else -> _effects.send(SettingsEffect.SaveFailed(error))
            }
        }
    }

    private fun saveCleaning() {
        val state = _state.value
        if (state.isWorking || state.detail == null) return
        _state.update { it.copy(isSavingCleaning = true) }
        viewModelScope.launch {
            val draft = CleaningSettingsDraft(
                dailyStayover = state.dailyStayover,
                sheetChangeEveryNights = state.sheetNightsText.toIntOrNull(),
                deepCleaningEveryDays = state.deepDaysText.toIntOrNull(),
                doNotDisturbHours = state.doNotDisturbHoursText.toIntOrNull(),
                lostItemDays = state.lostItemDaysText.toIntOrNull(),
            )
            val error = saveCleaningSettings(draft).exceptionOrNull()?.let { it as? SettingsError ?: SettingsError.Unknown }
            _state.update { it.copy(isSavingCleaning = false, showCleaningError = error == SettingsError.InvalidCleaningSettings) }
            when (error) {
                null -> _effects.send(SettingsEffect.Saved)
                SettingsError.InvalidCleaningSettings -> Unit
                else -> _effects.send(SettingsEffect.SaveFailed(error))
            }
        }
    }

    private fun export() {
        val state = _state.value
        if (state.isWorking || !state.backupAvailable) return
        _state.update { it.copy(isExporting = true, lastBackup = null) }
        viewModelScope.launch {
            val result = exportBackup(state.backupSince?.isoText.orEmpty())
            val error = result.exceptionOrNull()?.let { it as? BackupError ?: BackupError.Unknown }
            _state.update {
                it.copy(isExporting = false, lastBackup = result.getOrNull(), showBackupDateError = error == BackupError.InvalidDate)
            }
            if (error != null && error != BackupError.InvalidDate) _effects.send(SettingsEffect.BackupFailed(error))
        }
    }

    private companion object {
        const val MINUTES_PER_HOUR = 60
    }
}
