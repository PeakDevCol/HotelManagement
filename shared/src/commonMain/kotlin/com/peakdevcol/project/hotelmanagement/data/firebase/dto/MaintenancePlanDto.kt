package com.peakdevcol.project.hotelmanagement.data.firebase.dto

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenancePlan
import com.peakdevcol.project.hotelmanagement.domain.model.PlanScope
import dev.gitlive.firebase.firestore.BaseTimestamp
import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable

/**
 * What an administrator writes of a plan at `MaintenancePlans/{id}` (RF-MAN-06). It leaves out
 * `createdThrough`, which only the creation of its tasks moves.
 */
@Serializable
internal data class SavedPlanDto(
    val title: String,
    val scope: String,
    val roomTypeId: String?,
    val roomIds: List<String>,
    val everyDays: Int,
    val startDate: String,
    val active: Boolean,
    val updatedBy: String,
    val updatedAt: BaseTimestamp,
)

@Serializable
internal data class MaintenancePlanDto(
    val title: String = "",
    val scope: String = "",
    val roomTypeId: String? = null,
    val roomIds: List<String> = emptyList(),
    val everyDays: Int = 0,
    val startDate: String = "",
    val active: Boolean = false,
    val createdThrough: String? = null,
    val updatedBy: String? = null,
    val updatedAt: BaseTimestamp? = null,
)

internal fun MaintenancePlan.toSavedDto(updatedBy: String) = SavedPlanDto(
    title = title,
    scope = scope.code(),
    roomTypeId = (scope as? PlanScope.OfType)?.roomTypeId,
    roomIds = (scope as? PlanScope.SomeRooms)?.roomIds?.sorted().orEmpty(),
    everyDays = everyDays,
    startDate = startDate.isoText,
    active = active,
    updatedBy = updatedBy,
    updatedAt = Timestamp.ServerTimestamp,
)

/** Null when it cannot be read, so no task is ever created from a plan the app does not understand. */
internal fun MaintenancePlanDto.toPlan(id: String): MaintenancePlan? {
    val planScope = when (scope) {
        ALL_ROOMS -> PlanScope.AllRooms
        ROOM_TYPE -> PlanScope.OfType(roomTypeId ?: return null)
        SOME_ROOMS -> PlanScope.SomeRooms(roomIds.toSet())
        else -> return null
    }
    if (everyDays <= 0) return null
    return MaintenancePlan(
        id = id,
        title = title,
        scope = planScope,
        everyDays = everyDays,
        startDate = CalendarDate.parse(startDate) ?: return null,
        active = active,
        createdThrough = createdThrough?.let(CalendarDate::parse),
        updatedBy = updatedBy,
        updatedAt = (updatedAt as? Timestamp)?.toInstant(),
    )
}

internal fun PlanScope.code(): String = when (this) {
    PlanScope.AllRooms -> ALL_ROOMS
    is PlanScope.OfType -> ROOM_TYPE
    is PlanScope.SomeRooms -> SOME_ROOMS
}

private const val ALL_ROOMS = "all"
private const val ROOM_TYPE = "type"
private const val SOME_ROOMS = "rooms"
