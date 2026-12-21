package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveCleaningSettingsUseCase
import com.peakdevcol.project.hotelmanagement.domain.model.BackupError
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.SettingsError
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.ExportBackupUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveHotelSettingsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveAttendanceRulesUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveMaintenanceTimesUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveOperationalDayStartUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeBackupRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.ui.settings.SettingsEffect
import com.peakdevcol.project.hotelmanagement.ui.settings.SettingsIntent
import com.peakdevcol.project.hotelmanagement.ui.settings.SettingsViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import com.peakdevcol.project.hotelmanagement.domain.usecase.SavePhotoSettingsUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class SettingsViewModelTest : MainDispatcherTest() {
    private val auth = FakeAuthRepository(userId = "admin")
    private val users = FakeUserRepository(employee("admin", "Juan Felipe", type = UserType.ADMIN))
    private val settings = FakeSettingsRepository()
    private var backups = FakeBackupRepository()

    private fun viewModel() = SettingsViewModel(
        ObserveHotelSettingsUseCase(settings, users),
        SaveOperationalDayStartUseCase(auth, settings),
        SaveAttendanceRulesUseCase(auth, settings),
        SaveMaintenanceTimesUseCase(auth, settings),
        SavePhotoSettingsUseCase(auth, settings),
        SaveCleaningSettingsUseCase(auth, settings),
        ExportBackupUseCase(backups),
    ).also { it.state.shown() }

    @Test
    fun showsTheCurrentStartOfTheOperationalDay() {
        val state = viewModel().state.value

        assertFalse(state.isLoading)
        assertEquals(6 * 60, state.dayStartMinutes)
    }

    @Test
    fun savesANewStartChosenOnTheClockAndShowsWhoChangedIt() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(SettingsIntent.PickDayStart)
        assertTrue(viewModel.state.value.isPickingDayStart)
        viewModel.onIntent(SettingsIntent.DayStartChosen(5 * 60 + 30))
        assertFalse(viewModel.state.value.isPickingDayStart)

        viewModel.onIntent(SettingsIntent.SaveOperationalDayStart)

        assertEquals(SettingsEffect.Saved, viewModel.effects.first())
        val detail = viewModel.state.value.detail!!
        assertEquals(330, detail.settings.operationalDayStartMinutes)
        assertEquals("Juan Felipe", detail.updatedByName)
        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun aClockThatIsDismissedKeepsTheStartOfBefore() {
        val viewModel = viewModel()
        viewModel.onIntent(SettingsIntent.PickDayStart)

        viewModel.onIntent(SettingsIntent.DismissDayStart)

        assertFalse(viewModel.state.value.isPickingDayStart)
        assertEquals(6 * 60, viewModel.state.value.dayStartMinutes)
    }

    @Test
    fun aChangeMadeOnAnotherDeviceDoesNotOverwriteWhatIsBeingChosen() {
        val viewModel = viewModel()
        viewModel.onIntent(SettingsIntent.DayStartChosen(9 * 60))

        settings.settings.value = HotelSettings(operationalDayStartMinutes = 240)

        assertEquals(9 * 60, viewModel.state.value.dayStartMinutes)
        assertEquals(240, viewModel.state.value.detail?.settings?.operationalDayStartMinutes)
    }

    @Test
    fun aRejectedChangeIsToldInAMessage() = runTest {
        settings.saveFailure = SettingsError.NotAllowed
        val viewModel = viewModel()

        viewModel.onIntent(SettingsIntent.SaveOperationalDayStart)

        assertEquals(SettingsEffect.SaveFailed(SettingsError.NotAllowed), viewModel.effects.first())
    }

    @Test
    fun exportsABackupAndShowsWhereItWasSaved() {
        val viewModel = viewModel()
        assertTrue(viewModel.state.value.backupAvailable)

        viewModel.onIntent(SettingsIntent.ExportBackup)

        val backup = viewModel.state.value.lastBackup!!
        assertEquals(42 to "/respaldos/respaldo-1.json", backup.documentCount to backup.filePath)
        assertFalse(viewModel.state.value.isExporting)
    }

    @Test
    fun aBackupFromADayChosenOnTheCalendarCanGoBackToAWholeOne() {
        val viewModel = viewModel()
        viewModel.onIntent(SettingsIntent.PickBackupDate)
        assertTrue(viewModel.state.value.isPickingBackupDate)

        viewModel.onIntent(SettingsIntent.BackupDateChosen(CalendarDate(2026, 11, 1).epochDay))
        viewModel.onIntent(SettingsIntent.ExportBackup)

        assertEquals(CalendarDate(2026, 11, 1), viewModel.state.value.backupSince)
        assertFalse(viewModel.state.value.isPickingBackupDate)
        // The day starts at midnight in Colombia, 5:00 UTC.
        assertEquals(listOf<Instant?>(Instant.parse("2026-11-01T05:00:00Z")), backups.exports)

        viewModel.onIntent(SettingsIntent.ClearBackupDate)
        assertNull(viewModel.state.value.backupSince)
    }

    @Test
    fun aFailedBackupIsToldInAMessage() = runTest {
        backups.failure = BackupError.Network
        val viewModel = viewModel()

        viewModel.onIntent(SettingsIntent.ExportBackup)

        assertEquals(SettingsEffect.BackupFailed(BackupError.Network), viewModel.effects.first())
        assertNull(viewModel.state.value.lastBackup)
    }

    @Test
    fun outsideTheDesktopTheBackupIsNotOffered() {
        backups = FakeBackupRepository(isAvailable = false)
        val viewModel = viewModel()

        viewModel.onIntent(SettingsIntent.ExportBackup)

        assertFalse(viewModel.state.value.backupAvailable)
        assertTrue(backups.exports.isEmpty())
    }

    @Test
    fun showsAndSavesTheAttendanceRules() = runTest {
        val viewModel = viewModel()
        assertEquals("10", viewModel.state.value.toleranceText)
        assertEquals("16", viewModel.state.value.maxOpenHoursText)

        viewModel.onIntent(SettingsIntent.ToleranceChange("15 min"))
        viewModel.onIntent(SettingsIntent.MaxOpenHoursChange("12"))
        viewModel.onIntent(SettingsIntent.SaveAttendanceRules)

        assertEquals(15, settings.settings.value.lateToleranceMinutes)
        assertEquals(12, settings.settings.value.maxOpenEntryHours)
        assertEquals(SettingsEffect.Saved, viewModel.effects.first())
    }

    @Test
    fun attendanceRulesOutOfRangeShowTheirError() {
        val viewModel = viewModel()

        viewModel.onIntent(SettingsIntent.MaxOpenHoursChange("30"))
        viewModel.onIntent(SettingsIntent.SaveAttendanceRules)

        assertTrue(viewModel.state.value.showAttendanceError)
        assertEquals(16, settings.settings.value.maxOpenEntryHours)
    }

    @Test
    fun theZoneAndTheComputersOpenInTheirOwnScreens() = runTest {
        val viewModel = viewModel()

        viewModel.onIntent(SettingsIntent.OpenHotelZone)
        assertEquals(SettingsEffect.NavigateToHotelZone, viewModel.effects.first())

        viewModel.onIntent(SettingsIntent.OpenDevices)
        assertEquals(SettingsEffect.NavigateToDevices, viewModel.effects.first())
    }

    @Test
    fun showsAndSavesTheTimesToStartAMaintenance() = runTest {
        val viewModel = viewModel()
        assertEquals("1" to "3", viewModel.state.value.urgentHoursText to viewModel.state.value.normalDaysText)

        viewModel.onIntent(SettingsIntent.UrgentHoursChange("2 h"))
        viewModel.onIntent(SettingsIntent.NormalDaysChange("5"))
        viewModel.onIntent(SettingsIntent.SaveMaintenanceTimes)

        assertEquals(2, settings.settings.value.maintenanceUrgentHours)
        assertEquals(5, settings.settings.value.maintenanceNormalDays)
        assertEquals(SettingsEffect.Saved, viewModel.effects.first())
    }

    @Test
    fun maintenanceTimesOutOfRangeShowTheirError() {
        val viewModel = viewModel()

        viewModel.onIntent(SettingsIntent.UrgentHoursChange("30"))
        viewModel.onIntent(SettingsIntent.SaveMaintenanceTimes)

        assertTrue(viewModel.state.value.showMaintenanceError)
        assertEquals(1, settings.settings.value.maintenanceUrgentHours)
        viewModel.onIntent(SettingsIntent.UrgentHoursChange("3"))
        assertFalse(viewModel.state.value.showMaintenanceError)
    }

    @Test
    fun showsAndSavesTheSizeAndTheDaysOfThePhotos() = runTest {
        val viewModel = viewModel()
        assertEquals("200" to "180", viewModel.state.value.photoKilobytesText to viewModel.state.value.photoDaysText)

        viewModel.onIntent(SettingsIntent.PhotoKilobytesChange("300 KB"))
        viewModel.onIntent(SettingsIntent.PhotoDaysChange("90"))
        viewModel.onIntent(SettingsIntent.SavePhotoSettings)

        assertEquals(300 to 90, settings.settings.value.maxPhotoKilobytes to settings.settings.value.photoRetentionDays)
        assertEquals(SettingsEffect.Saved, viewModel.effects.first())
    }

    @Test
    fun photoSettingsOutOfRangeShowTheirError() {
        val viewModel = viewModel()

        viewModel.onIntent(SettingsIntent.PhotoKilobytesChange("900"))
        viewModel.onIntent(SettingsIntent.SavePhotoSettings)

        assertTrue(viewModel.state.value.showPhotoError)
        assertEquals(200, settings.settings.value.maxPhotoKilobytes)
    }

    @Test
    fun showsAndSavesTheParametersOfTheCleaningAndOpensTheLists() = runTest {
        val viewModel = viewModel()
        assertEquals(listOf("3", "30", "2", "90"), viewModel.state.value.let { listOf(it.sheetNightsText, it.deepDaysText, it.doNotDisturbHoursText, it.lostItemDaysText) })

        viewModel.onIntent(SettingsIntent.DailyStayoverChange(false))
        viewModel.onIntent(SettingsIntent.SheetNightsChange("4 noches"))
        viewModel.onIntent(SettingsIntent.SaveCleaningSettings)

        assertEquals(SettingsEffect.Saved, viewModel.effects.first())
        assertEquals(false to 4, settings.settings.value.let { it.dailyStayover to it.sheetChangeEveryNights })
        viewModel.onIntent(SettingsIntent.OpenChecklists)
        assertEquals(SettingsEffect.NavigateToChecklists, viewModel.effects.first())
    }

    @Test
    fun cleaningParametersOutOfRangeShowTheirError() {
        val viewModel = viewModel()

        viewModel.onIntent(SettingsIntent.DeepDaysChange("5"))
        viewModel.onIntent(SettingsIntent.SaveCleaningSettings)

        assertTrue(viewModel.state.value.showCleaningError)
        assertEquals(30, settings.settings.value.deepCleaningEveryDays)
    }
}
