package com.peakdevcol.project.hotelmanagement.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.peakdevcol.project.hotelmanagement.resources.task_assigned_to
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

@Composable
internal fun TaskDetailSheet(listing: TaskListing, state: TasksState, onIntent: (TasksIntent) -> Unit) {
    TaskSheet(
        title = listing.roomLabel(),
        subtitle = listing.title(),
        onDismiss = { onIntent(TasksIntent.CloseTask) },
        asDialog = LocalWideWindow.current,
    ) {
        TaskDetailFields(listing = listing, state = state, onIntent = onIntent)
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
        TaskPriorityBadge(task.priority)
        TaskStateBadge(task.state)
        if (task.isPendingToSend) PendingToSendBadge()
    }
    Text(text = task.description, style = typography.bodyLarge, color = colors.ink)
    task.notes?.takeIf { task.state == TaskState.PENDING }?.let { note ->
        Banner(tone = BannerTone.Info, message = stringResource(Res.string.task_returned_note, note))
    }
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1)) {
        val reportedAt = task.createdAt?.let(::formatBogotaDateTime).orEmpty()
        Text(
            text = stringResource(Res.string.task_reported_by, employeeNameOrUnknown(listing.reportedByName), reportedAt),
            style = typography.body,
            color = colors.inkMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (task.assignedTo != null) {
            Text(
                text = stringResource(Res.string.task_assigned_to, employeeNameOrUnknown(listing.assignedToName)),
                style = typography.body,
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    TaskActions(listing = listing, state = state, onIntent = onIntent)
    TaskHistoryList(state)
}

/** The changes [TaskAction] allows now, the main one first and largest. */
@Composable
private fun TaskActions(listing: TaskListing, state: TasksState, onIntent: (TasksIntent) -> Unit) {
    val actions = state.actionsOf(listing)
    val taskId = listing.task.id
    val working = state.workingTaskId == taskId
    val typography = MajesticTheme.typography
    val colors = MajesticTheme.colors
    if (actions.isEmpty() && listing.task.assignedTo == null) {
        Text(text = stringResource(Res.string.task_unassigned_hint), style = typography.body, color = colors.inkMuted)
    }
    actions.forEach { action ->
        when (action) {
            TaskAction.TAKE -> Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
                MainActionButton(stringResource(Res.string.task_take), MajesticIcons.person, working) { onIntent(TasksIntent.Take(taskId)) }
                Text(text = stringResource(Res.string.task_take_hint), style = typography.caption, color = colors.inkMuted)
            }
            TaskAction.START -> MainActionButton(stringResource(Res.string.task_start), MajesticIcons.timelapse, working) { onIntent(TasksIntent.Start(taskId)) }
            TaskAction.FINISH -> MainActionButton(stringResource(Res.string.task_finish), MajesticIcons.checkCircle, working) { onIntent(TasksIntent.OpenFinish(taskId)) }
            TaskAction.RETURN -> MajesticButton(
                text = stringResource(Res.string.task_return),
                onClick = { onIntent(TasksIntent.OpenReturn(taskId)) },
                style = ButtonStyle.Outline,
                icon = MajesticIcons.arrowBack,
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
    val title = when (form) {
        is TaskForm.Return -> Res.string.task_return_title
        is TaskForm.Finish -> Res.string.task_finish_title
        is TaskForm.Cancel -> Res.string.task_cancel_title
    }
    TaskSheet(
        title = stringResource(title),
        subtitle = state.board.listingOf(form.taskId)?.roomLabel(),
        onDismiss = { onIntent(TasksIntent.DismissForm) },
        asDialog = LocalWideWindow.current,
    ) {
        TaskFormFields(form = form, state = state, onIntent = onIntent)
    }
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
        is TaskForm.Finish -> FinishFields(form, onIntent)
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
    val confirm = when (form) {
        is TaskForm.Return -> Res.string.task_return
        is TaskForm.Finish -> Res.string.task_finish
        is TaskForm.Cancel -> Res.string.task_cancel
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

@Composable
private fun FinishFields(form: TaskForm.Finish, onIntent: (TasksIntent) -> Unit) {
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
}
