package com.peakdevcol.project.hotelmanagement.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.CHECKLIST_TYPES
import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistItem
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.checklists_add
import com.peakdevcol.project.hotelmanagement.resources.checklists_discard
import com.peakdevcol.project.hotelmanagement.resources.checklists_error
import com.peakdevcol.project.hotelmanagement.resources.checklists_hint
import com.peakdevcol.project.hotelmanagement.resources.checklists_item
import com.peakdevcol.project.hotelmanagement.resources.checklists_load_error
import com.peakdevcol.project.hotelmanagement.resources.checklists_move_down
import com.peakdevcol.project.hotelmanagement.resources.checklists_move_up
import com.peakdevcol.project.hotelmanagement.resources.checklists_remove
import com.peakdevcol.project.hotelmanagement.resources.checklists_required
import com.peakdevcol.project.hotelmanagement.resources.checklists_saved
import com.peakdevcol.project.hotelmanagement.resources.checklists_title
import com.peakdevcol.project.hotelmanagement.resources.error_check_connection
import com.peakdevcol.project.hotelmanagement.resources.save
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIconButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticSwitchRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTabs
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.AppMessagesHost
import com.peakdevcol.project.hotelmanagement.ui.main.LocalAppMessages
import com.peakdevcol.project.hotelmanagement.ui.tasks.label
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** RF-LIM-04: only the administrators open it, from Configuración. */
@Composable
fun ChecklistsScreen(onBack: () -> Unit, viewModel: ChecklistsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val messages = LocalAppMessages.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ChecklistsEffect.Saved -> messages.show(getString(Res.string.checklists_saved))
                is ChecklistsEffect.Failed -> messages.show(getString(Res.string.checklists_error))
            }
        }
    }

    ChecklistsContent(state = state, onIntent = viewModel::onIntent, onBack = onBack)
}

/** Decision 1A of the second PR of M15: one tab for each kind of cleaning, its points in order. */
@Composable
fun ChecklistsContent(state: ChecklistsState, onIntent: (ChecklistsIntent) -> Unit, onBack: (() -> Unit)? = null) {
    Scaffold(
        topBar = {
            Column {
                MajesticTopBar(title = stringResource(Res.string.checklists_title), onBack = onBack)
                MajesticTabs(
                    tabs = CHECKLIST_TYPES.map { stringResource(it.label()) },
                    selectedIndex = CHECKLIST_TYPES.indexOf(state.type),
                    onSelect = { index -> onIntent(ChecklistsIntent.SelectType(CHECKLIST_TYPES[index])) },
                    modifier = Modifier.padding(horizontal = MajesticSpacing.space4),
                )
            }
        },
        snackbarHost = { AppMessagesHost() },
        containerColor = MajesticTheme.colors.surface,
    ) { padding ->
        when {
            state.isLoading -> MajesticLoading(Modifier.padding(padding))
            state.loadFailed -> EmptyState(
                icon = MajesticIcons.error,
                title = stringResource(Res.string.checklists_load_error),
                message = stringResource(Res.string.error_check_connection),
                modifier = Modifier.padding(padding),
            )
            else -> Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier.widthIn(max = MajesticSizes.content).fillMaxWidth().verticalScroll(rememberScrollState()).padding(MajesticSpacing.space4),
                    verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
                ) {
                    Text(text = stringResource(Res.string.checklists_hint), style = MajesticTheme.typography.body, color = MajesticTheme.colors.inkMuted)
                    state.items.forEachIndexed { index, item -> ChecklistItemEditor(index = index, item = item, last = index == state.items.lastIndex, showError = state.showError, onIntent = onIntent) }
                    MajesticButton(
                        text = stringResource(Res.string.checklists_add),
                        onClick = { onIntent(ChecklistsIntent.Add) },
                        style = ButtonStyle.Outline,
                        icon = MajesticIcons.add,
                        enabled = state.canAdd,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (state.showError) {
                        Text(text = stringResource(Res.string.checklists_error), style = MajesticTheme.typography.caption, color = MajesticTheme.colors.danger)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2, Alignment.End)) {
                        MajesticButton(text = stringResource(Res.string.checklists_discard), onClick = { onIntent(ChecklistsIntent.Discard) }, style = ButtonStyle.Text, enabled = state.hasChanges && !state.isSaving)
                        MajesticButton(
                            text = stringResource(Res.string.save),
                            onClick = { onIntent(ChecklistsIntent.Save) },
                            enabled = state.hasChanges && !state.isSaving,
                            loading = state.isSaving,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistItemEditor(index: Int, item: ChecklistItem, last: Boolean, showError: Boolean, onIntent: (ChecklistsIntent) -> Unit) {
    SectionCard {
        MajesticTextField(
            value = item.text,
            onValueChange = { onIntent(ChecklistsIntent.TextChange(index, it)) },
            label = stringResource(Res.string.checklists_item, index + 1),
            error = if (showError && item.text.isBlank()) "" else null,
            singleLine = false,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            MajesticSwitchRow(
                title = stringResource(Res.string.checklists_required),
                checked = item.required,
                onCheckedChange = { onIntent(ChecklistsIntent.RequiredChange(index, it)) },
                modifier = Modifier.weight(1f),
            )
            MajesticIconButton(icon = MajesticIcons.arrowUp, contentDescription = stringResource(Res.string.checklists_move_up), onClick = { onIntent(ChecklistsIntent.MoveUp(index)) }, enabled = index > 0)
            MajesticIconButton(icon = MajesticIcons.arrowDown, contentDescription = stringResource(Res.string.checklists_move_down), onClick = { onIntent(ChecklistsIntent.MoveDown(index)) }, enabled = !last)
            MajesticIconButton(icon = MajesticIcons.delete, contentDescription = stringResource(Res.string.checklists_remove), onClick = { onIntent(ChecklistsIntent.Remove(index)) })
        }
    }
}
