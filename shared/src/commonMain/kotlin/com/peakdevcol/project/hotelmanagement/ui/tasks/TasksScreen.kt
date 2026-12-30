package com.peakdevcol.project.hotelmanagement.ui.tasks

import com.peakdevcol.project.hotelmanagement.resources.task_take
import com.peakdevcol.project.hotelmanagement.resources.task_assign
import com.peakdevcol.project.hotelmanagement.resources.home_tasks_unassigned
import com.peakdevcol.project.hotelmanagement.resources.home_tasks_urgent
import com.peakdevcol.project.hotelmanagement.domain.model.seesEveryTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskRowAction
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListDivider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FilterSegments
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import org.jetbrains.compose.resources.pluralStringResource
import androidx.compose.runtime.key
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.tasks_filter_urgent
import com.peakdevcol.project.hotelmanagement.ui.lostitems.RegisterLostItemSheet
import com.peakdevcol.project.hotelmanagement.resources.tasks_filter_all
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

/** From [MajesticSizes.twoColumnsWidth] on, the detail goes beside the list; with less room, over it. */
@Composable
fun TasksContent(state: TasksState, onIntent: (TasksIntent) -> Unit, onBack: (() -> Unit)? = null) {
    val wide = LocalWideWindow.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val detailBeside = maxWidth >= MajesticSizes.twoColumnsWidth
        LaunchedEffect(detailBeside) { onIntent(TasksIntent.PlaceDetail(beside = detailBeside)) }
        Scaffold(
            topBar = { TasksTopBar(state = state, showsSummary = detailBeside, showsReport = wide && state.canReport, onIntent = onIntent, onBack = onBack) },
            floatingActionButton = {
                if (!wide && state.canReport) {
                    MajesticFloatingActionButton(text = stringResource(Res.string.tasks_report), icon = MajesticIcons.maintenance, onClick = { onIntent(TasksIntent.ReportDamage()) })
                }
            },
            snackbarHost = { AppMessagesHost() },
            containerColor = MajesticTheme.colors.surface,
        ) { padding ->
            TaskBoardBody(
                state = state,
                detailBeside = detailBeside,
                onIntent = onIntent,
                // Room for the floating button, so it never covers the last task.
                bottomClearance = if (!wide && state.canReport) MajesticSizes.floatingActionButtonClearance else MajesticSpacing.space4,
                modifier = Modifier.padding(padding),
            )
        }
        if (!detailBeside) state.openTask?.let { listing -> TaskDetailSheet(listing = listing, state = state, onIntent = onIntent) }
    }
    state.form?.let { form -> TaskFormSheet(form = form, state = state, onIntent = onIntent) }
    val photo = state.loadedPhoto
    if (state.isViewingPhoto && photo != null) TaskPhotoViewer(photo = photo, onDismiss = { onIntent(TasksIntent.ClosePhoto) })
    val blockForm = state.form as? TaskForm.Block
    val today = state.today
    val pickingDay = state.pickingBlockDay
    if (pickingDay != null && blockForm != null && today != null) BlockDayDialog(blockForm, pickingDay, today, onIntent)
}

@Composable
private fun TasksTopBar(state: TasksState, showsSummary: Boolean, showsReport: Boolean, onIntent: (TasksIntent) -> Unit, onBack: (() -> Unit)?) {
    MajesticTopBar(
        title = stringResource(Res.string.nav_tasks),
        subtitle = if (showsSummary) state.summary() else null,
        onBack = onBack,
    ) {
        if (showsReport) {
            MajesticButton(
                text = stringResource(Res.string.tasks_report),
                onClick = { onIntent(TasksIntent.ReportDamage()) },
                style = ButtonStyle.Tonal,
                icon = MajesticIcons.maintenance,
                modifier = Modifier.padding(end = MajesticSpacing.space3),
            )
        }
    }
}

/** "1 urgente · 3 sin asignar", with only what there is. */
@Composable
private fun TasksState.summary(): String? {
    val urgent = board.urgentNotStarted.size
    val free = board.tasks.count { it.task.isFree }
    return listOfNotNull(
        pluralStringResource(Res.plurals.home_tasks_urgent, urgent, urgent).takeIf { urgent > 0 },
        pluralStringResource(Res.plurals.home_tasks_unassigned, free, free).takeIf { free > 0 },
    ).joinToString(" · ").ifEmpty { null }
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
private fun TaskBoardBody(state: TasksState, detailBeside: Boolean, onIntent: (TasksIntent) -> Unit, bottomClearance: Dp, modifier: Modifier = Modifier) {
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
        else -> Column(modifier = modifier.fillMaxSize()) {
            if (state.showsFilter) {
                TaskFilters(
                    state = state,
                    showsCounts = detailBeside,
                    onIntent = onIntent,
                    modifier = Modifier.padding(horizontal = MajesticSpacing.space4, vertical = MajesticSpacing.space2),
                )
            }
            Row(modifier = Modifier.weight(1f)) {
                TaskList(state = state, onIntent = onIntent, bottomClearance = bottomClearance, modifier = Modifier.weight(1f))
                if (detailBeside) {
                    Column(
                        modifier = Modifier
                            .width(MajesticSizes.listPane)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(end = MajesticSpacing.space4, bottom = MajesticSpacing.space4),
                        verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
                    ) {
                        TaskDetailPane(state = state, onIntent = onIntent)
                    }
                }
            }
        }
    }
}

/** What the list shows: every task, the urgent ones nobody has started, or one kind. */
private sealed interface TaskFilter {
    data object All : TaskFilter
    data object Urgent : TaskFilter
    data class Kind(val kind: TaskKind) : TaskFilter
}

/** For who sees cleaning and maintenance, reception and the administrators, and for anyone while there is an urgent one. */
@Composable
private fun TaskFilters(state: TasksState, showsCounts: Boolean, onIntent: (TasksIntent) -> Unit, modifier: Modifier = Modifier) {
    FilterSegments(
        options = listOfNotNull(TaskFilter.All, TaskFilter.Urgent.takeIf { state.offersUrgent }) + state.kindsToFilter.map(TaskFilter::Kind),
        selected = if (state.urgentOnly) TaskFilter.Urgent else state.kindFilter?.let(TaskFilter::Kind) ?: TaskFilter.All,
        onSelect = { filter ->
            when (filter) {
                TaskFilter.All -> onIntent(TasksIntent.SelectKind(null))
                TaskFilter.Urgent -> onIntent(TasksIntent.SelectUrgent)
                is TaskFilter.Kind -> onIntent(TasksIntent.SelectKind(filter.kind))
            }
        },
        label = { filter ->
            val name = when (filter) {
                TaskFilter.All -> stringResource(Res.string.tasks_filter_all)
                TaskFilter.Urgent -> stringResource(Res.string.tasks_filter_urgent)
                is TaskFilter.Kind -> stringResource(filter.kind.label())
            }
            if (showsCounts) "$name ${state.countOf(filter)}" else name
        },
        modifier = modifier,
    )
}

private fun TasksState.countOf(filter: TaskFilter): Int = when (filter) {
    TaskFilter.All -> countOf(kind = null)
    TaskFilter.Urgent -> board.urgentNotStarted.size
    is TaskFilter.Kind -> countOf(filter.kind)
}

@Composable
private fun TaskList(state: TasksState, onIntent: (TasksIntent) -> Unit, bottomClearance: Dp, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = MajesticSpacing.space4, end = MajesticSpacing.space4, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
    ) {
        items(state.groups, key = { (group, _) -> group.name }) { (group, listings) ->
            Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
                SectionLabel(text = "${stringResource(group.title())} · ${listings.size}", modifier = Modifier.padding(top = MajesticSpacing.space2))
                ListGroup {
                    listings.forEachIndexed { index, listing ->
                        key(listing.task.id) {
                            if (index > 0) ListDivider()
                            BoardTaskRow(listing = listing, state = state, onIntent = onIntent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardTaskRow(listing: TaskListing, state: TasksState, onIntent: (TasksIntent) -> Unit) {
    val task = listing.task
    TaskRow(
        title = listing.rowTitle(viewerSeesEveryTask = state.board.user?.seesEveryTask == true),
        supporting = listing.rowSupporting(state),
        icon = task.kind.icon(),
        state = task.state,
        tone = listing.rowTone(state),
        action = listing.rowAction(state, onIntent),
        selected = state.detailBeside && task.id == state.openTaskId,
        onClick = { onIntent(TasksIntent.OpenTask(task.id)) },
    )
}

/** RF-TAR-02 and RF-TAR-03: reception and the administrators assign a free task; who does it takes it. */
@Composable
private fun TaskListing.rowAction(state: TasksState, onIntent: (TasksIntent) -> Unit): TaskRowAction? {
    if (!task.isFree) return null
    val actions = state.actionsOf(this)
    val enabled = state.workingTaskId == null
    return when {
        TaskAction.ASSIGN in actions -> TaskRowAction(
            text = stringResource(Res.string.task_assign),
            onClick = { onIntent(TasksIntent.Open(TasksRequest.Assign(task.id))) },
            enabled = enabled,
        )
        TaskAction.TAKE in actions -> TaskRowAction(text = stringResource(Res.string.task_take), onClick = { onIntent(TasksIntent.Take(task.id)) }, enabled = enabled)
        else -> null
    }
}
