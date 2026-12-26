package com.peakdevcol.project.hotelmanagement.ui.tasks

import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.initialsOf
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Avatar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SheetHeaderExtras
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SheetHeader
import com.peakdevcol.project.hotelmanagement.domain.usecase.RankedAssignee
import com.peakdevcol.project.hotelmanagement.resources.task_assign_provider_help
import com.peakdevcol.project.hotelmanagement.resources.task_assign_has_it
import com.peakdevcol.project.hotelmanagement.resources.task_assign_you
import com.peakdevcol.project.hotelmanagement.resources.task_reassign_room_title
import com.peakdevcol.project.hotelmanagement.resources.task_assign_room_title
import com.peakdevcol.project.hotelmanagement.resources.task_assign_to
import com.peakdevcol.project.hotelmanagement.resources.task_detail_empty
import com.peakdevcol.project.hotelmanagement.resources.task_detail
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.formatBogotaDateTime
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.lost_item_register_title
import com.peakdevcol.project.hotelmanagement.resources.task_checklist_start_hint
import com.peakdevcol.project.hotelmanagement.resources.task_checklist_pending
import com.peakdevcol.project.hotelmanagement.resources.task_checklist_required
import com.peakdevcol.project.hotelmanagement.resources.task_checklist
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticCheckRow
import com.peakdevcol.project.hotelmanagement.domain.model.hasRequiredPending
import com.peakdevcol.project.hotelmanagement.resources.task_not_done_help
import com.peakdevcol.project.hotelmanagement.resources.task_not_done_dnd_help
import com.peakdevcol.project.hotelmanagement.resources.task_not_done_title
import com.peakdevcol.project.hotelmanagement.resources.task_prioritize
import com.peakdevcol.project.hotelmanagement.resources.task_not_done
import com.peakdevcol.project.hotelmanagement.resources.task_origin_day
import com.peakdevcol.project.hotelmanagement.resources.task_retry_from
import com.peakdevcol.project.hotelmanagement.resources.tasks_report
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskArrivalBadge
import com.peakdevcol.project.hotelmanagement.domain.model.formatBogotaTime
import com.peakdevcol.project.hotelmanagement.domain.model.showsAgainAt
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.NotDoneReason
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.resources.task_preventive_due
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.resources.task_photo_failed
import com.peakdevcol.project.hotelmanagement.resources.task_photo_gone
import com.peakdevcol.project.hotelmanagement.resources.task_photo_loading
import com.peakdevcol.project.hotelmanagement.resources.task_photo_description
import org.jetbrains.compose.resources.pluralStringResource
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticSwitchRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.CountStepper
import com.peakdevcol.project.hotelmanagement.domain.usecase.canBeLeftToClean
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_BLOCK_NIGHTS
import com.peakdevcol.project.hotelmanagement.domain.model.TakenNight
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.resources.task_taken_nights
import com.peakdevcol.project.hotelmanagement.resources.task_extend_nights
import com.peakdevcol.project.hotelmanagement.resources.task_block_hint
import com.peakdevcol.project.hotelmanagement.resources.task_block_nights
import com.peakdevcol.project.hotelmanagement.resources.task_block_days
import com.peakdevcol.project.hotelmanagement.resources.task_finish_occupied
import com.peakdevcol.project.hotelmanagement.resources.task_finish_needs_cleaning_help
import com.peakdevcol.project.hotelmanagement.resources.task_finish_needs_cleaning
import com.peakdevcol.project.hotelmanagement.resources.task_unblock_message
import com.peakdevcol.project.hotelmanagement.resources.task_unblock_title
import com.peakdevcol.project.hotelmanagement.resources.task_extend_title
import com.peakdevcol.project.hotelmanagement.resources.task_block_title
import com.peakdevcol.project.hotelmanagement.resources.task_unblock
import com.peakdevcol.project.hotelmanagement.resources.task_extend_block
import com.peakdevcol.project.hotelmanagement.resources.task_block
import com.peakdevcol.project.hotelmanagement.resources.task_block_info
import com.peakdevcol.project.hotelmanagement.resources.task_block_request
import com.peakdevcol.project.hotelmanagement.resources.task_assigned_to
import com.peakdevcol.project.hotelmanagement.resources.task_provider_hint
import com.peakdevcol.project.hotelmanagement.resources.task_provider_holder
import com.peakdevcol.project.hotelmanagement.resources.task_provider_phone
import com.peakdevcol.project.hotelmanagement.resources.task_provider_name
import com.peakdevcol.project.hotelmanagement.resources.task_assign_loading
import com.peakdevcol.project.hotelmanagement.resources.task_assign_in_progress_hint
import com.peakdevcol.project.hotelmanagement.resources.task_assign_nobody
import com.peakdevcol.project.hotelmanagement.resources.task_assign_provider
import com.peakdevcol.project.hotelmanagement.resources.task_assign_no_employees
import com.peakdevcol.project.hotelmanagement.resources.task_assign_title
import com.peakdevcol.project.hotelmanagement.resources.task_reassign
import com.peakdevcol.project.hotelmanagement.resources.task_assign
import com.peakdevcol.project.hotelmanagement.resources.task_begin
import com.peakdevcol.project.hotelmanagement.resources.task_begin_hint
import com.peakdevcol.project.hotelmanagement.resources.task_cancel
import com.peakdevcol.project.hotelmanagement.resources.task_cancel_reason
import com.peakdevcol.project.hotelmanagement.resources.task_cancel_reason_help
import com.peakdevcol.project.hotelmanagement.resources.task_cancel_title
import com.peakdevcol.project.hotelmanagement.resources.task_finish
import com.peakdevcol.project.hotelmanagement.resources.task_finish_cost
import com.peakdevcol.project.hotelmanagement.resources.task_finish_materials
import com.peakdevcol.project.hotelmanagement.resources.task_finish_minutes
import com.peakdevcol.project.hotelmanagement.resources.task_finish_minutes_help
import com.peakdevcol.project.hotelmanagement.resources.task_finish_title
import com.peakdevcol.project.hotelmanagement.resources.task_finish_work
import com.peakdevcol.project.hotelmanagement.resources.task_form_back
import com.peakdevcol.project.hotelmanagement.resources.task_history
import com.peakdevcol.project.hotelmanagement.resources.task_reported_by
import com.peakdevcol.project.hotelmanagement.resources.task_return
import com.peakdevcol.project.hotelmanagement.resources.task_return_note
import com.peakdevcol.project.hotelmanagement.resources.task_return_note_help
import com.peakdevcol.project.hotelmanagement.resources.task_return_title
import com.peakdevcol.project.hotelmanagement.resources.task_returned_note
import com.peakdevcol.project.hotelmanagement.resources.task_start
import com.peakdevcol.project.hotelmanagement.resources.task_take
import com.peakdevcol.project.hotelmanagement.resources.task_take_hint
import com.peakdevcol.project.hotelmanagement.resources.task_unassigned_hint
import com.peakdevcol.project.hotelmanagement.ui.currentorders.employeeNameOrUnknown
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonSize
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.PhotoThumbnail
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskLateBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIcon
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListDivider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MoneyField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.PendingToSendBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskPriorityBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskSheet
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskStateBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource
import com.peakdevcol.project.hotelmanagement.resources.task_block_info_open
import com.peakdevcol.project.hotelmanagement.resources.task_block_from
import com.peakdevcol.project.hotelmanagement.resources.task_block_until
import com.peakdevcol.project.hotelmanagement.resources.task_block_until_day
import com.peakdevcol.project.hotelmanagement.resources.task_block_open_warning
import com.peakdevcol.project.hotelmanagement.resources.task_block_one_night
import com.peakdevcol.project.hotelmanagement.resources.task_block_one_week
import com.peakdevcol.project.hotelmanagement.resources.task_block_one_month
import com.peakdevcol.project.hotelmanagement.resources.task_block_open_ended
import com.peakdevcol.project.hotelmanagement.resources.task_checklist_all_done
import com.peakdevcol.project.hotelmanagement.resources.task_take_for_later

@Composable
internal fun TaskDetailSheet(listing: TaskListing, state: TasksState, onIntent: (TasksIntent) -> Unit) {
    TaskSheet(
        title = listing.roomLabel(),
        subtitle = listing.title(),
        header = listing.headerExtras(),
        onDismiss = { onIntent(TasksIntent.CloseTask) },
        asDialog = LocalWideWindow.current,
    ) {
        TaskDetailFields(listing = listing, state = state, onIntent = onIntent)
    }
}

private fun TaskListing.headerExtras() = SheetHeaderExtras(badge = { TaskPriorityBadge(task.priority) })

/** The detail beside the list, or what to do to see one. A free task is assigned right below it (RF-TAR-02). */
@Composable
internal fun TaskDetailPane(state: TasksState, onIntent: (TasksIntent) -> Unit) {
    val listing = state.openTask
    SectionLabel(text = stringResource(Res.string.task_detail), modifier = Modifier.padding(top = MajesticSpacing.space2))
    SectionCard {
        if (listing == null) {
            Text(text = stringResource(Res.string.task_detail_empty), style = MajesticTheme.typography.body, color = MajesticTheme.colors.inkMuted)
        } else {
            SheetHeader(title = listing.roomLabel(), subtitle = listing.title(), extras = listing.headerExtras())
            TaskDetailFields(listing = listing, state = state, onIntent = onIntent)
        }
    }
    if (listing != null && state.assignsBeside(listing)) {
        SectionLabel(text = stringResource(Res.string.task_assign_to), modifier = Modifier.padding(top = MajesticSpacing.space2))
        AssigneeList(listing = listing, state = state, onIntent = onIntent)
    }
}

/** Section 6.11: how the task is, who reported it and who has it, what can be done with it now and its history. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskDetailFields(listing: TaskListing, state: TasksState, onIntent: (TasksIntent) -> Unit) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    val task = listing.task
    FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        TaskStateBadge(task.state)
        if (state.board.arrivesToday(task)) TaskArrivalBadge()
        if (state.isLate(listing)) TaskLateBadge()
        if (task.isPendingToSend) PendingToSendBadge()
    }
    if (task.description.isNotBlank()) Text(text = task.description, style = typography.bodyLarge, color = colors.ink)
    task.notes?.takeIf { task.state == TaskState.PENDING }?.let { note ->
        Banner(tone = BannerTone.Info, message = stringResource(Res.string.task_returned_note, note))
    }
    task.blockRequest?.takeIf { task.blockId == null }?.let { stay ->
        Banner(
            tone = BannerTone.Warning,
            icon = MajesticIcons.block,
            message = stringResource(Res.string.task_block_request, formatWeekday(stay.checkIn), formatWeekday(stay.checkOut)),
        )
    }
    listing.block?.let { block ->
        val until = block.days.until
        Text(
            text = if (until == null) {
                stringResource(Res.string.task_block_info_open, formatWeekday(block.days.from))
            } else {
                stringResource(Res.string.task_block_info, formatWeekday(block.days.from), formatWeekday(until))
            },
            style = typography.body,
            color = if (until == null) colors.danger else colors.ink,
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1)) {
        Text(text = listing.origin(state.operationalToday), style = typography.body, color = colors.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        task.showsAgainAt(state.board.settings)?.let { at ->
            Banner(tone = BannerTone.Info, icon = MajesticIcons.visibilityOff, message = stringResource(Res.string.task_retry_from, formatBogotaTime(at)))
        }
        val holder = task.provider?.let { stringResource(Res.string.task_provider_holder, it.name, it.phone) }
            ?: task.assignedTo?.let { stringResource(Res.string.task_assigned_to, employeeNameOrUnknown(listing.assignedToName)) }
        if (holder != null) {
            Text(text = holder, style = typography.body, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (task.provider != null) {
            Text(text = stringResource(Res.string.task_provider_hint), style = typography.caption, color = colors.inkMuted)
        }
    }
    if (task.type == TaskType.PREVENTIVE) PreventiveFreeDays(load = state.freeDays?.takeIf { it.taskId == task.id }, onIntent = onIntent)
    if (task.checklist.isNotEmpty()) TaskChecklist(listing = listing, state = state, onIntent = onIntent)
    TaskPhoto(listing = listing, state = state, onIntent = onIntent)
    TaskActions(listing = listing, state = state, onIntent = onIntent)
    // RF-LIM-06: a damage found while cleaning is reported with the room already chosen.
    if (task.kind == TaskKind.CLEANING && state.canReport) {
        MajesticButton(
            text = stringResource(Res.string.tasks_report),
            onClick = { onIntent(TasksIntent.ReportDamage(listing.roomNumber)) },
            style = ButtonStyle.Text,
            icon = MajesticIcons.maintenance,
        )
        // RF-LIM-07 with decision 1A of the third PR of M15.
        listing.roomNumber?.let { number ->
            MajesticButton(
                text = stringResource(Res.string.lost_item_register_title),
                onClick = { onIntent(TasksIntent.RegisterLostItem(number)) },
                style = ButtonStyle.Text,
                icon = MajesticIcons.search,
            )
        }
    }
    TaskHistoryList(state)
}

/**
 * RF-LIM-04 with decision 4A of the second PR of M15: the list of the cleaning. Who has it checks
 * its points while it is in progress; the rest see how it goes.
 */
@Composable
private fun TaskChecklist(listing: TaskListing, state: TasksState, onIntent: (TasksIntent) -> Unit) {
    val task = listing.task
    val canCheck = task.state == TaskState.IN_PROGRESS && task.assignedTo == state.board.user?.id
    Column {
        FieldLabel(text = stringResource(Res.string.task_checklist, task.checklist.count { it.done }, task.checklist.size))
        if (!canCheck && task.isOpen && task.assignedTo == state.board.user?.id) {
            Text(text = stringResource(Res.string.task_checklist_start_hint), style = MajesticTheme.typography.caption, color = MajesticTheme.colors.inkMuted)
        }
        if (canCheck && task.checklist.any { !it.done }) {
            MajesticButton(
                text = stringResource(Res.string.task_checklist_all_done),
                onClick = { onIntent(TasksIntent.CheckAllItems(task.id)) },
                style = ButtonStyle.Outline,
                icon = MajesticIcons.checkCircle,
                enabled = state.workingTaskId != task.id,
                modifier = Modifier.fillMaxWidth().padding(vertical = MajesticSpacing.space2),
            )
        }
        task.checklist.forEachIndexed { index, item ->
            MajesticCheckRow(
                title = item.text,
                help = if (item.required) stringResource(Res.string.task_checklist_required) else null,
                checked = item.done,
                onCheckedChange = { onIntent(TasksIntent.ToggleChecklistItem(task.id, index)) },
                enabled = canCheck,
            )
        }
    }
}

/**
 * Where the task comes from: who reported a damage and when, the day of a preventive one (RF-MAN-06),
 * or the kind of cleaning and its day (RF-LIM-01).
 */
@Composable
private fun TaskListing.origin(today: CalendarDate?): String {
    val dueDate = task.dueDate
    return when {
        task.type == TaskType.PREVENTIVE && dueDate != null -> stringResource(Res.string.task_preventive_due, formatWeekday(dueDate))
        task.kind == TaskKind.CLEANING -> summary(today).ifBlank { dueDate?.let { stringResource(Res.string.task_origin_day, formatWeekday(it)) }.orEmpty() }
        else -> stringResource(Res.string.task_reported_by, employeeNameOrUnknown(reportedByName), task.createdAt?.let(::formatBogotaDateTime).orEmpty())
    }
}

/** The changes [TaskAction] allows now, the main one first and largest. */
@Composable
private fun TaskActions(listing: TaskListing, state: TasksState, onIntent: (TasksIntent) -> Unit) {
    val assignsBeside = state.assignsBeside(listing)
    val actions = state.actionsOf(listing)
    val taskId = listing.task.id
    val working = state.workingTaskId == taskId
    val isCleaning = listing.task.kind == TaskKind.CLEANING
    val typography = MajesticTheme.typography
    val colors = MajesticTheme.colors
    if (actions.isEmpty() && listing.task.isFree) {
        Text(text = stringResource(Res.string.task_unassigned_hint), style = typography.body, color = colors.inkMuted)
    }
    actions.forEach { action ->
        when (action) {
            // The list below the detail already takes it or assigns it.
            TaskAction.ASSIGN if assignsBeside -> Unit
            TaskAction.TAKE if assignsBeside && !isCleaning -> Unit
            // RF-LIM-03: a cleaning starts in one touch; it can still be taken to be started later.
            TaskAction.TAKE -> Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
                if (isCleaning) {
                    MainActionButton(stringResource(Res.string.task_begin), MajesticIcons.timelapse, working) { onIntent(TasksIntent.Begin(taskId)) }
                    Text(text = stringResource(Res.string.task_begin_hint), style = typography.caption, color = colors.inkMuted)
                    if (!assignsBeside) {
                        MajesticButton(
                            text = stringResource(Res.string.task_take_for_later),
                            onClick = { onIntent(TasksIntent.Take(taskId)) },
                            style = ButtonStyle.Text,
                            icon = MajesticIcons.person,
                            enabled = !working,
                        )
                    }
                } else {
                    MainActionButton(stringResource(Res.string.task_take), MajesticIcons.person, working) { onIntent(TasksIntent.Take(taskId)) }
                    Text(text = stringResource(Res.string.task_take_hint), style = typography.caption, color = colors.inkMuted)
                }
            }
            TaskAction.START -> MainActionButton(stringResource(if (isCleaning) Res.string.task_begin else Res.string.task_start), MajesticIcons.timelapse, working) { onIntent(TasksIntent.Start(taskId)) }
            // RF-LIM-04: a cleaning finishes once its required points are checked.
            TaskAction.FINISH -> Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
                val pending = listing.task.hasRequiredPending
                MajesticButton(
                    text = stringResource(Res.string.task_finish),
                    onClick = { onIntent(TasksIntent.OpenFinish(taskId)) },
                    size = ButtonSize.Large,
                    icon = MajesticIcons.checkCircle,
                    loading = working,
                    enabled = !working && !pending,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (pending) Text(text = stringResource(Res.string.task_checklist_pending), style = typography.caption, color = colors.inkMuted)
            }
            TaskAction.NOT_DONE -> MajesticButton(
                text = stringResource(Res.string.task_not_done),
                onClick = { onIntent(TasksIntent.OpenNotDone(taskId)) },
                style = ButtonStyle.Outline,
                icon = MajesticIcons.visibilityOff,
                enabled = !working,
                modifier = Modifier.fillMaxWidth(),
            )
            TaskAction.PRIORITIZE -> MajesticButton(
                text = stringResource(Res.string.task_prioritize),
                onClick = { onIntent(TasksIntent.Prioritize(taskId)) },
                style = ButtonStyle.Outline,
                icon = MajesticIcons.arrowUp,
                enabled = !working,
                modifier = Modifier.fillMaxWidth(),
            )
            TaskAction.RETURN -> MajesticButton(
                text = stringResource(Res.string.task_return),
                onClick = { onIntent(TasksIntent.OpenReturn(taskId)) },
                style = ButtonStyle.Outline,
                icon = MajesticIcons.arrowBack,
                enabled = !working,
                modifier = Modifier.fillMaxWidth(),
            )
            TaskAction.BLOCK -> MajesticButton(
                text = stringResource(Res.string.task_block),
                onClick = { onIntent(TasksIntent.OpenBlock(taskId)) },
                style = ButtonStyle.Outline,
                icon = MajesticIcons.block,
                enabled = !working,
                modifier = Modifier.fillMaxWidth(),
            )
            TaskAction.EXTEND_BLOCK -> MajesticButton(
                text = stringResource(Res.string.task_extend_block),
                onClick = { onIntent(TasksIntent.OpenExtendBlock(taskId)) },
                style = ButtonStyle.Outline,
                icon = MajesticIcons.calendar,
                enabled = !working,
                modifier = Modifier.fillMaxWidth(),
            )
            TaskAction.UNBLOCK -> MajesticButton(
                text = stringResource(Res.string.task_unblock),
                onClick = { onIntent(TasksIntent.OpenUnblock(taskId)) },
                style = ButtonStyle.Text,
                icon = MajesticIcons.checkCircle,
                enabled = !working,
            )
            // The photo has its own place in the detail, with its picture.
            TaskAction.ATTACH_PHOTO -> Unit
            TaskAction.ASSIGN -> MajesticButton(
                text = stringResource(if (listing.task.isFree) Res.string.task_assign else Res.string.task_reassign),
                onClick = { onIntent(TasksIntent.OpenAssign(taskId)) },
                style = ButtonStyle.Outline,
                icon = MajesticIcons.employees,
                enabled = !working,
                modifier = Modifier.fillMaxWidth(),
            )
            TaskAction.CANCEL -> MajesticButton(
                text = stringResource(Res.string.task_cancel),
                onClick = { onIntent(TasksIntent.OpenCancel(taskId)) },
                style = ButtonStyle.Text,
                icon = MajesticIcons.block,
                enabled = !working,
            )
        }
    }
}

@Composable
private fun MainActionButton(text: String, icon: DrawableResource, working: Boolean, onClick: () -> Unit) {
    MajesticButton(
        text = text,
        onClick = onClick,
        size = ButtonSize.Large,
        icon = icon,
        loading = working,
        enabled = !working,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** RF-TAR-07 with decisions 1A and 4A of the fourth PR of M14: the photo, read when the detail opens, and adding or changing it. */
@Composable
private fun TaskPhoto(listing: TaskListing, state: TasksState, onIntent: (TasksIntent) -> Unit) {
    val task = listing.task
    val canAttach = TaskAction.ATTACH_PHOTO in state.actionsOf(listing)
    if (task.photoId == null && !canAttach) return
    val loaded = state.loadedPhoto
    if (canAttach) {
        TaskPhotoField(
            photo = loaded,
            isPreparing = state.isPreparingPhoto,
            onPicked = { onIntent(TasksIntent.PhotoPicked(task.id, it)) },
            onView = { onIntent(TasksIntent.ViewPhoto) },
            enabled = state.workingTaskId != task.id,
        )
    } else if (loaded != null) {
        PhotoThumbnail(jpeg = loaded, contentDescription = stringResource(Res.string.task_photo_description), onClick = { onIntent(TasksIntent.ViewPhoto) })
    }
    val caption = when (state.photo) {
        is PhotoLoad.Loading -> Res.string.task_photo_loading
        is PhotoLoad.Missing -> Res.string.task_photo_gone
        is PhotoLoad.Failed -> Res.string.task_photo_failed
        else -> null
    }
    caption?.let { Text(text = stringResource(it), style = MajesticTheme.typography.caption, color = MajesticTheme.colors.inkMuted) }
    if (state.photo is PhotoLoad.Failed) {
        MajesticButton(text = stringResource(Res.string.retry), onClick = { onIntent(TasksIntent.RetryPhoto) }, style = ButtonStyle.Text)
    }
}

/** RNF-11: each change, from the oldest, with who made it and when. */
@Composable
private fun TaskHistoryList(state: TasksState) {
    val entries = state.history?.entries.orEmpty()
    if (entries.isEmpty()) return
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        SectionLabel(text = stringResource(Res.string.task_history))
        entries.forEach { entry ->
            Column {
                Text(text = entry.label(), style = typography.body, color = colors.ink)
                entry.event.at?.let { Text(text = formatBogotaDateTime(it), style = typography.caption, color = colors.inkMuted) }
            }
        }
    }
}

@Composable
internal fun TaskFormSheet(form: TaskForm, state: TasksState, onIntent: (TasksIntent) -> Unit) {
    val listing = state.board.listingOf(form.taskId)
    TaskSheet(
        title = form.title(listing),
        subtitle = if (form is TaskForm.Assign) listing?.let { listOf(it.title(), it.task.description).filter(String::isNotBlank).distinct().joinToString(" · ") } else listing?.roomLabel(),
        onDismiss = { onIntent(TasksIntent.DismissForm) },
        asDialog = LocalWideWindow.current,
    ) {
        TaskFormFields(form = form, state = state, onIntent = onIntent)
    }
}

@Composable
private fun TaskForm.title(listing: TaskListing?): String = when (this) {
    is TaskForm.Return -> stringResource(Res.string.task_return_title)
    is TaskForm.Finish -> stringResource(Res.string.task_finish_title)
    is TaskForm.Cancel -> stringResource(Res.string.task_cancel_title)
    is TaskForm.Assign -> when (val number = listing?.roomNumber) {
        null -> stringResource(Res.string.task_assign_title)
        else -> stringResource(if (listing.task.isFree) Res.string.task_assign_room_title else Res.string.task_reassign_room_title, number)
    }
    is TaskForm.Provider -> stringResource(Res.string.task_assign_provider)
    is TaskForm.Block -> stringResource(Res.string.task_block_title)
    is TaskForm.ExtendBlock -> stringResource(Res.string.task_extend_title)
    is TaskForm.Unblock -> stringResource(Res.string.task_unblock_title)
    is TaskForm.NotDone -> stringResource(Res.string.task_not_done_title)
}

/** Decision 5A, RF-MAN-05 and RF-TAR-06: what each change asks for before it is made. */
@Composable
fun TaskFormFields(form: TaskForm, state: TasksState, onIntent: (TasksIntent) -> Unit) {
    when (form) {
        is TaskForm.Return -> MajesticTextField(
            value = form.note,
            onValueChange = { onIntent(TasksIntent.NoteChange(it)) },
            label = stringResource(Res.string.task_return_note),
            help = stringResource(Res.string.task_return_note_help),
            error = form.error?.let { stringResource(it.message()) },
            singleLine = false,
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        is TaskForm.Finish -> FinishFields(form, state.board.listingOf(form.taskId)?.room, onIntent)
        is TaskForm.Assign -> state.board.listingOf(form.taskId)?.let { AssignFields(it, state, onIntent) }
        is TaskForm.Provider -> ProviderFields(form, onIntent)
        is TaskForm.Block -> BlockFields(form, onIntent)
        is TaskForm.ExtendBlock -> ExtendBlockFields(form, state, onIntent)
        is TaskForm.Unblock -> Text(text = stringResource(Res.string.task_unblock_message), style = MajesticTheme.typography.body, color = MajesticTheme.colors.ink)
        is TaskForm.NotDone -> NotDoneFields(form, onIntent)
        is TaskForm.Cancel -> MajesticTextField(
            value = form.reason,
            onValueChange = { onIntent(TasksIntent.ReasonChange(it)) },
            label = stringResource(Res.string.task_cancel_reason),
            help = stringResource(Res.string.task_cancel_reason_help),
            error = form.error?.let { stringResource(it.message()) },
            singleLine = false,
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    // RF-TAR-02: one touch on someone assigns, so there is nothing to confirm.
    if (form is TaskForm.Assign) return
    val confirm = when (form) {
        is TaskForm.Return -> Res.string.task_return
        is TaskForm.Finish -> Res.string.task_finish
        is TaskForm.Cancel -> Res.string.task_cancel
        is TaskForm.Assign, is TaskForm.Provider -> Res.string.task_assign
        is TaskForm.Block -> Res.string.task_block
        is TaskForm.ExtendBlock -> Res.string.task_extend_block
        is TaskForm.Unblock -> Res.string.task_unblock
        is TaskForm.NotDone -> Res.string.task_not_done
    }
    val working = state.workingTaskId == form.taskId
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2, Alignment.End)) {
        MajesticButton(text = stringResource(Res.string.task_form_back), onClick = { onIntent(TasksIntent.DismissForm) }, style = ButtonStyle.Text)
        MajesticButton(
            text = stringResource(confirm),
            onClick = { onIntent(TasksIntent.SubmitForm) },
            enabled = !working,
            loading = working,
        )
    }
}

/** RF-LIM-05: why the cleaning was not done; with "no molestar" the room shows again later (decision 8A of M15). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotDoneFields(form: TaskForm.NotDone, onIntent: (TasksIntent) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        listOf(NotDoneReason.DO_NOT_DISTURB, NotDoneReason.REFUSED).forEach { reason ->
            MajesticChip(text = stringResource(reason.label()), selected = form.reason == reason, onClick = { onIntent(TasksIntent.SelectNotDoneReason(reason)) })
        }
    }
    val help = if (form.reason == NotDoneReason.DO_NOT_DISTURB) Res.string.task_not_done_dnd_help else Res.string.task_not_done_help
    val error = form.error
    Text(
        text = stringResource(error?.message() ?: help),
        style = MajesticTheme.typography.caption,
        color = if (error != null) MajesticTheme.colors.danger else MajesticTheme.colors.inkMuted,
    )
}

@Composable
private fun FinishFields(form: TaskForm.Finish, room: Room?, onIntent: (TasksIntent) -> Unit) {
    MajesticTextField(
        value = form.work,
        onValueChange = { onIntent(TasksIntent.WorkChange(it)) },
        label = stringResource(Res.string.task_finish_work),
        error = form.error.takeIf { it == TaskError.BlankWork }?.let { stringResource(it.message()) },
        singleLine = false,
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
    MajesticTextField(
        value = form.materials,
        onValueChange = { onIntent(TasksIntent.MaterialsChange(it)) },
        label = stringResource(Res.string.task_finish_materials),
        singleLine = false,
        modifier = Modifier.fillMaxWidth(),
    )
    MoneyField(
        digits = form.costDigits,
        onDigitsChange = { onIntent(TasksIntent.CostChange(it)) },
        label = stringResource(Res.string.task_finish_cost),
        modifier = Modifier.fillMaxWidth(),
    )
    MajesticTextField(
        value = form.minutesText,
        onValueChange = { onIntent(TasksIntent.MinutesChange(it)) },
        label = stringResource(Res.string.task_finish_minutes),
        help = stringResource(Res.string.task_finish_minutes_help),
        error = form.error.takeIf { it == TaskError.InvalidMinutes }?.let { stringResource(it.message()) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
    )
    // Decision 5B of the third PR of M14: an occupied room is cleaned with its guest.
    when {
        room?.canBeLeftToClean == true -> MajesticSwitchRow(
            title = stringResource(Res.string.task_finish_needs_cleaning),
            help = stringResource(Res.string.task_finish_needs_cleaning_help),
            checked = form.roomNeedsCleaning,
            onCheckedChange = { onIntent(TasksIntent.RoomCleaningChange(it)) },
        )
        room?.occupancy == Occupancy.OCCUPIED -> Text(
            text = stringResource(Res.string.task_finish_occupied),
            style = MajesticTheme.typography.caption,
            color = MajesticTheme.colors.inkMuted,
        )
    }
}

/**
 * RF-MAN-03 with decision 1A of the third PR of M14: the nights, like a reservation, and what holds
 * them if taken. Item 8 of the review of 2026-12-21: the end is chosen on a calendar or with a
 * shortcut, and a block with no end date says clearly that nobody can reserve the room.
 */
@Composable
private fun BlockFields(form: TaskForm.Block, onIntent: (TasksIntent) -> Unit) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    BlockDayButton(
        label = stringResource(Res.string.task_block_from),
        text = formatWeekday(form.from),
        onClick = { onIntent(TasksIntent.PickBlockDay(BlockDay.FROM)) },
    )
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        FieldLabel(text = stringResource(Res.string.task_block_until))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
        ) {
            BlockLength.entries.forEach { length ->
                MajesticChip(
                    text = length.label(),
                    selected = form.length == length,
                    onClick = { onIntent(TasksIntent.SelectBlockLength(length)) },
                )
            }
        }
        val until = form.until
        if (until != null) {
            BlockDayButton(
                label = null,
                text = stringResource(Res.string.task_block_until_day, formatWeekday(until)),
                onClick = { onIntent(TasksIntent.PickBlockDay(BlockDay.UNTIL)) },
            )
        }
    }
    val nights = form.days.stay?.nightCount
    if (nights != null) {
        Text(text = pluralStringResource(Res.plurals.task_block_nights, nights, nights), style = typography.body, color = colors.inkMuted)
    } else {
        Banner(tone = BannerTone.Danger, icon = MajesticIcons.block, message = stringResource(Res.string.task_block_open_warning))
    }
    if (form.error == TaskError.InvalidBlockDates) {
        Text(text = stringResource(TaskError.InvalidBlockDates.message()), style = typography.caption, color = colors.danger)
    }
    TakenNights(form.taken)
    Text(text = stringResource(Res.string.task_block_hint), style = typography.caption, color = colors.inkMuted)
}

@Composable
private fun BlockDayButton(label: String?, text: String, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        label?.let { FieldLabel(text = it) }
        MajesticButton(text = text, onClick = onClick, style = ButtonStyle.Outline, icon = MajesticIcons.calendar, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun BlockLength.label(): String = when (this) {
    BlockLength.ONE_NIGHT -> stringResource(Res.string.task_block_one_night)
    BlockLength.ONE_WEEK -> stringResource(Res.string.task_block_one_week)
    BlockLength.ONE_MONTH -> stringResource(Res.string.task_block_one_month)
    BlockLength.OPEN_ENDED -> stringResource(Res.string.task_block_open_ended)
}

/** Decision 4A of the third PR of M14: more nights, up to 30 in all. */
@Composable
private fun ExtendBlockFields(form: TaskForm.ExtendBlock, state: TasksState, onIntent: (TasksIntent) -> Unit) {
    val stay = state.board.listingOf(form.taskId)?.block?.days?.stay ?: return
    val until = stay.checkOut.plusDays(form.extraNights.toLong())
    CountStepper(
        label = stringResource(Res.string.task_extend_nights),
        count = form.extraNights,
        onCountChange = { onIntent(TasksIntent.ExtraNightsChange(it)) },
        minimum = 1,
        maximum = (MAX_BLOCK_NIGHTS - stay.nightCount).coerceAtLeast(1),
    )
    Text(
        text = stringResource(Res.string.task_block_days, formatWeekday(stay.checkIn), formatWeekday(until)),
        style = MajesticTheme.typography.body,
        color = MajesticTheme.colors.ink,
    )
    if (form.error == TaskError.InvalidBlockDates) {
        Text(text = stringResource(TaskError.InvalidBlockDates.message()), style = MajesticTheme.typography.caption, color = MajesticTheme.colors.danger)
    }
    TakenNights(form.taken)
}

/** Decision 3A of the third PR of M14: the nights other stays hold, and whose they are for reception. */
@Composable
private fun TakenNights(taken: List<TakenNight>) {
    if (taken.isEmpty()) return
    val colors = MajesticTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1)) {
        SectionLabel(text = stringResource(Res.string.task_taken_nights), color = colors.danger)
        taken.forEach { night ->
            Text(text = night.label(), style = MajesticTheme.typography.body, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** RF-TAR-02: who the task can go to. A task in progress says first what giving it to someone else does (decision 2A of the second PR of M14). */
@Composable
private fun AssignFields(listing: TaskListing, state: TasksState, onIntent: (TasksIntent) -> Unit) {
    if (listing.task.state == TaskState.IN_PROGRESS) Banner(tone = BannerTone.Info, message = stringResource(Res.string.task_assign_in_progress_hint))
    SectionLabel(text = stringResource(listing.task.kind.label()))
    AssigneeList(listing = listing, state = state, onIntent = onIntent)
}

/**
 * RF-TAR-02 with the redesign of 2026-12-26: one touch gives the task to someone, the best one
 * first. An administrator can also take a free one, and a provider needs its data (RF-MAN-04).
 */
@Composable
private fun AssigneeList(listing: TaskListing, state: TasksState, onIntent: (TasksIntent) -> Unit) {
    val task = listing.task
    val enabled = state.workingTaskId == null
    val viewer = state.board.user
    val canTake = viewer != null && TaskAction.TAKE in state.actionsOf(listing)
    val people = state.rankedAssignees
    // The best one is the main action, unless the task already has someone.
    val best = people?.firstOrNull()?.takeIf { it.option.onShift && task.isFree }
    ListGroup {
        if (canTake) {
            ListRow(
                title = stringResource(Res.string.task_assign_you),
                subtitle = viewer.fullName,
                leading = { Avatar(initials = initialsOf(viewer.fullName)) },
                trailing = { MajesticButton(text = stringResource(Res.string.task_take), onClick = { onIntent(TasksIntent.Take(task.id)) }, style = ButtonStyle.Tonal, enabled = enabled) },
            )
            ListDivider()
        }
        when {
            people == null -> AssigneeNote(stringResource(Res.string.task_assign_loading))
            people.isEmpty() -> AssigneeNote(stringResource(Res.string.task_assign_no_employees))
            else -> people.forEachIndexed { index, person ->
                if (index > 0) ListDivider()
                AssigneeRow(
                    person = person,
                    hasIt = person.option.employee.id == task.assignedTo,
                    style = if (person == best) ButtonStyle.Primary else ButtonStyle.Tonal,
                    enabled = enabled,
                    onAssign = { onIntent(TasksIntent.AssignTo(task.id, person.option.employee.id)) },
                )
            }
        }
        ListDivider()
        ListRow(
            title = stringResource(Res.string.task_assign_provider),
            subtitle = stringResource(Res.string.task_assign_provider_help),
            leading = { Avatar(icon = MajesticIcons.maintenance) },
            trailing = { MajesticIcon(icon = MajesticIcons.chevronRight, contentDescription = null, tint = MajesticTheme.colors.inkMuted) },
            onClick = { onIntent(TasksIntent.OpenProvider(task.id)) }.takeIf { enabled },
        )
        if (!task.isFree) {
            ListDivider()
            ListRow(
                title = stringResource(Res.string.task_assign_nobody),
                leading = { Avatar(icon = MajesticIcons.remove) },
                onClick = { onIntent(TasksIntent.LeaveUnassigned(task.id)) }.takeIf { enabled },
            )
        }
    }
}

@Composable
private fun AssigneeRow(person: RankedAssignee, hasIt: Boolean, style: ButtonStyle, enabled: Boolean, onAssign: () -> Unit) {
    val name = person.option.employee.fullName
    ListRow(
        title = name,
        subtitle = if (hasIt) stringResource(Res.string.task_assign_has_it) else person.supporting(),
        subtitleMaxLines = 2,
        leading = { Avatar(initials = initialsOf(name)) },
        trailing = {
            if (hasIt) {
                MajesticIcon(icon = MajesticIcons.checkCircle, contentDescription = null, tint = MajesticTheme.colors.primary)
            } else {
                MajesticButton(text = stringResource(Res.string.task_assign), onClick = onAssign, style = style, enabled = enabled)
            }
        },
    )
}

@Composable
private fun AssigneeNote(text: String) {
    Text(text = text, style = MajesticTheme.typography.body, color = MajesticTheme.colors.inkMuted, modifier = Modifier.padding(MajesticSpacing.space4))
}

/** RF-MAN-04: a provider has no account, so the task keeps their name and phone. */
@Composable
private fun ProviderFields(form: TaskForm.Provider, onIntent: (TasksIntent) -> Unit) {
    MajesticTextField(
        value = form.name,
        onValueChange = { onIntent(TasksIntent.ProviderNameChange(it)) },
        label = stringResource(Res.string.task_provider_name),
        error = form.error.takeIf { it == TaskError.BlankProviderName }?.let { stringResource(it.message()) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
    )
    MajesticTextField(
        value = form.phone,
        onValueChange = { onIntent(TasksIntent.ProviderPhoneChange(it)) },
        label = stringResource(Res.string.task_provider_phone),
        error = form.error.takeIf { it == TaskError.InvalidProviderPhone }?.let { stringResource(it.message()) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
    )
}
