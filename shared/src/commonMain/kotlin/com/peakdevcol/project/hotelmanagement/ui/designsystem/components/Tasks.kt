package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.task_state_not_done
import com.peakdevcol.project.hotelmanagement.resources.task_arrival_today
import com.peakdevcol.project.hotelmanagement.resources.task_block_pending
import com.peakdevcol.project.hotelmanagement.resources.task_blocked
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
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticRadius
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The narrowest a [TaskCard] gets: lists of tasks are built with columns of at least this width. */
val TaskCardMinWidth: Dp = 300.dp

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

/** RF-MAN-03: the room of the task is blocked, so nobody reserves it. */
@Composable
fun TaskBlockedBadge(modifier: Modifier = Modifier) {
    val colors = MajesticTheme.colors
    Badge(stringResource(Res.string.task_blocked), MajesticIcons.block, colors.surfaceSunken, colors.inkMuted, modifier)
}

/** Decision 3A of the third PR of M14: the block waits for reception to move the guests. */
@Composable
fun TaskBlockPendingBadge(modifier: Modifier = Modifier) {
    val colors = MajesticTheme.colors
    Badge(stringResource(Res.string.task_block_pending), MajesticIcons.block, Color.Transparent, colors.warning, modifier, outlined = true)
}

/**
 * A task of the list (RF-TAR-01), to find it and open it with one touch: the room first, with the
 * priority beside it; then what it is about, its description in up to two lines, who has it and
 * how long ago it was reported, and its state. [highlighted] marks an urgent one with the color of
 * danger (RF-MAN-02), [late] one that did not start in time, and [selected] the one open beside the list.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskCard(
    room: String,
    title: String,
    description: String,
    priority: TaskPriority,
    state: TaskState,
    meta: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPendingToSend: Boolean = false,
    late: Boolean = false,
    highlighted: Boolean = false,
    blocked: Boolean = false,
    blockPending: Boolean = false,
    arrivingToday: Boolean = false,
    selected: Boolean = false,
) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    val border = when {
        selected -> BorderStroke(2.dp, colors.primary)
        highlighted -> BorderStroke(2.dp, colors.danger)
        else -> BorderStroke(1.dp, colors.line)
    }
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(MajesticRadius.large),
        color = colors.surfaceRaised,
        contentColor = colors.ink,
        border = border,
    ) {
        Column(modifier = Modifier.padding(MajesticSpacing.space4), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3)) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
                ) {
                    MajesticIcon(icon = MajesticIcons.room, contentDescription = null, tint = colors.inkMuted, size = 22.dp)
                    Text(text = room, style = typography.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TaskPriorityBadge(priority)
            }
            Text(text = title, style = typography.label, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (description.isNotBlank()) {
                Text(text = description, style = typography.body, color = colors.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            // On their own line, so on a narrow phone with large text they never squeeze the room.
            if (isPendingToSend || late || blocked || blockPending || arrivingToday) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1)) {
                    if (arrivingToday) TaskArrivalBadge()
                    if (late) TaskLateBadge()
                    if (blocked) TaskBlockedBadge()
                    if (blockPending) TaskBlockPendingBadge()
                    if (isPendingToSend) PendingToSendBadge()
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = MajesticSpacing.space2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
            ) {
                Text(text = meta, style = typography.caption, color = colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                TaskStateBadge(state)
            }
        }
    }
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
