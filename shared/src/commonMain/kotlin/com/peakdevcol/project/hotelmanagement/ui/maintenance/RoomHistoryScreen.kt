package com.peakdevcol.project.hotelmanagement.ui.maintenance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.RoomHistoryEntry
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.formatBogotaDateTime
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.destination_room_number
import com.peakdevcol.project.hotelmanagement.resources.error_check_connection
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.resources.room_history_cancelled
import com.peakdevcol.project.hotelmanagement.resources.room_history_change_room
import com.peakdevcol.project.hotelmanagement.resources.room_history_cost
import com.peakdevcol.project.hotelmanagement.resources.room_history_done_by
import com.peakdevcol.project.hotelmanagement.resources.room_history_due
import com.peakdevcol.project.hotelmanagement.resources.room_history_empty_message
import com.peakdevcol.project.hotelmanagement.resources.room_history_empty_title
import com.peakdevcol.project.hotelmanagement.resources.room_history_error
import com.peakdevcol.project.hotelmanagement.resources.room_history_more
import com.peakdevcol.project.hotelmanagement.resources.room_history_pick
import com.peakdevcol.project.hotelmanagement.resources.room_history_pick_help
import com.peakdevcol.project.hotelmanagement.resources.room_history_reported
import com.peakdevcol.project.hotelmanagement.resources.room_history_title
import com.peakdevcol.project.hotelmanagement.resources.room_history_work
import com.peakdevcol.project.hotelmanagement.ui.currentorders.employeeNameOrUnknown
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AmountRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskPriorityBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskStateBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.AppMessagesHost
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** RF-TAR-08: the history of one room, opened from its tile on the board. */
@Composable
fun RoomHistoryScreen(roomId: String, onBack: () -> Unit, viewModel: RoomHistoryViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(roomId) { viewModel.onIntent(RoomHistoryIntent.SelectRoom(roomId)) }
    val room = state.room
    Scaffold(
        topBar = {
            MajesticTopBar(
                title = room?.let { stringResource(Res.string.room_history_title, stringResource(Res.string.destination_room_number, it.number)) }.orEmpty(),
                onBack = onBack,
            )
        },
        snackbarHost = { AppMessagesHost() },
        containerColor = MajesticTheme.colors.surface,
    ) { padding ->
        RoomHistoryContent(state = state, onIntent = viewModel::onIntent, canChangeRoom = false, modifier = Modifier.padding(padding))
    }
}

/**
 * RF-TAR-08 with decision 5A of the fifth PR of M14: the room to look at and its tasks, from the
 * newest. In "Mantenimiento" the room can be changed; from the board it comes chosen.
 */
@Composable
fun RoomHistoryContent(state: RoomHistoryState, onIntent: (RoomHistoryIntent) -> Unit, modifier: Modifier = Modifier, canChangeRoom: Boolean = true) {
    if (state.roomId == null) {
        RoomPicker(state = state, onIntent = onIntent, modifier = modifier)
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(MajesticSpacing.space4),
        verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
    ) {
        if (canChangeRoom) {
            item(key = "room") { ChosenRoom(state = state, onIntent = onIntent) }
        }
        items(state.entries, key = { it.task.id }) { entry ->
            HistoryEntryCard(entry = entry, modifier = Modifier.widthIn(max = MajesticSizes.content))
        }
        item(key = "end") { HistoryEnd(state = state, onIntent = onIntent) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomPicker(state: RoomHistoryState, onIntent: (RoomHistoryIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(MajesticSpacing.space4),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SectionCard(
            title = stringResource(Res.string.room_history_pick),
            help = stringResource(Res.string.room_history_pick_help),
            modifier = Modifier.widthIn(max = MajesticSizes.content),
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
                state.rooms.forEach { room ->
                    MajesticChip(text = room.number.toString(), selected = false, onClick = { onIntent(RoomHistoryIntent.SelectRoom(room.id)) })
                }
            }
        }
    }
}

@Composable
private fun ChosenRoom(state: RoomHistoryState, onIntent: (RoomHistoryIntent) -> Unit) {
    Row(
        modifier = Modifier.widthIn(max = MajesticSizes.content).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
    ) {
        Text(
            text = state.room?.let { stringResource(Res.string.destination_room_number, it.number) }.orEmpty(),
            style = MajesticTheme.typography.title,
            color = MajesticTheme.colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        MajesticButton(text = stringResource(Res.string.room_history_change_room), onClick = { onIntent(RoomHistoryIntent.ChangeRoom) }, style = ButtonStyle.Text)
    }
}

/** A task of the history: what it was, how it ended, who reported it, who did it and what it cost. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryEntryCard(entry: RoomHistoryEntry, modifier: Modifier = Modifier) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    val task = entry.task
    SectionCard(modifier = modifier) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            TaskStateBadge(task.state)
            TaskPriorityBadge(task.priority)
        }
        Text(text = task.historyTitle(), style = typography.bodyLarge, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(text = task.description, style = typography.body, color = colors.ink, maxLines = 4, overflow = TextOverflow.Ellipsis)
        val reported = task.createdAt?.let(::formatBogotaDateTime).orEmpty()
        val reportedLine = task.dueDate?.let { stringResource(Res.string.room_history_due, formatWeekday(it)) }
            ?: stringResource(Res.string.room_history_reported, employeeNameOrUnknown(entry.reportedByName), reported)
        Text(text = reportedLine, style = typography.caption, color = colors.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        task.resolution?.let { resolution ->
            Text(text = stringResource(Res.string.room_history_work, resolution.work), style = typography.body, color = colors.ink, maxLines = 4, overflow = TextOverflow.Ellipsis)
            val doneBy = task.provider?.name ?: employeeNameOrUnknown(entry.assignedToName)
            Text(text = stringResource(Res.string.room_history_done_by, doneBy, resolution.minutes), style = typography.caption, color = colors.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            resolution.cost?.let { cost -> AmountRow(label = stringResource(Res.string.room_history_cost), amount = cost) }
        }
        task.cancelReason?.takeIf { task.state == TaskState.CANCELLED }?.let { reason ->
            Text(text = stringResource(Res.string.room_history_cancelled, reason), style = typography.body, color = colors.inkMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun HistoryEnd(state: RoomHistoryState, onIntent: (RoomHistoryIntent) -> Unit) {
    val modifier = Modifier.widthIn(max = MajesticSizes.content).fillMaxWidth()
    when {
        state.loadFailed -> Banner(
            tone = BannerTone.Danger,
            title = stringResource(Res.string.room_history_error),
            message = stringResource(Res.string.error_check_connection),
            actionText = stringResource(Res.string.retry),
            onAction = { onIntent(RoomHistoryIntent.Retry) },
            modifier = modifier,
        )
        state.isLoading && state.entries.isEmpty() -> MajesticLoading(modifier)
        state.entries.isEmpty() -> EmptyState(
            icon = MajesticIcons.timelapse,
            title = stringResource(Res.string.room_history_empty_title),
            message = stringResource(Res.string.room_history_empty_message),
            modifier = modifier,
        )
        state.hasMore -> MajesticButton(
            text = stringResource(Res.string.room_history_more),
            onClick = { onIntent(RoomHistoryIntent.LoadMore) },
            style = ButtonStyle.Outline,
            loading = state.isLoading,
            enabled = !state.isLoading,
            modifier = modifier,
        )
    }
}
