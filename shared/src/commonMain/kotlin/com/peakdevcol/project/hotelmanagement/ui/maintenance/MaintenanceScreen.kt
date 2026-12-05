package com.peakdevcol.project.hotelmanagement.ui.maintenance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenancePlan
import com.peakdevcol.project.hotelmanagement.domain.model.PlanError
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.destination_room_number
import com.peakdevcol.project.hotelmanagement.resources.error_check_connection
import com.peakdevcol.project.hotelmanagement.resources.nav_maintenance
import com.peakdevcol.project.hotelmanagement.resources.plan_active
import com.peakdevcol.project.hotelmanagement.resources.plan_active_help
import com.peakdevcol.project.hotelmanagement.resources.plan_editor_edit
import com.peakdevcol.project.hotelmanagement.resources.plan_editor_new
import com.peakdevcol.project.hotelmanagement.resources.plan_every_days_label
import com.peakdevcol.project.hotelmanagement.resources.plan_pick_start
import com.peakdevcol.project.hotelmanagement.resources.plan_save
import com.peakdevcol.project.hotelmanagement.resources.plan_saved
import com.peakdevcol.project.hotelmanagement.resources.plan_scope_label
import com.peakdevcol.project.hotelmanagement.resources.plan_start
import com.peakdevcol.project.hotelmanagement.resources.plan_start_help
import com.peakdevcol.project.hotelmanagement.resources.plan_title
import com.peakdevcol.project.hotelmanagement.resources.plan_title_placeholder
import com.peakdevcol.project.hotelmanagement.resources.plans_empty_message
import com.peakdevcol.project.hotelmanagement.resources.plans_empty_title
import com.peakdevcol.project.hotelmanagement.resources.plans_error
import com.peakdevcol.project.hotelmanagement.resources.plans_new
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.resources.task_form_back
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListDivider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticFloatingActionButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIcon
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticSwitchRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTabs
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskSheet
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.AppMessagesHost
import com.peakdevcol.project.hotelmanagement.ui.main.DayDialog
import com.peakdevcol.project.hotelmanagement.ui.main.LocalAppMessages
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** RF-MAN-06, RF-TAR-08 and RF-TAR-09: only the administrators open it (P37). */
@Composable
fun MaintenanceScreen(onBack: (() -> Unit)? = null, viewModel: MaintenanceViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val messages = LocalAppMessages.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is MaintenanceEffect.Saved -> messages.show(getString(Res.string.plan_saved, effect.title))
                is MaintenanceEffect.Failed -> messages.show(getString(effect.error.message()))
            }
        }
    }

    MaintenanceContent(state = state, onIntent = viewModel::onIntent, onBack = onBack) { tab ->
        when (tab) {
            MaintenanceTab.PLANS -> MaintenancePlansContent(state = state, onIntent = viewModel::onIntent)
            // Each tab keeps its view model while the section is open, so going back to it reads nothing again.
            MaintenanceTab.HISTORY -> {
                val history: RoomHistoryViewModel = koinViewModel()
                val historyState by history.state.collectAsStateWithLifecycle()
                RoomHistoryContent(state = historyState, onIntent = history::onIntent)
            }
            MaintenanceTab.REPORTS -> {
                val report: MaintenanceReportViewModel = koinViewModel()
                val reportState by report.state.collectAsStateWithLifecycle()
                MaintenanceReportContent(state = reportState, onIntent = report::onIntent)
            }
        }
    }
}

/** Decision 1A of the fifth PR of M14: the three tabs, with [tabContent] drawing the one chosen. */
@Composable
fun MaintenanceContent(
    state: MaintenanceState,
    onIntent: (MaintenanceIntent) -> Unit,
    onBack: (() -> Unit)? = null,
    tabContent: @Composable (MaintenanceTab) -> Unit,
) {
    val wide = LocalWideWindow.current
    val offersNewPlan = state.tab == MaintenanceTab.PLANS && state.board.today != null
    Scaffold(
        topBar = {
            Column {
                MajesticTopBar(title = stringResource(Res.string.nav_maintenance), onBack = onBack) {
                    if (wide && offersNewPlan) {
                        MajesticButton(
                            text = stringResource(Res.string.plans_new),
                            onClick = { onIntent(MaintenanceIntent.NewPlan) },
                            icon = MajesticIcons.add,
                            modifier = Modifier.padding(end = MajesticSpacing.space3),
                        )
                    }
                }
                MajesticTabs(
                    tabs = MaintenanceTab.entries.map { stringResource(it.title()) },
                    selectedIndex = state.tab.ordinal,
                    onSelect = { index -> onIntent(MaintenanceIntent.SelectTab(MaintenanceTab.entries[index])) },
                    modifier = Modifier.padding(horizontal = MajesticSpacing.space4),
                )
            }
        },
        floatingActionButton = {
            if (!wide && offersNewPlan) {
                MajesticFloatingActionButton(text = stringResource(Res.string.plans_new), icon = MajesticIcons.add, onClick = { onIntent(MaintenanceIntent.NewPlan) })
            }
        },
        snackbarHost = { AppMessagesHost() },
        containerColor = MajesticTheme.colors.surface,
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) { tabContent(state.tab) }
    }
    state.editor?.let { editor -> PlanEditorSheet(editor = editor, state = state, onIntent = onIntent) }
    val editor = state.editor
    if (state.isPickingStart && editor != null) {
        DayDialog(
            day = editor.startDate,
            title = Res.string.plan_pick_start,
            onConfirm = { onIntent(MaintenanceIntent.StartChosen(it)) },
            onDismiss = { onIntent(MaintenanceIntent.DismissStart) },
            firstSelectableDay = state.board.today,
        )
    }
}

/** RF-MAN-06: the plans, the active ones first, each with how often, where and when it is due next. */
@Composable
fun MaintenancePlansContent(state: MaintenanceState, onIntent: (MaintenanceIntent) -> Unit, modifier: Modifier = Modifier) {
    val wide = LocalWideWindow.current
    when {
        state.isLoading -> MajesticLoading(modifier)
        state.loadFailed -> EmptyState(
            icon = MajesticIcons.error,
            title = stringResource(Res.string.plans_error),
            message = stringResource(Res.string.error_check_connection),
            actionText = stringResource(Res.string.retry),
            onAction = { onIntent(MaintenanceIntent.Retry) },
            modifier = modifier,
        )
        state.board.plans.isEmpty() -> EmptyState(
            icon = MajesticIcons.timelapse,
            title = stringResource(Res.string.plans_empty_title),
            message = stringResource(Res.string.plans_empty_message),
            modifier = modifier,
        )
        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            // Room for the floating button, so it never covers the last plan.
            contentPadding = PaddingValues(
                start = MajesticSpacing.space4,
                end = MajesticSpacing.space4,
                top = MajesticSpacing.space4,
                bottom = if (wide) MajesticSpacing.space4 else MajesticSizes.floatingActionButtonClearance,
            ),
        ) {
            item(key = "plans") {
                ListGroup(modifier = Modifier.widthIn(max = MajesticSizes.content)) {
                    state.board.plans.forEachIndexed { index, plan ->
                        if (index > 0) ListDivider()
                        PlanRow(plan = plan, state = state, onIntent = onIntent)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanRow(plan: MaintenancePlan, state: MaintenanceState, onIntent: (MaintenanceIntent) -> Unit) {
    ListRow(
        title = plan.title,
        subtitle = plan.summary(state.board),
        trailing = { MajesticIcon(icon = MajesticIcons.chevronRight, contentDescription = null, tint = MajesticTheme.colors.inkMuted) },
        onClick = { onIntent(MaintenanceIntent.EditPlan(plan.id)) },
    )
}

@Composable
private fun PlanEditorSheet(editor: PlanEditor, state: MaintenanceState, onIntent: (MaintenanceIntent) -> Unit) {
    TaskSheet(
        title = stringResource(if (editor.isNew) Res.string.plan_editor_new else Res.string.plan_editor_edit),
        onDismiss = { onIntent(MaintenanceIntent.CloseEditor) },
        asDialog = LocalWideWindow.current,
    ) {
        PlanEditorFields(editor = editor, state = state, onIntent = onIntent)
    }
}

/** RF-MAN-06: what to do, in which rooms, every how many days and from which day. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanEditorFields(editor: PlanEditor, state: MaintenanceState, onIntent: (MaintenanceIntent) -> Unit) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    MajesticTextField(
        value = editor.title,
        onValueChange = { onIntent(MaintenanceIntent.TitleChange(it)) },
        label = stringResource(Res.string.plan_title),
        placeholder = stringResource(Res.string.plan_title_placeholder),
        error = editor.error.takeIf { it == PlanError.BlankTitle }?.let { stringResource(it.message()) },
        singleLine = false,
        modifier = Modifier.fillMaxWidth(),
    )
    MajesticTextField(
        value = editor.everyDaysText,
        onValueChange = { onIntent(MaintenanceIntent.EveryDaysChange(it)) },
        label = stringResource(Res.string.plan_every_days_label),
        error = editor.error.takeIf { it == PlanError.InvalidEveryDays }?.let { stringResource(it.message()) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
    )
    FieldLabel(text = stringResource(Res.string.plan_scope_label))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        PlanScopeKind.entries.forEach { kind ->
            MajesticChip(text = stringResource(kind.label()), selected = editor.scopeKind == kind, onClick = { onIntent(MaintenanceIntent.ScopeChange(kind)) })
        }
    }
    when (editor.scopeKind) {
        PlanScopeKind.ALL_ROOMS -> Unit
        PlanScopeKind.ROOM_TYPE -> FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            state.board.roomTypes.forEach { type ->
                MajesticChip(text = type.name, selected = editor.roomTypeId == type.id, onClick = { onIntent(MaintenanceIntent.RoomTypeChange(type.id)) })
            }
        }
        PlanScopeKind.SOME_ROOMS -> FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            state.board.rooms.forEach { room ->
                MajesticChip(text = room.number.toString(), selected = room.id in editor.roomIds, onClick = { onIntent(MaintenanceIntent.ToggleRoom(room.id)) })
            }
        }
    }
    if (editor.error == PlanError.NoRooms) {
        Text(text = stringResource(PlanError.NoRooms.message()), style = typography.caption, color = colors.danger)
    }
    Column {
        MajesticButton(
            text = stringResource(Res.string.plan_start, formatWeekday(editor.startDate)),
            onClick = { onIntent(MaintenanceIntent.PickStart) },
            style = ButtonStyle.Outline,
            icon = MajesticIcons.calendar,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(if (editor.error == PlanError.InvalidStart) PlanError.InvalidStart.message() else Res.string.plan_start_help),
            style = typography.caption,
            color = if (editor.error == PlanError.InvalidStart) colors.danger else colors.inkMuted,
            modifier = Modifier.padding(top = MajesticSpacing.space1),
        )
    }
    if (!editor.isNew) {
        MajesticSwitchRow(
            title = stringResource(Res.string.plan_active),
            help = stringResource(Res.string.plan_active_help),
            checked = editor.active,
            onCheckedChange = { onIntent(MaintenanceIntent.ActiveChange(it)) },
        )
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2, Alignment.End)) {
        MajesticButton(text = stringResource(Res.string.task_form_back), onClick = { onIntent(MaintenanceIntent.CloseEditor) }, style = ButtonStyle.Text)
        MajesticButton(
            text = stringResource(Res.string.plan_save),
            onClick = { onIntent(MaintenanceIntent.Save) },
            enabled = !state.isSaving,
            loading = state.isSaving,
        )
    }
}
