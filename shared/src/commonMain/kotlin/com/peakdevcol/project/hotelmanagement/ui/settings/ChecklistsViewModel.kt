package com.peakdevcol.project.hotelmanagement.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.CHECKLIST_TYPES
import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistTemplates
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_CHECKLIST_ITEMS
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_CHECKLIST_TEXT_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.SettingsError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveChecklistTemplatesUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveChecklistUseCase
import com.peakdevcol.project.hotelmanagement.ui.ScreenListeners
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The lists of the cleanings as they are being written, by kind, so changing tab loses nothing. */
data class ChecklistsState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val templates: ChecklistTemplates = ChecklistTemplates(),
    val type: TaskType = CHECKLIST_TYPES.first(),
    val drafts: Map<TaskType, List<ChecklistItem>> = emptyMap(),
    val showError: Boolean = false,
    val isSaving: Boolean = false,
) {
    val items: List<ChecklistItem> get() = drafts[type] ?: templates.itemsFor(type)

    val hasChanges: Boolean get() = items != templates.itemsFor(type)

    val canAdd: Boolean get() = items.size < MAX_CHECKLIST_ITEMS
}

sealed interface ChecklistsIntent {
    data class SelectType(val type: TaskType) : ChecklistsIntent
    data class TextChange(val index: Int, val text: String) : ChecklistsIntent
    data class RequiredChange(val index: Int, val required: Boolean) : ChecklistsIntent
    data object Add : ChecklistsIntent
    data class Remove(val index: Int) : ChecklistsIntent
    data class MoveUp(val index: Int) : ChecklistsIntent
    data class MoveDown(val index: Int) : ChecklistsIntent
    data object Save : ChecklistsIntent
    data object Discard : ChecklistsIntent
}

sealed interface ChecklistsEffect {
    data object Saved : ChecklistsEffect
    data class Failed(val error: SettingsError) : ChecklistsEffect
}

/** RF-LIM-04 with decisions 1A, 2A and 5A of the second PR of M15: an administrator writes the list of each kind of cleaning. */
class ChecklistsViewModel(
    observeTemplates: ObserveChecklistTemplatesUseCase,
    private val saveChecklist: SaveChecklistUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ChecklistsState())
    val state: StateFlow<ChecklistsState> = _state.asStateFlow()
    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)

    private val _effects = Channel<ChecklistsEffect>(Channel.BUFFERED)
    val effects: Flow<ChecklistsEffect> = _effects.receiveAsFlow()

    init {
        listeners.listen("templates") {
            observeTemplates()
                .catch { _state.update { it.copy(isLoading = false, loadFailed = true) } }
                .collect { templates -> _state.update { it.copy(isLoading = false, templates = templates) } }
        }
    }

    fun onIntent(intent: ChecklistsIntent) {
        when (intent) {
            is ChecklistsIntent.SelectType -> _state.update { it.copy(type = intent.type, showError = false) }
            is ChecklistsIntent.TextChange -> edit { items -> items.replaced(intent.index) { it.copy(text = intent.text.take(MAX_CHECKLIST_TEXT_LENGTH)) } }
            is ChecklistsIntent.RequiredChange -> edit { items -> items.replaced(intent.index) { it.copy(required = intent.required) } }
            ChecklistsIntent.Add -> if (_state.value.canAdd) edit { it + ChecklistItem("", required = false) }
            is ChecklistsIntent.Remove -> edit { items -> items.filterIndexed { index, _ -> index != intent.index } }
            is ChecklistsIntent.MoveUp -> edit { it.swapped(intent.index, intent.index - 1) }
            is ChecklistsIntent.MoveDown -> edit { it.swapped(intent.index, intent.index + 1) }
            ChecklistsIntent.Save -> save()
            ChecklistsIntent.Discard -> _state.update { it.copy(drafts = it.drafts - it.type, showError = false) }
        }
    }

    private fun edit(change: (List<ChecklistItem>) -> List<ChecklistItem>) = _state.update { state ->
        state.copy(drafts = state.drafts + (state.type to change(state.items)), showError = false)
    }

    // A text left blank stays in the list with its error, so nothing is lost.
    private fun save() {
        val state = _state.value
        if (state.isSaving || !state.hasChanges) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val error = saveChecklist(state.type, state.items).exceptionOrNull()?.let { it as? SettingsError ?: SettingsError.Unknown }
            _state.update { current ->
                current.copy(
                    isSaving = false,
                    showError = error == SettingsError.InvalidChecklist,
                    drafts = if (error == null) current.drafts - state.type else current.drafts,
                    templates = if (error == null) ChecklistTemplates(current.templates.saved + (state.type to state.items.map { it.copy(text = it.text.trim()) })) else current.templates,
                )
            }
            when (error) {
                null -> _effects.send(ChecklistsEffect.Saved)
                SettingsError.InvalidChecklist -> Unit
                else -> _effects.send(ChecklistsEffect.Failed(error))
            }
        }
    }

    private fun List<ChecklistItem>.replaced(index: Int, change: (ChecklistItem) -> ChecklistItem): List<ChecklistItem> =
        mapIndexed { position, item -> if (position == index) change(item) else item }

    private fun List<ChecklistItem>.swapped(from: Int, to: Int): List<ChecklistItem> {
        if (from !in indices || to !in indices) return this
        return toMutableList().apply { this[from] = this@swapped[to]; this[to] = this@swapped[from] }
    }
}
