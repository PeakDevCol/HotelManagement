package com.peakdevcol.project.hotelmanagement.ui.rooms

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.BoardRoom
import com.peakdevcol.project.hotelmanagement.domain.model.PendingCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.RoomError
import com.peakdevcol.project.hotelmanagement.domain.model.RoomNextStep
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekdayAndDay
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.room_capacity
import com.peakdevcol.project.hotelmanagement.resources.room_error_blank_name
import com.peakdevcol.project.hotelmanagement.resources.room_error_capacity
import com.peakdevcol.project.hotelmanagement.resources.room_error_changed
import com.peakdevcol.project.hotelmanagement.resources.room_error_duplicate_number
import com.peakdevcol.project.hotelmanagement.resources.room_error_duplicate_type
import com.peakdevcol.project.hotelmanagement.resources.room_error_floor
import com.peakdevcol.project.hotelmanagement.resources.room_error_missing_type
import com.peakdevcol.project.hotelmanagement.resources.room_error_no_session
import com.peakdevcol.project.hotelmanagement.resources.room_error_not_allowed
import com.peakdevcol.project.hotelmanagement.resources.room_error_not_found
import com.peakdevcol.project.hotelmanagement.resources.room_error_number
import com.peakdevcol.project.hotelmanagement.resources.room_error_rate
import com.peakdevcol.project.hotelmanagement.resources.room_error_unknown
import com.peakdevcol.project.hotelmanagement.resources.room_status_available
import com.peakdevcol.project.hotelmanagement.resources.room_status_cleaning
import com.peakdevcol.project.hotelmanagement.resources.room_status_dirty
import com.peakdevcol.project.hotelmanagement.resources.room_status_maintenance
import com.peakdevcol.project.hotelmanagement.resources.room_status_occupied
import com.peakdevcol.project.hotelmanagement.resources.rooms_blocked_open
import com.peakdevcol.project.hotelmanagement.resources.rooms_clean_pending_message
import com.peakdevcol.project.hotelmanagement.resources.rooms_filter_available
import com.peakdevcol.project.hotelmanagement.resources.rooms_filter_cleaning
import com.peakdevcol.project.hotelmanagement.resources.rooms_filter_dirty
import com.peakdevcol.project.hotelmanagement.resources.rooms_filter_maintenance
import com.peakdevcol.project.hotelmanagement.resources.rooms_filter_occupied
import com.peakdevcol.project.hotelmanagement.resources.rooms_free_from
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_arrival_missed
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_arrives_today
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_being_cleaned
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_free_tonight
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_leaves_on
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_leaves_today
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_leaves_today_owing
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_leaves_today_settled
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_leaves_tomorrow
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_should_have_left
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_urgent_damage
import com.peakdevcol.project.hotelmanagement.resources.rooms_type_missing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomDetailTone
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

fun RoomError.message(): StringResource = when (this) {
    RoomError.BlankName -> Res.string.room_error_blank_name
    RoomError.DuplicateTypeName -> Res.string.room_error_duplicate_type
    RoomError.InvalidCapacity -> Res.string.room_error_capacity
    RoomError.InvalidRate -> Res.string.room_error_rate
    RoomError.InvalidNumber -> Res.string.room_error_number
    RoomError.DuplicateNumber -> Res.string.room_error_duplicate_number
    RoomError.InvalidFloor -> Res.string.room_error_floor
    RoomError.MissingType -> Res.string.room_error_missing_type
    RoomError.Changed -> Res.string.room_error_changed
    RoomError.PendingCleaning -> Res.string.rooms_clean_pending_message
    RoomError.NotFound -> Res.string.room_error_not_found
    RoomError.NoSession -> Res.string.room_error_no_session
    RoomError.NotAllowed -> Res.string.room_error_not_allowed
    RoomError.Unknown -> Res.string.room_error_unknown
}

/** The name of a state in the filters of the board, in plural: "Disponibles". */
/** The state of one room, as its badge says it: "Por limpiar". */
fun RoomStatus.label(): StringResource = when (this) {
    RoomStatus.AVAILABLE -> Res.string.room_status_available
    RoomStatus.OCCUPIED -> Res.string.room_status_occupied
    RoomStatus.DIRTY -> Res.string.room_status_dirty
    RoomStatus.CLEANING -> Res.string.room_status_cleaning
    RoomStatus.MAINTENANCE -> Res.string.room_status_maintenance
}

fun RoomStatus.filterLabel(): StringResource = when (this) {
    RoomStatus.AVAILABLE -> Res.string.rooms_filter_available
    RoomStatus.OCCUPIED -> Res.string.rooms_filter_occupied
    RoomStatus.DIRTY -> Res.string.rooms_filter_dirty
    RoomStatus.CLEANING -> Res.string.rooms_filter_cleaning
    RoomStatus.MAINTENANCE -> Res.string.rooms_filter_maintenance
}

/** How many people sleep in a type: "2 personas". */
@Composable
fun capacityLabel(capacity: Int): String = pluralStringResource(Res.plurals.room_capacity, capacity, capacity)

@Composable
fun BoardRoom.typeName(): String = type?.name ?: stringResource(Res.string.rooms_type_missing)

/** RF-HAB-04: the last line of a room on the board, short enough for the narrowest tile. */
@Composable
fun RoomNextStep.label(): String = when (this) {
    is RoomNextStep.InMaintenance -> block.days.until?.let { stringResource(Res.string.rooms_free_from, formatWeekdayAndDay(it)) } ?: stringResource(Res.string.rooms_blocked_open)
    RoomNextStep.UrgentDamage -> stringResource(Res.string.rooms_next_urgent_damage)
    is RoomNextStep.LeavesToday -> when (due) {
        null -> stringResource(Res.string.rooms_next_leaves_today)
        0L -> stringResource(Res.string.rooms_next_leaves_today_settled)
        else -> stringResource(Res.string.rooms_next_leaves_today_owing, formatPesos(due))
    }
    is RoomNextStep.ShouldHaveLeft -> stringResource(Res.string.rooms_next_should_have_left, formatWeekdayAndDay(on))
    RoomNextStep.ArrivesToday -> stringResource(Res.string.rooms_next_arrives_today)
    RoomNextStep.ArrivalMissed -> stringResource(Res.string.rooms_next_arrival_missed)
    is RoomNextStep.BeingCleaned -> stringResource(Res.string.rooms_next_being_cleaned, by)
    RoomNextStep.LeavesTomorrow -> stringResource(Res.string.rooms_next_leaves_tomorrow)
    is RoomNextStep.LeavesOn -> stringResource(Res.string.rooms_next_leaves_on, formatWeekdayAndDay(day))
    RoomNextStep.FreeTonight -> stringResource(Res.string.rooms_next_free_tonight)
}

fun RoomNextStep.tone(): RoomDetailTone = when (this) {
    RoomNextStep.UrgentDamage -> RoomDetailTone.Danger
    is RoomNextStep.LeavesToday, is RoomNextStep.ShouldHaveLeft, RoomNextStep.ArrivesToday, RoomNextStep.ArrivalMissed -> RoomDetailTone.Today
    is RoomNextStep.InMaintenance, is RoomNextStep.BeingCleaned, RoomNextStep.LeavesTomorrow, is RoomNextStep.LeavesOn, RoomNextStep.FreeTonight -> RoomDetailTone.Quiet
}

/** RF-MAN-03: when the room is free again, with its month, or "Fuera de servicio · sin fecha de fin". */
@Composable
fun RoomBlock.freeAgainLabel(): String =
    days.until?.let { stringResource(Res.string.rooms_free_from, formatWeekday(it)) } ?: stringResource(Res.string.rooms_blocked_open)
