package com.peakdevcol.project.hotelmanagement.ui.tasks

import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.DrawableResource
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskRowTone
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.usecase.RankedAssignee
import com.peakdevcol.project.hotelmanagement.resources.order_pending_to_send
import com.peakdevcol.project.hotelmanagement.resources.task_assign_on_shift
import com.peakdevcol.project.hotelmanagement.resources.task_load_pending
import com.peakdevcol.project.hotelmanagement.resources.task_load_in_progress
import com.peakdevcol.project.hotelmanagement.resources.task_load_none
import com.peakdevcol.project.hotelmanagement.resources.task_block_pending
import com.peakdevcol.project.hotelmanagement.resources.task_arrival_today
import com.peakdevcol.project.hotelmanagement.resources.task_late
import com.peakdevcol.project.hotelmanagement.resources.task_row_departure
import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEventType
import com.peakdevcol.project.hotelmanagement.domain.model.TaskGroup
import com.peakdevcol.project.hotelmanagement.domain.model.TaskHistoryEntry
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.task_error_checklist
import com.peakdevcol.project.hotelmanagement.resources.task_event_prioritized
import com.peakdevcol.project.hotelmanagement.resources.task_event_not_done
import com.peakdevcol.project.hotelmanagement.resources.task_origin_from_day
import com.peakdevcol.project.hotelmanagement.resources.task_origin_touch_up
import com.peakdevcol.project.hotelmanagement.resources.task_origin_departure
import com.peakdevcol.project.hotelmanagement.resources.task_done_prioritize
import com.peakdevcol.project.hotelmanagement.resources.task_done_not_done
import com.peakdevcol.project.hotelmanagement.resources.task_not_done_guest_left
import com.peakdevcol.project.hotelmanagement.resources.task_not_done_refused
import com.peakdevcol.project.hotelmanagement.resources.task_not_done_dnd
import com.peakdevcol.project.hotelmanagement.resources.task_kind_cleaning
import com.peakdevcol.project.hotelmanagement.resources.task_kind_maintenance
import com.peakdevcol.project.hotelmanagement.resources.task_type_stayover
import com.peakdevcol.project.hotelmanagement.resources.task_type_touch_up
import com.peakdevcol.project.hotelmanagement.resources.task_type_deep
import com.peakdevcol.project.hotelmanagement.resources.task_type_departure
import com.peakdevcol.project.hotelmanagement.resources.task_type_corrective
import com.peakdevcol.project.hotelmanagement.resources.task_group_retry
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.NotDoneReason
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.resources.task_preventive
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.resources.task_done_photo
import com.peakdevcol.project.hotelmanagement.resources.task_event_photo
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.domain.model.formatDayRange
import com.peakdevcol.project.hotelmanagement.domain.model.TakenNight
import com.peakdevcol.project.hotelmanagement.resources.task_taken_night_reserved
import com.peakdevcol.project.hotelmanagement.resources.task_taken_night_guest
import com.peakdevcol.project.hotelmanagement.resources.task_taken_night_block
import com.peakdevcol.project.hotelmanagement.resources.task_event_block_requested
import com.peakdevcol.project.hotelmanagement.resources.task_event_unblocked
import com.peakdevcol.project.hotelmanagement.resources.task_event_block_extended
import com.peakdevcol.project.hotelmanagement.resources.task_event_blocked
import com.peakdevcol.project.hotelmanagement.resources.task_done_unblock
import com.peakdevcol.project.hotelmanagement.resources.task_done_extend_block
import com.peakdevcol.project.hotelmanagement.resources.task_done_block
import com.peakdevcol.project.hotelmanagement.resources.task_error_nights_taken
import com.peakdevcol.project.hotelmanagement.resources.task_error_block_dates
import com.peakdevcol.project.hotelmanagement.resources.damage_category_air_conditioning
import com.peakdevcol.project.hotelmanagement.resources.damage_category_electricity
import com.peakdevcol.project.hotelmanagement.resources.damage_category_furniture
import com.peakdevcol.project.hotelmanagement.resources.damage_category_locksmith
import com.peakdevcol.project.hotelmanagement.resources.damage_category_other
import com.peakdevcol.project.hotelmanagement.resources.damage_category_plumbing
import com.peakdevcol.project.hotelmanagement.resources.damage_category_tv_internet
import com.peakdevcol.project.hotelmanagement.resources.destination_room_number
import com.peakdevcol.project.hotelmanagement.resources.task_done_cancel
import com.peakdevcol.project.hotelmanagement.resources.task_done_finish
import com.peakdevcol.project.hotelmanagement.resources.task_done_return
import com.peakdevcol.project.hotelmanagement.resources.task_done_start
import com.peakdevcol.project.hotelmanagement.resources.task_done_take
import com.peakdevcol.project.hotelmanagement.resources.task_error_blank_description
import com.peakdevcol.project.hotelmanagement.resources.task_error_blank_note
import com.peakdevcol.project.hotelmanagement.resources.task_error_blank_reason
import com.peakdevcol.project.hotelmanagement.resources.task_error_blank_work
import com.peakdevcol.project.hotelmanagement.resources.task_error_changed
import com.peakdevcol.project.hotelmanagement.resources.task_error_minutes
import com.peakdevcol.project.hotelmanagement.resources.task_error_missing_category
import com.peakdevcol.project.hotelmanagement.resources.task_error_missing_room
import com.peakdevcol.project.hotelmanagement.resources.task_error_no_connection
import com.peakdevcol.project.hotelmanagement.resources.task_error_no_session
import com.peakdevcol.project.hotelmanagement.resources.task_error_not_allowed
import com.peakdevcol.project.hotelmanagement.resources.task_error_unknown
import com.peakdevcol.project.hotelmanagement.resources.task_event_cancelled
import com.peakdevcol.project.hotelmanagement.resources.task_event_finished
import com.peakdevcol.project.hotelmanagement.resources.task_event_returned
import com.peakdevcol.project.hotelmanagement.resources.task_event_started
import com.peakdevcol.project.hotelmanagement.resources.task_event_taken
import com.peakdevcol.project.hotelmanagement.resources.task_group_mine
import com.peakdevcol.project.hotelmanagement.resources.task_group_others
import com.peakdevcol.project.hotelmanagement.resources.task_group_unassigned
import com.peakdevcol.project.hotelmanagement.resources.task_priority_high
import com.peakdevcol.project.hotelmanagement.resources.task_priority_low
import com.peakdevcol.project.hotelmanagement.resources.task_priority_normal
import com.peakdevcol.project.hotelmanagement.resources.task_priority_urgent
import com.peakdevcol.project.hotelmanagement.resources.task_room_unknown
import com.peakdevcol.project.hotelmanagement.resources.task_event_unassigned
import com.peakdevcol.project.hotelmanagement.resources.task_event_assigned
import com.peakdevcol.project.hotelmanagement.resources.task_event_assigned_provider
import com.peakdevcol.project.hotelmanagement.resources.task_provider_meta
import com.peakdevcol.project.hotelmanagement.resources.task_error_provider_phone
import com.peakdevcol.project.hotelmanagement.resources.task_error_blank_provider
import com.peakdevcol.project.hotelmanagement.resources.task_error_invalid_assignee
import com.peakdevcol.project.hotelmanagement.resources.task_done_assign
import com.peakdevcol.project.hotelmanagement.ui.currentorders.elapsedLabel
import com.peakdevcol.project.hotelmanagement.ui.currentorders.employeeNameOrUnknown
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.peakdevcol.project.hotelmanagement.resources.task_origin_by_hand
import com.peakdevcol.project.hotelmanagement.domain.model.isMarkedByHand
import com.peakdevcol.project.hotelmanagement.domain.model.BlockDays
import com.peakdevcol.project.hotelmanagement.resources.task_block_days_open

fun DamageCategory.label(): StringResource = when (this) {
    DamageCategory.ELECTRICITY -> Res.string.damage_category_electricity
    DamageCategory.PLUMBING -> Res.string.damage_category_plumbing
    DamageCategory.AIR_CONDITIONING -> Res.string.damage_category_air_conditioning
    DamageCategory.TV_OR_INTERNET -> Res.string.damage_category_tv_internet
    DamageCategory.LOCKSMITH -> Res.string.damage_category_locksmith
    DamageCategory.FURNITURE -> Res.string.damage_category_furniture
    DamageCategory.OTHER -> Res.string.damage_category_other
}

fun TaskPriority.label(): StringResource = when (this) {
    TaskPriority.URGENT -> Res.string.task_priority_urgent
    TaskPriority.HIGH -> Res.string.task_priority_high
    TaskPriority.NORMAL -> Res.string.task_priority_normal
    TaskPriority.LOW -> Res.string.task_priority_low
}

fun TaskGroup.title(): StringResource = when (this) {
    TaskGroup.MINE -> Res.string.task_group_mine
    TaskGroup.UNASSIGNED -> Res.string.task_group_unassigned
    TaskGroup.OTHERS -> Res.string.task_group_others
    TaskGroup.RETRY -> Res.string.task_group_retry
}

/** The name of each kind of cleaning (RF-LIM-01), and of each kind of maintenance. */
fun TaskType.label(): StringResource = when (this) {
    TaskType.CORRECTIVE -> Res.string.task_type_corrective
    TaskType.PREVENTIVE -> Res.string.task_preventive
    TaskType.DEPARTURE -> Res.string.task_type_departure
    TaskType.DEEP -> Res.string.task_type_deep
    TaskType.TOUCH_UP -> Res.string.task_type_touch_up
    TaskType.STAYOVER -> Res.string.task_type_stayover
}

fun TaskKind.label(): StringResource = when (this) {
    TaskKind.MAINTENANCE -> Res.string.task_kind_maintenance
    TaskKind.CLEANING -> Res.string.task_kind_cleaning
}

fun NotDoneReason.label(): StringResource = when (this) {
    NotDoneReason.DO_NOT_DISTURB -> Res.string.task_not_done_dnd
    NotDoneReason.REFUSED -> Res.string.task_not_done_refused
    NotDoneReason.GUEST_LEFT -> Res.string.task_not_done_guest_left
}

fun TaskError.message(): StringResource = when (this) {
    TaskError.MissingRoom -> Res.string.task_error_missing_room
    TaskError.MissingCategory -> Res.string.task_error_missing_category
    TaskError.BlankDescription -> Res.string.task_error_blank_description
    TaskError.BlankNote -> Res.string.task_error_blank_note
    TaskError.BlankWork -> Res.string.task_error_blank_work
    TaskError.InvalidMinutes -> Res.string.task_error_minutes
    TaskError.BlankReason -> Res.string.task_error_blank_reason
    TaskError.InvalidAssignee -> Res.string.task_error_invalid_assignee
    TaskError.BlankProviderName -> Res.string.task_error_blank_provider
    TaskError.InvalidProviderPhone -> Res.string.task_error_provider_phone
    TaskError.InvalidBlockDates -> Res.string.task_error_block_dates
    TaskError.ChecklistIncomplete -> Res.string.task_error_checklist
    is TaskError.NightsTaken -> Res.string.task_error_nights_taken
    TaskError.Changed -> Res.string.task_error_changed
    TaskError.NoConnection -> Res.string.task_error_no_connection
    TaskError.NotAllowed -> Res.string.task_error_not_allowed
    TaskError.NoSession -> Res.string.task_error_no_session
    TaskError.Unknown -> Res.string.task_error_unknown
}

/** What the app says once a change is made: "Tomaste la tarea de la habitación 305". */
fun TaskAction.doneMessage(): StringResource = when (this) {
    TaskAction.TAKE -> Res.string.task_done_take
    TaskAction.START -> Res.string.task_done_start
    TaskAction.FINISH -> Res.string.task_done_finish
    TaskAction.RETURN -> Res.string.task_done_return
    TaskAction.CANCEL -> Res.string.task_done_cancel
    TaskAction.ASSIGN -> Res.string.task_done_assign
    TaskAction.BLOCK -> Res.string.task_done_block
    TaskAction.EXTEND_BLOCK -> Res.string.task_done_extend_block
    TaskAction.UNBLOCK -> Res.string.task_done_unblock
    TaskAction.ATTACH_PHOTO -> Res.string.task_done_photo
    TaskAction.NOT_DONE -> Res.string.task_done_not_done
    TaskAction.PRIORITIZE -> Res.string.task_done_prioritize
}

/** "Habitación 305". */
@Composable
fun TaskListing.roomLabel(): String = roomLabel(roomNumber)

@Composable
fun roomLabel(roomNumber: Int?): String =
    roomNumber?.let { stringResource(Res.string.destination_room_number, it) } ?: stringResource(Res.string.task_room_unknown)

/** What the task is about: the kind of cleaning, "Preventivo" for a plan (RF-MAN-06), its category, or the description. */
@Composable
fun TaskListing.title(): String = when {
    task.kind == TaskKind.CLEANING || task.type == TaskType.PREVENTIVE -> stringResource(task.type.label())
    task.category != null -> stringResource(task.category.label())
    else -> task.description
}

/**
 * The line under the title: the description of a damage, or where a cleaning comes from, as
 * "Repaso de ayer" when it stayed open from the day before (decision 2A of the first PR of M15).
 */
@Composable
fun TaskListing.summary(today: CalendarDate?): String {
    val dueDate = task.dueDate
    return when {
        task.kind != TaskKind.CLEANING -> task.description
        task.isWaitingToRetry -> stringResource(Res.string.task_not_done_dnd)
        task.isMarkedByHand -> stringResource(Res.string.task_origin_by_hand)
        task.type == TaskType.DEPARTURE -> stringResource(Res.string.task_origin_departure)
        task.type == TaskType.TOUCH_UP -> stringResource(Res.string.task_origin_touch_up)
        dueDate != null && today != null && dueDate < today -> stringResource(Res.string.task_origin_from_day, formatWeekday(dueDate))
        else -> ""
    }
}

/** "304 · Aire acondicionado", as the list names it. Who sees every kind of task needs to know a departure is a cleaning. */
@Composable
fun TaskListing.rowTitle(viewerSeesEveryTask: Boolean): String {
    val what = when {
        viewerSeesEveryTask && task.type == TaskType.DEPARTURE -> stringResource(Res.string.task_row_departure)
        // "Otro" says nothing about the damage.
        task.category == DamageCategory.OTHER && task.description.isNotBlank() -> task.description
        else -> title()
    }
    return "${roomNumber ?: stringResource(Res.string.task_room_unknown)} · $what"
}

/**
 * The second line of the list: what makes the task stand out, who has it and how long ago it was
 * reported, as "Urgente · Carlos Pérez · Hace 12 min". The rest is in its detail.
 */
@Composable
fun TaskListing.rowSupporting(state: TasksState): String = listOfNotNull(
    stringResource(Res.string.task_priority_urgent).takeIf { task.priority == TaskPriority.URGENT },
    stringResource(Res.string.task_late).takeIf { state.isLate(this) },
    stringResource(Res.string.task_arrival_today).takeIf { state.board.arrivesToday(task) },
    stringResource(Res.string.task_block_pending).takeIf { hasPendingBlock },
    stringResource(Res.string.order_pending_to_send).takeIf { task.isPendingToSend },
    holderName(viewerId = state.board.user?.id),
    elapsedLabel(task.createdAt, state.now),
).joinToString(" · ")

fun TaskListing.rowTone(state: TasksState): TaskRowTone = when {
    task.priority == TaskPriority.URGENT && task.state == TaskState.PENDING -> TaskRowTone.Urgent
    state.isLate(this) || state.board.arrivesToday(task) || hasPendingBlock -> TaskRowTone.Warning
    else -> TaskRowTone.Quiet
}

// Decision 3A of the third PR of M14: the block waits for reception to move the guests.
private val TaskListing.hasPendingBlock: Boolean get() = task.blockId == null && task.blockRequest != null

/** Nobody for a free task or one of the viewer, since its group already says it. */
@Composable
private fun TaskListing.holderName(viewerId: String?): String? = when {
    task.provider != null -> stringResource(Res.string.task_provider_meta, task.provider.name)
    task.assignedTo == null || task.assignedTo == viewerId -> null
    else -> employeeNameOrUnknown(assignedToName)
}

fun TaskKind.icon(): DrawableResource = when (this) {
    TaskKind.MAINTENANCE -> MajesticIcons.maintenance
    TaskKind.CLEANING -> MajesticIcons.cleaning
}

/** "En turno · 1 en curso", or only the tasks for who is not on shift. */
@Composable
fun RankedAssignee.supporting(): String = listOfNotNull(
    stringResource(Res.string.task_assign_on_shift).takeIf { option.onShift },
    stringResource(Res.string.task_load_none).takeIf { load.total == 0 },
    stringResource(Res.string.task_load_in_progress, load.inProgress).takeIf { load.inProgress > 0 },
    pluralStringResource(Res.plurals.task_load_pending, load.pending, load.pending).takeIf { load.pending > 0 },
).joinToString(" · ")

/** "Devuelta por Carlos Pérez: falta un repuesto". */
@Composable
fun TaskHistoryEntry.label(): String {
    val name = employeeNameOrUnknown(byName)
    val note = event.note.orEmpty()
    return when (event.type) {
        TaskEventType.TAKEN -> stringResource(Res.string.task_event_taken, name)
        TaskEventType.STARTED -> stringResource(Res.string.task_event_started, name)
        TaskEventType.RETURNED -> stringResource(Res.string.task_event_returned, name, note)
        TaskEventType.FINISHED -> stringResource(Res.string.task_event_finished, name)
        TaskEventType.CANCELLED -> stringResource(Res.string.task_event_cancelled, name, note)
        TaskEventType.ASSIGNED -> when {
            event.providerName != null -> stringResource(Res.string.task_event_assigned_provider, name, event.providerName)
            event.assignedTo != null -> stringResource(Res.string.task_event_assigned, name, employeeNameOrUnknown(assignedName))
            else -> stringResource(Res.string.task_event_unassigned, name)
        }
        TaskEventType.BLOCKED -> stringResource(Res.string.task_event_blocked, name, event.block.daysLabel())
        TaskEventType.BLOCK_EXTENDED -> stringResource(Res.string.task_event_block_extended, name, event.block.daysLabel())
        TaskEventType.UNBLOCKED -> stringResource(Res.string.task_event_unblocked, name)
        TaskEventType.BLOCK_REQUESTED -> stringResource(Res.string.task_event_block_requested, name, event.block.daysLabel())
        TaskEventType.PHOTO_ADDED -> stringResource(Res.string.task_event_photo, name)
        TaskEventType.NOT_DONE -> stringResource(Res.string.task_event_not_done, name, event.notDoneReason?.let { stringResource(it.label()) }.orEmpty())
        TaskEventType.PRIORITIZED -> stringResource(Res.string.task_event_prioritized, name)
    }
}

/** The nights of a block, from the first one to the morning it is free: "3 – 6 dic 2026". */
@Composable
private fun BlockDays?.daysLabel(): String {
    val days = this ?: return ""
    val until = days.until ?: return stringResource(Res.string.task_block_days_open, formatWeekday(days.from))
    return formatDayRange(days.from, until)
}

/** Decision 3A of the third PR of M14: "vie 5 dic · Ana Rojas", or "· reservada" for who does not see the guests. */
@Composable
fun TakenNight.label(): String {
    val day = formatWeekday(date)
    return when {
        byBlock -> stringResource(Res.string.task_taken_night_block, day)
        guestName != null -> stringResource(Res.string.task_taken_night_guest, day, guestName)
        else -> stringResource(Res.string.task_taken_night_reserved, day)
    }
}
