package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.task_state_not_done
import com.peakdevcol.project.hotelmanagement.resources.task_arrival_today
import com.peakdevcol.project.hotelmanagement.resources.task_late
import com.peakdevcol.project.hotelmanagement.resources.task_priority_high
import com.peakdevcol.project.hotelmanagement.resources.task_priority_low
import com.peakdevcol.project.hotelmanagement.resources.task_priority_normal
import com.peakdevcol.project.hotelmanagement.resources.task_priority_urgent
import com.peakdevcol.project.hotelmanagement.resources.task_state_cancelled
import com.peakdevcol.project.hotelmanagement.resources.task_state_done
import com.peakdevcol.project.hotelmanagement.resources.task_state_in_progress
import com.peakdevcol.project.hotelmanagement.resources.task_state_pending
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The priority of a task (section 6.13) with a word, an icon and a color, never with color alone. */
@Composable
fun TaskPriorityBadge(priority: TaskPriority, modifier: Modifier = Modifier) {
    val look = priority.look()
    Badge(stringResource(look.label), look.icon, look.container, look.content, modifier)
}

/** The state of a task (section 6.11) with a word, an icon and a color. */
@Composable
fun TaskStateBadge(state: TaskState, modifier: Modifier = Modifier) {
    val look = state.look()
    Badge(stringResource(look.label), look.icon, look.container, look.content, modifier)
}

/** Decision 5A of the second PR of M14: the task did not start within its target time. */
@Composable
fun TaskLateBadge(modifier: Modifier = Modifier) {
    val colors = MajesticTheme.colors
    Badge(stringResource(Res.string.task_late), MajesticIcons.schedule, Color.Transparent, colors.danger, modifier, outlined = true)
}

/** RF-LIM-02: a guest arrives today to the room of the cleaning, so it goes first. */
@Composable
fun TaskArrivalBadge(modifier: Modifier = Modifier) {
    val colors = MajesticTheme.colors
    Badge(stringResource(Res.string.task_arrival_today), MajesticIcons.logIn, colors.warningSoft, colors.warning, modifier)
}

/** How much a task of the list stands out. */
enum class TaskRowTone {
    /** RF-MAN-02: an urgent one nobody has started. */
    Urgent,

    /** It should go before the others: a guest arrives today, or it did not start in time. */
    Warning,
    Quiet,
}

/** The button of a [TaskRow], with what comes next for a task nobody has. */
data class TaskRowAction(val text: String, val onClick: () -> Unit, val enabled: Boolean = true)

/** Narrower than this with normal text, the end of a [TaskRow] goes below its texts. */
private val TASK_ROW_ONE_LINE_WIDTH = 280.dp

/**
 * RF-TAR-01: a task of the list, inside a [ListGroup]: its room and what it is, and below, what
 * makes it stand out, who has it and for how long. At the end goes its [action] or, without one, its
 * [state]; [selected] marks the one open beside the list, whose detail already has the action. The
 * tone never goes alone: [supporting] says it with words.
 */
@Composable
fun TaskRow(
    title: String,
    supporting: String,
    icon: DrawableResource,
    state: TaskState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: TaskRowTone = TaskRowTone.Quiet,
    action: TaskRowAction? = null,
    selected: Boolean = false,
) {
    val colors = MajesticTheme.colors
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(if (selected) colors.primarySoft else Color.Transparent)
            .semantics { this.selected = selected }
            .clickable(onClick = onClick),
    ) {
        val oneLine = maxWidth >= TASK_ROW_ONE_LINE_WIDTH * LocalDensity.current.fontScale
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(start = MajesticSpacing.space4, top = MajesticSpacing.space2, end = MajesticSpacing.space3, bottom = MajesticSpacing.space2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
        ) {
            MajesticIcon(icon = if (tone == TaskRowTone.Urgent) MajesticIcons.error else icon, contentDescription = null, tint = tone.color())
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1)) {
                TaskRowTexts(title = title, supporting = supporting, tone = tone, selected = selected)
                if (!oneLine) TaskRowEnd(state = state, action = action, selected = selected)
            }
            if (oneLine) TaskRowEnd(state = state, action = action, selected = selected)
        }
    }
}

@Composable
private fun TaskRowTexts(title: String, supporting: String, tone: TaskRowTone, selected: Boolean) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    Column {
        Text(
            text = title,
            style = typography.bodyLarge.copy(fontWeight = typography.caption.fontWeight),
            color = if (selected) colors.onPrimarySoft else colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(text = supporting, style = typography.body, color = tone.color(), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TaskRowEnd(state: TaskState, action: TaskRowAction?, selected: Boolean) {
    when {
        action == null -> TaskStateBadge(state)
        selected -> MajesticIcon(icon = MajesticIcons.chevronRight, contentDescription = null, tint = MajesticTheme.colors.onPrimarySoft)
        else -> MajesticButton(text = action.text, onClick = action.onClick, style = ButtonStyle.Tonal, enabled = action.enabled)
    }
}

@Composable
private fun TaskRowTone.color(): Color = when (this) {
    TaskRowTone.Urgent -> MajesticTheme.colors.danger
    TaskRowTone.Warning -> MajesticTheme.colors.warning
    TaskRowTone.Quiet -> MajesticTheme.colors.inkMuted
}

private data class TaskLook(val label: StringResource, val icon: DrawableResource, val container: Color, val content: Color)

@Composable
private fun TaskPriority.look(): TaskLook {
    val colors = MajesticTheme.colors
    return when (this) {
        TaskPriority.URGENT -> TaskLook(Res.string.task_priority_urgent, MajesticIcons.error, colors.dangerSoft, colors.danger)
        TaskPriority.HIGH -> TaskLook(Res.string.task_priority_high, MajesticIcons.arrowUp, colors.warningSoft, colors.warning)
        TaskPriority.NORMAL -> TaskLook(Res.string.task_priority_normal, MajesticIcons.remove, colors.primarySoft, colors.onPrimarySoft)
        TaskPriority.LOW -> TaskLook(Res.string.task_priority_low, MajesticIcons.arrowDown, colors.surfaceSunken, colors.inkMuted)
    }
}

@Composable
private fun TaskState.look(): TaskLook {
    val colors = MajesticTheme.colors
    return when (this) {
        TaskState.PENDING -> TaskLook(Res.string.task_state_pending, MajesticIcons.schedule, colors.surfaceSunken, colors.inkMuted)
        TaskState.IN_PROGRESS -> TaskLook(Res.string.task_state_in_progress, MajesticIcons.timelapse, colors.primarySoft, colors.onPrimarySoft)
        TaskState.DONE -> TaskLook(Res.string.task_state_done, MajesticIcons.checkCircle, colors.successSoft, colors.success)
        TaskState.NOT_DONE -> TaskLook(Res.string.task_state_not_done, MajesticIcons.visibilityOff, colors.warningSoft, colors.warning)
        TaskState.CANCELLED -> TaskLook(Res.string.task_state_cancelled, MajesticIcons.block, colors.surfaceSunken, colors.inkMuted)
    }
}
