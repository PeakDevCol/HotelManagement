package com.peakdevcol.project.hotelmanagement.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.TaskGroup
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.tasks_filter_urgent
import com.peakdevcol.project.hotelmanagement.ui.lostitems.RegisterLostItemSheet
import com.peakdevcol.project.hotelmanagement.resources.tasks_filter_all
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ScrollingChipRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.resources.task_block_requested
import com.peakdevcol.project.hotelmanagement.resources.error_check_connection
import com.peakdevcol.project.hotelmanagement.resources.nav_tasks
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.resources.task_done
import com.peakdevcol.project.hotelmanagement.resources.tasks_empty_message
import com.peakdevcol.project.hotelmanagement.resources.tasks_empty_title
import com.peakdevcol.project.hotelmanagement.resources.tasks_error
import com.peakdevcol.project.hotelmanagement.resources.tasks_report
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticFloatingActionButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskCardMinWidth
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.AppMessagesHost
import com.peakdevcol.project.hotelmanagement.ui.main.LocalAppMessages
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import com.peakdevcol.project.hotelmanagement.resources.task_block_pick_from
import com.peakdevcol.project.hotelmanagement.resources.task_block_pick_until
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_BLOCK_NIGHTS
import com.peakdevcol.project.hotelmanagement.ui.main.DayDialog

/**
 * RF-TAR-01: the open tasks, live, grouped by whether they are the employee's, free or someone
 * else's. [onBack] is the arrow back to "Más", when the section was opened from there on the phone.
 * [request] is what another screen asked to open here, once.
 */
@Composable
fun TasksScreen(
    onBack: (() -> Unit)? = null,
    request: TasksRequest? = null,
    onRequestTaken: () -> Unit = {},
    viewModel: TasksViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val messages = LocalAppMessages.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is TasksEffect.Done -> messages.show(
                    effect.roomNumber?.let { getString(effect.action.doneMessage(), it) } ?: getString(Res.string.task_done),
                )
                is TasksEffect.Failed -> messages.show(getString(effect.error.message()))
                TasksEffect.BlockRequested -> messages.show(getString(Res.string.task_block_requested))
                is TasksEffect.PhotoFailed -> messages.show(getString(effect.error.message()))
            }
        }
    }

    LaunchedEffect(viewModel, request) {
        if (request != null) {
            viewModel.onIntent(TasksIntent.Open(request))
            onRequestTaken()
        }
    }

    TasksContent(state = state, onIntent = viewModel::onIntent, onBack = onBack)
    state.lostItemRoomNumber?.let { number -> RegisterLostItemSheet(roomNumber = number, onClose = { viewModel.onIntent(TasksIntent.CloseLostItem) }) }
    if (state.isReporting) {
        ReportDamageSheet(roomNumber = state.reportRoomNumber, onClose = { viewModel.onIntent(TasksIntent.CloseReport) })
    }
}

@Composable
fun TasksContent(state: TasksState, onIntent: (TasksIntent) -> Unit, onBack: (() -> Unit)? = null) {
    val wide = LocalWideWindow.current
    Scaffold(
        topBar = {
            MajesticTopBar(title = stringResource(Res.string.nav_tasks), onBack = onBack) {
                if (wide && state.canReport) {
                    MajesticButton(
                        text = stringResource(Res.string.tasks_report),
                        onClick = { onIntent(TasksIntent.ReportDamage()) },
                        icon = MajesticIcons.maintenance,
                        modifier = Modifier.padding(end = MajesticSpacing.space3),
                    )
                }
            }
        },
        floatingActionButton = {
            if (!wide && state.canReport) {
                MajesticFloatingActionButton(text = stringResource(Res.string.tasks_report), icon = MajesticIcons.maintenance, onClick = { onIntent(TasksIntent.ReportDamage()) })
            }
        },
        snackbarHost = { AppMessagesHost() },
        containerColor = MajesticTheme.colors.surface,
    ) { padding ->
        TaskList(
            state = state,
            onIntent = onIntent,
            // Room for the floating button, so it never covers the last task.
            bottomClearance = if (!wide && state.canReport) MajesticSizes.floatingActionButtonClearance else MajesticSpacing.space4,
            modifier = Modifier.padding(padding),
        )
    }
    state.openTask?.let { listing -> TaskDetailSheet(listing = listing, state = state, onIntent = onIntent) }
    state.form?.let { form -> TaskFormSheet(form = form, state = state, onIntent = onIntent) }
    val photo = state.loadedPhoto
    if (state.isViewingPhoto && photo != null) TaskPhotoViewer(photo = photo, onDismiss = { onIntent(TasksIntent.ClosePhoto) })
    val blockForm = state.form as? TaskForm.Block
    val today = state.today
    val pickingDay = state.pickingBlockDay
    if (pickingDay != null && blockForm != null && today != null) BlockDayDialog(blockForm, pickingDay, today, onIntent)
}

// Item 8 of the review of 2026-12-21: the first night from today, and the end from the night after it, up to 30 nights.
@Composable
private fun BlockDayDialog(form: TaskForm.Block, picking: BlockDay, today: CalendarDate, onIntent: (TasksIntent) -> Unit) {
    val firstEnd = form.from.plusDays(1)
    DayDialog(
        day = if (picking == BlockDay.FROM) form.from else form.until ?: firstEnd,
        title = if (picking == BlockDay.FROM) Res.string.task_block_pick_from else Res.string.task_block_pick_until,
        onConfirm = { onIntent(TasksIntent.BlockDayChosen(it)) },
        onDismiss = { onIntent(TasksIntent.DismissBlockDay) },
        firstSelectableDay = if (picking == BlockDay.FROM) today else firstEnd,
        lastSelectableDay = if (picking == BlockDay.FROM) null else form.from.plusDays(MAX_BLOCK_NIGHTS.toLong()),
    )
}

@Composable
private fun TaskList(state: TasksState, onIntent: (TasksIntent) -> Unit, bottomClearance: Dp, modifier: Modifier = Modifier) {
    when {
        state.isLoading -> MajesticLoading(modifier)
        state.loadFailed -> EmptyState(
            icon = MajesticIcons.error,
            title = stringResource(Res.string.tasks_error),
            message = stringResource(Res.string.error_check_connection),
            actionText = stringResource(Res.string.retry),
            onAction = { onIntent(TasksIntent.Retry) },
            modifier = modifier,
        )
        state.groups.isEmpty() && state.kindFilter == null -> EmptyState(
            icon = MajesticIcons.maintenance,
            title = stringResource(Res.string.tasks_empty_title),
            message = stringResource(Res.string.tasks_empty_message),
            modifier = modifier,
        )
        else -> LazyVerticalGrid(
            columns = GridCells.Adaptive(TaskCardMinWidth),
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = MajesticSpacing.space4, end = MajesticSpacing.space4, top = MajesticSpacing.space2, bottom = bottomClearance),
            horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
        ) {
            if (state.showsFilter) {
                item(key = "kinds", span = { GridItemSpan(maxLineSpan) }) { KindFilter(state = state, onIntent = onIntent) }
            }
            state.groups.forEach { (group, listings) -> taskGroup(group, listings, state, onIntent) }
        }
    }
}

/** For who sees cleaning and maintenance, reception and the administrators, and for anyone who came to see the urgent ones. */
@Composable
private fun KindFilter(state: TasksState, onIntent: (TasksIntent) -> Unit) {
    ScrollingChipRow {
        MajesticChip(text = stringResource(Res.string.tasks_filter_all), selected = state.kindFilter == null && !state.urgentOnly, onClick = { onIntent(TasksIntent.SelectKind(null)) })
        if (state.urgentOnly) {
            MajesticChip(text = stringResource(Res.string.tasks_filter_urgent), selected = true, onClick = { onIntent(TasksIntent.SelectKind(null)) })
        }
        state.kinds.forEach { kind ->
            MajesticChip(text = stringResource(kind.label()), selected = state.kindFilter == kind, onClick = { onIntent(TasksIntent.SelectKind(kind)) })
        }
    }
}

// Prefixed, so a task id never takes the key of a heading.
private fun LazyGridScope.taskGroup(group: TaskGroup, listings: List<TaskListing>, state: TasksState, onIntent: (TasksIntent) -> Unit) {
    item(key = "group-${group.name}", span = { GridItemSpan(maxLineSpan) }) {
        SectionLabel(text = "${stringResource(group.title())} · ${listings.size}", modifier = Modifier.padding(top = MajesticSpacing.space2))
    }
    items(listings, key = { "task-${it.task.id}" }) { listing ->
        TaskCard(
            room = listing.roomLabel(),
            title = listing.title(),
            description = listing.summary(state.operationalToday),
            priority = listing.task.priority,
            state = listing.task.state,
            meta = listing.meta(state.now, viewerId = state.board.user?.id),
            isPendingToSend = listing.task.isPendingToSend,
            late = state.isLate(listing),
            // RF-MAN-02: an urgent task nobody has started stands out until someone does.
            highlighted = listing.task.priority == TaskPriority.URGENT && listing.task.state == TaskState.PENDING,
            blocked = listing.task.blockId != null,
            blockPending = listing.task.blockId == null && listing.task.blockRequest != null,
            arrivingToday = state.board.arrivesToday(listing.task),
            selected = listing.task.id == state.openTaskId,
            onClick = { onIntent(TasksIntent.OpenTask(listing.task.id)) },
        )
    }
}
