package com.peakdevcol.project.hotelmanagement.data.firebase.dto

import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import dev.gitlive.firebase.firestore.BaseTimestamp
import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** The parameters stored at `Settings/hotel` (RF-EMP-06). Each phase adds its own, with a default. */
@Serializable
internal data class SettingsDto(
    val operationalDayStartMinutes: Int = HotelSettings.DEFAULT_OPERATIONAL_DAY_START_MINUTES,
    val lateToleranceMinutes: Int = HotelSettings.DEFAULT_LATE_TOLERANCE_MINUTES,
    val maxOpenEntryHours: Int = HotelSettings.DEFAULT_MAX_OPEN_ENTRY_HOURS,
    val hotelLatitude: Double? = null,
    val hotelLongitude: Double? = null,
    val zoneRadiusMeters: Int = HotelSettings.DEFAULT_ZONE_RADIUS_METERS,
    val minAccuracyMeters: Int = HotelSettings.DEFAULT_MIN_ACCURACY_METERS,
    val maintenanceUrgentHours: Int = HotelSettings.DEFAULT_MAINTENANCE_URGENT_HOURS,
    val maintenanceNormalDays: Int = HotelSettings.DEFAULT_MAINTENANCE_NORMAL_DAYS,
    val maxPhotoKilobytes: Int = HotelSettings.DEFAULT_MAX_PHOTO_KILOBYTES,
    val photoRetentionDays: Int = HotelSettings.DEFAULT_PHOTO_RETENTION_DAYS,
    val dailyStayover: Boolean = true,
    val sheetChangeEveryNights: Int = HotelSettings.DEFAULT_SHEET_CHANGE_EVERY_NIGHTS,
    val deepCleaningEveryDays: Int = HotelSettings.DEFAULT_DEEP_CLEANING_EVERY_DAYS,
    val doNotDisturbHours: Int = HotelSettings.DEFAULT_DO_NOT_DISTURB_HOURS,
    val lostItemDays: Int = HotelSettings.DEFAULT_LOST_ITEM_DAYS,
    val updatedBy: String? = null,
    val updatedAt: BaseTimestamp? = null,
)

internal fun SettingsDto.toSettings() = HotelSettings(
    operationalDayStartMinutes = operationalDayStartMinutes,
    lateToleranceMinutes = lateToleranceMinutes,
    maxOpenEntryHours = maxOpenEntryHours,
    hotelLatitude = hotelLatitude,
    hotelLongitude = hotelLongitude,
    zoneRadiusMeters = zoneRadiusMeters,
    minAccuracyMeters = minAccuracyMeters,
    maintenanceUrgentHours = maintenanceUrgentHours,
    maintenanceNormalDays = maintenanceNormalDays,
    maxPhotoKilobytes = maxPhotoKilobytes,
    photoRetentionDays = photoRetentionDays,
    dailyStayover = dailyStayover,
    sheetChangeEveryNights = sheetChangeEveryNights,
    deepCleaningEveryDays = deepCleaningEveryDays,
    doNotDisturbHours = doNotDisturbHours,
    lostItemDays = lostItemDays,
    updatedBy = updatedBy,
    updatedAt = (updatedAt as? Timestamp)?.let { Instant.fromEpochSeconds(it.seconds, it.nanoseconds) },
)

internal fun HotelSettings.toDto(updatedBy: String) = SettingsDto(
    operationalDayStartMinutes = operationalDayStartMinutes,
    lateToleranceMinutes = lateToleranceMinutes,
    maxOpenEntryHours = maxOpenEntryHours,
    hotelLatitude = hotelLatitude,
    hotelLongitude = hotelLongitude,
    zoneRadiusMeters = zoneRadiusMeters,
    minAccuracyMeters = minAccuracyMeters,
    maintenanceUrgentHours = maintenanceUrgentHours,
    maintenanceNormalDays = maintenanceNormalDays,
    maxPhotoKilobytes = maxPhotoKilobytes,
    photoRetentionDays = photoRetentionDays,
    dailyStayover = dailyStayover,
    sheetChangeEveryNights = sheetChangeEveryNights,
    deepCleaningEveryDays = deepCleaningEveryDays,
    doNotDisturbHours = doNotDisturbHours,
    lostItemDays = lostItemDays,
    updatedBy = updatedBy,
    updatedAt = Timestamp.ServerTimestamp,
)
