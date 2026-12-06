package com.peakdevcol.project.hotelmanagement.domain.model

import kotlin.time.Instant

const val MINUTES_PER_DAY = 24 * 60

/** RF-EMP-06: the values of the operation that an administrator can change. Each version adds its own. */
data class HotelSettings(
    /**
     * When the operational day starts, in minutes after midnight in Colombian time. Sales after
     * midnight belong to the day before until this time (P17).
     */
    val operationalDayStartMinutes: Int = DEFAULT_OPERATIONAL_DAY_START_MINUTES,
    /** RF-ASI-08: how many minutes after the start of a shift an entry still counts as on time. */
    val lateToleranceMinutes: Int = DEFAULT_LATE_TOLERANCE_MINUTES,
    /** RF-ASI-06: after how many hours an entry without exit is marked as a forgotten exit. */
    val maxOpenEntryHours: Int = DEFAULT_MAX_OPEN_ENTRY_HOURS,
    /** RF-ASI-10: where the hotel is. Null until an administrator sets it; until then, phones do not mark. */
    val hotelLatitude: Double? = null,
    val hotelLongitude: Double? = null,
    val zoneRadiusMeters: Int = DEFAULT_ZONE_RADIUS_METERS,
    val minAccuracyMeters: Int = DEFAULT_MIN_ACCURACY_METERS,
    /**
     * Section 6.13 with decision 6A of the second PR of M14: how long a maintenance task has to
     * start. Urgent ones in hours and normal ones in days; high ones the same operational day and
     * low ones without a deadline.
     */
    val maintenanceUrgentHours: Int = DEFAULT_MAINTENANCE_URGENT_HOURS,
    val maintenanceNormalDays: Int = DEFAULT_MAINTENANCE_NORMAL_DAYS,
    /** RF-TAR-07 with decision 3A of the fourth PR of M14: how big a photo can be, and how long it stays after its task closes. */
    val maxPhotoKilobytes: Int = DEFAULT_MAX_PHOTO_KILOBYTES,
    val photoRetentionDays: Int = DEFAULT_PHOTO_RETENTION_DAYS,
    /**
     * Section 6.13 for M15: whether occupied rooms get a stayover every day, every how many days a
     * room gets a deep cleaning, and after how many hours a room with "no molestar" shows again.
     */
    val dailyStayover: Boolean = true,
    val sheetChangeEveryNights: Int = DEFAULT_SHEET_CHANGE_EVERY_NIGHTS,
    val deepCleaningEveryDays: Int = DEFAULT_DEEP_CLEANING_EVERY_DAYS,
    val doNotDisturbHours: Int = DEFAULT_DO_NOT_DISTURB_HOURS,
    /** RF-LIM-07: the days a forgotten object is kept before it can be discarded. */
    val lostItemDays: Int = DEFAULT_LOST_ITEM_DAYS,
    /** Who made the last change and when. Both are null while nobody has changed the defaults. */
    val updatedBy: String? = null,
    val updatedAt: Instant? = null,
) {
    /** RF-ASI-10: the zone where a phone can mark, once the hotel has a location. */
    val zone: HotelZone?
        get() {
            val latitude = hotelLatitude ?: return null
            val longitude = hotelLongitude ?: return null
            return HotelZone(latitude, longitude, zoneRadiusMeters, minAccuracyMeters)
        }

    companion object {
        const val DEFAULT_OPERATIONAL_DAY_START_MINUTES = 6 * 60
        const val DEFAULT_LATE_TOLERANCE_MINUTES = 10
        const val DEFAULT_MAX_OPEN_ENTRY_HOURS = 16
        val LATE_TOLERANCE_RANGE = 0..120
        val MAX_OPEN_ENTRY_HOURS_RANGE = 1..24
        const val DEFAULT_ZONE_RADIUS_METERS = 150
        const val DEFAULT_MIN_ACCURACY_METERS = 100
        val ZONE_RADIUS_RANGE = 20..2_000
        val MIN_ACCURACY_RANGE = 10..500
        const val DEFAULT_MAINTENANCE_URGENT_HOURS = 1
        const val DEFAULT_MAINTENANCE_NORMAL_DAYS = 3
        val MAINTENANCE_URGENT_HOURS_RANGE = 1..24
        val MAINTENANCE_NORMAL_DAYS_RANGE = 1..30
        const val DEFAULT_MAX_PHOTO_KILOBYTES = 200
        const val DEFAULT_PHOTO_RETENTION_DAYS = 180
        val MAX_PHOTO_KILOBYTES_RANGE = 100..500
        val PHOTO_RETENTION_DAYS_RANGE = 30..365
        const val DEFAULT_DEEP_CLEANING_EVERY_DAYS = 30
        const val DEFAULT_DO_NOT_DISTURB_HOURS = 2
        const val DEFAULT_SHEET_CHANGE_EVERY_NIGHTS = 3
        const val DEFAULT_LOST_ITEM_DAYS = 90

        // Decision 10A of M15.
        val SHEET_CHANGE_NIGHTS_RANGE = 1..14
        val DEEP_CLEANING_DAYS_RANGE = 7..180
        val DO_NOT_DISTURB_HOURS_RANGE = 1..12
        val LOST_ITEM_DAYS_RANGE = 30..365
    }
}

/** The settings with the name of who changed them last, when their profile can be read. */
data class HotelSettingsDetail(
    val settings: HotelSettings,
    val updatedByName: String?,
)

sealed class SettingsError(message: String) : Exception(message) {
    data object InvalidTime : SettingsError("The time is not a valid time of the day")
    data object InvalidAttendanceRules : SettingsError("The tolerance or the hours are out of range")
    data object InvalidZone : SettingsError("The location, radius or accuracy are out of range")
    data object InvalidPhotoSettings : SettingsError("The size or the days of the photos are out of range")
    data object InvalidMaintenanceTimes : SettingsError("The hours or the days to start a maintenance are out of range")
    data object InvalidCleaningSettings : SettingsError("The nights, days or hours of the cleaning are out of range")
    data object InvalidChecklist : SettingsError("Each point needs a text, and a list has at most $MAX_CHECKLIST_ITEMS")
    data object NoSession : SettingsError("There is no logged-in employee")
    data object NotAllowed : SettingsError("Only an administrator changes the settings")
    data object Network : SettingsError("The server could not be reached")
    data object Unknown : SettingsError("Unknown error")
}

/** RF-EMP-07: the result of a manual backup. */
data class BackupSummary(
    val filePath: String,
    val documentCount: Int,
)

sealed class BackupError(message: String) : Exception(message) {
    data object NotAvailable : BackupError("Backups are made from the desktop app")
    data object InvalidDate : BackupError("The date is not a valid date")
    data object NotAllowed : BackupError("Only an administrator makes backups")
    data object Network : BackupError("The server could not be reached")
    data object CannotWriteFile : BackupError("The backup file could not be written")
    data object Unknown : BackupError("Unknown error")
}
