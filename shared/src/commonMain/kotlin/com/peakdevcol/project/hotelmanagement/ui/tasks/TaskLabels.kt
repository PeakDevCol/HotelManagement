package com.peakdevcol.project.hotelmanagement.ui.tasks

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
import com.peakdevcol.project.hotelmanagement.resources.task_unassigned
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
import kotlin.time.Instant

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
}

/** "Habitación 305". */
@Composable
fun TaskListing.roomLabel(): String =
    roomNumber?.let { stringResource(Res.string.destination_room_number, it) } ?: stringResource(Res.string.task_room_unknown)

/** What the damage is about: its category, or the description when there is none. */
@Composable
fun TaskListing.title(): String = task.category?.let { stringResource(it.label()) } ?: task.description

/**
 * Who has the task and how long ago it was reported: "Carlos Pérez · Hace 12 min". The tasks of
 * [viewerId] say only how long ago, since they are under "Mis tareas".
 */
@Composable
fun TaskListing.meta(now: Instant, viewerId: String?): String {
    val age = elapsedLabel(task.createdAt, now)
    val provider = task.provider
    return when {
        provider != null -> listOf(stringResource(Res.string.task_provider_meta, provider.name), age).joinToString(" · ")
        task.assignedTo == null -> listOf(stringResource(Res.string.task_unassigned), age).joinToString(" · ")
        task.assignedTo == viewerId -> age
        else -> listOf(employeeNameOrUnknown(assignedToName), age).joinToString(" · ")
    }
}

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
    }
}
