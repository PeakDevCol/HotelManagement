package com.peakdevcol.project.hotelmanagement.ui.maintenance

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenancePlan
import com.peakdevcol.project.hotelmanagement.domain.model.PlanBoard
import com.peakdevcol.project.hotelmanagement.domain.model.PlanError
import com.peakdevcol.project.hotelmanagement.domain.model.PlanScope
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.domain.model.nextDueDate
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.maintenance_tab_history
import com.peakdevcol.project.hotelmanagement.resources.maintenance_tab_plans
import com.peakdevcol.project.hotelmanagement.resources.maintenance_tab_reports
import com.peakdevcol.project.hotelmanagement.resources.plan_every_days
import com.peakdevcol.project.hotelmanagement.resources.plan_error_blank_title
import com.peakdevcol.project.hotelmanagement.resources.plan_error_every_days
import com.peakdevcol.project.hotelmanagement.resources.plan_error_no_rooms
import com.peakdevcol.project.hotelmanagement.resources.plan_error_start
import com.peakdevcol.project.hotelmanagement.resources.plan_error_unknown
import com.peakdevcol.project.hotelmanagement.resources.plan_inactive
import com.peakdevcol.project.hotelmanagement.resources.plan_next_due
import com.peakdevcol.project.hotelmanagement.resources.plan_room_count
import com.peakdevcol.project.hotelmanagement.resources.plan_scope_kind_all
import com.peakdevcol.project.hotelmanagement.resources.plan_scope_kind_rooms
import com.peakdevcol.project.hotelmanagement.resources.plan_scope_kind_type
import com.peakdevcol.project.hotelmanagement.resources.plan_scope_type
import com.peakdevcol.project.hotelmanagement.resources.task_preventive
import com.peakdevcol.project.hotelmanagement.ui.tasks.label
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

fun MaintenanceTab.title(): StringResource = when (this) {
    MaintenanceTab.PLANS -> Res.string.maintenance_tab_plans
    MaintenanceTab.HISTORY -> Res.string.maintenance_tab_history
    MaintenanceTab.REPORTS -> Res.string.maintenance_tab_reports
}

fun PlanScopeKind.label(): StringResource = when (this) {
    PlanScopeKind.ALL_ROOMS -> Res.string.plan_scope_kind_all
    PlanScopeKind.ROOM_TYPE -> Res.string.plan_scope_kind_type
    PlanScopeKind.SOME_ROOMS -> Res.string.plan_scope_kind_rooms
}

fun PlanError.message(): StringResource = when (this) {
    PlanError.BlankTitle -> Res.string.plan_error_blank_title
    PlanError.InvalidEveryDays -> Res.string.plan_error_every_days
    PlanError.NoRooms -> Res.string.plan_error_no_rooms
    PlanError.InvalidStart -> Res.string.plan_error_start
    PlanError.NoSession, PlanError.Unknown -> Res.string.plan_error_unknown
}

/** "Próxima: lun 7 dic · Cada 30 días · Tipo Doble, 12 habitaciones", or "Inactivo" first. */
@Composable
fun MaintenancePlan.summary(board: PlanBoard): String {
    val rooms = board.roomCount(this)
    val scopeText = when (scope) {
        is PlanScope.OfType -> listOf(
            stringResource(Res.string.plan_scope_type, board.roomTypes.firstOrNull { it.id == scope.roomTypeId }?.name.orEmpty()),
            pluralStringResource(Res.plurals.plan_room_count, rooms, rooms),
        ).joinToString(", ")
        else -> pluralStringResource(Res.plurals.plan_room_count, rooms, rooms)
    }
    val today = board.today
    val timing = when {
        !active -> stringResource(Res.string.plan_inactive)
        today != null -> stringResource(Res.string.plan_next_due, formatWeekday(nextDueDate(today)))
        else -> null
    }
    // When it is due first, so the phone, which cuts the line, still shows it.
    return listOfNotNull(timing, pluralStringResource(Res.plurals.plan_every_days, everyDays, everyDays), scopeText).joinToString(" · ")
}

/** What a task of the history is about: its category, "Preventivo" or its description. */
@Composable
fun RoomTask.historyTitle(): String = when {
    type == TaskType.PREVENTIVE -> stringResource(Res.string.task_preventive)
    category != null -> stringResource(category.label())
    else -> description
}
