package com.peakdevcol.project.hotelmanagement.ui.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_PLAN_TITLE_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenancePlan
import com.peakdevcol.project.hotelmanagement.domain.model.PlanBoard
import com.peakdevcol.project.hotelmanagement.domain.model.PlanError
import com.peakdevcol.project.hotelmanagement.domain.model.PlanScope
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveMaintenancePlansUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.PlanDraft
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveMaintenancePlanUseCase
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

/** Decision 1A of the fifth PR of M14: the tabs of "Mantenimiento". */
enum class MaintenanceTab {
    PLANS,
    HISTORY,
    REPORTS,
}

/** RF-MAN-06: the three ways to choose the rooms of a plan. */
enum class PlanScopeKind {
    ALL_ROOMS,
    ROOM_TYPE,
    SOME_ROOMS,
}

/** The plan being written. [error] is what the last attempt to save found wrong. */
data class PlanEditor(
    val planId: String? = null,
    val title: String = "",
    val scopeKind: PlanScopeKind = PlanScopeKind.ALL_ROOMS,
    val roomTypeId: String? = null,
    val roomIds: Set<String> = emptySet(),
    val everyDaysText: String = "",
    val startDate: CalendarDate,
    val active: Boolean = true,
    val error: PlanError? = null,
) {
    val isNew: Boolean get() = planId == null

    fun draft() = PlanDraft(
        id = planId,
        title = title,
        scope = when (scopeKind) {
            PlanScopeKind.ALL_ROOMS -> PlanScope.AllRooms
            PlanScopeKind.ROOM_TYPE -> PlanScope.OfType(roomTypeId.orEmpty())
            PlanScopeKind.SOME_ROOMS -> PlanScope.SomeRooms(roomIds)
        },
        everyDays = everyDaysText.toIntOrNull(),
        startDate = startDate,
        active = active,
    )
}

data class MaintenanceState(
    val tab: MaintenanceTab = MaintenanceTab.PLANS,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val board: PlanBoard = PlanBoard(),
    val editor: PlanEditor? = null,
    val isPickingStart: Boolean = false,
    val isSaving: Boolean = false,
)

sealed interface MaintenanceIntent {
    data class SelectTab(val tab: MaintenanceTab) : MaintenanceIntent
    data object NewPlan : MaintenanceIntent
    data class EditPlan(val planId: String) : MaintenanceIntent
    data class TitleChange(val text: String) : MaintenanceIntent
    data class ScopeChange(val kind: PlanScopeKind) : MaintenanceIntent
    data class RoomTypeChange(val roomTypeId: String) : MaintenanceIntent
    data class ToggleRoom(val roomId: String) : MaintenanceIntent
    data class EveryDaysChange(val text: String) : MaintenanceIntent
    data object PickStart : MaintenanceIntent
    data class StartChosen(val epochDay: Long) : MaintenanceIntent
    data object DismissStart : MaintenanceIntent
    data class ActiveChange(val active: Boolean) : MaintenanceIntent
    data object Save : MaintenanceIntent
    data object CloseEditor : MaintenanceIntent
    data object Retry : MaintenanceIntent
}

sealed interface MaintenanceEffect {
    data class Saved(val title: String) : MaintenanceEffect
    data class Failed(val error: PlanError) : MaintenanceEffect
}

/** RF-MAN-06 with decision 1A of the fifth PR of M14: the tabs of "Mantenimiento" and the plans, its first tab. */
class MaintenanceViewModel(
    private val observePlans: ObserveMaintenancePlansUseCase,
    private val savePlan: SaveMaintenancePlanUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(MaintenanceState())
    val state: StateFlow<MaintenanceState> = _state.asStateFlow()
    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)

    private val _effects = Channel<MaintenanceEffect>(Channel.BUFFERED)
    val effects: Flow<MaintenanceEffect> = _effects.receiveAsFlow()

    init {
        listenToPlans()
    }

    fun onIntent(intent: MaintenanceIntent) {
        when (intent) {
            is MaintenanceIntent.SelectTab -> _state.update { it.copy(tab = intent.tab) }
            MaintenanceIntent.NewPlan -> newPlan()
            is MaintenanceIntent.EditPlan -> editPlan(intent.planId)
            is MaintenanceIntent.TitleChange -> edit { it.copy(title = intent.text.take(MAX_PLAN_TITLE_LENGTH)) }
            is MaintenanceIntent.ScopeChange -> edit { it.copy(scopeKind = intent.kind) }
            is MaintenanceIntent.RoomTypeChange -> edit { it.copy(roomTypeId = intent.roomTypeId) }
            is MaintenanceIntent.ToggleRoom -> edit { it.copy(roomIds = if (intent.roomId in it.roomIds) it.roomIds - intent.roomId else it.roomIds + intent.roomId) }
            is MaintenanceIntent.EveryDaysChange -> edit { it.copy(everyDaysText = intent.text.filter(Char::isDigit).take(MAX_EVERY_DAYS_DIGITS)) }
            MaintenanceIntent.PickStart -> if (_state.value.editor != null) _state.update { it.copy(isPickingStart = true) }
            is MaintenanceIntent.StartChosen -> {
                _state.update { it.copy(isPickingStart = false) }
                edit { it.copy(startDate = CalendarDate.fromEpochDay(intent.epochDay)) }
            }
            MaintenanceIntent.DismissStart -> _state.update { it.copy(isPickingStart = false) }
            is MaintenanceIntent.ActiveChange -> edit { it.copy(active = intent.active) }
            MaintenanceIntent.Save -> save()
            MaintenanceIntent.CloseEditor -> if (!_state.value.isSaving) _state.update { it.copy(editor = null, isPickingStart = false) }
            MaintenanceIntent.Retry -> listenToPlans()
        }
    }

    private fun listenToPlans() {
        _state.update { it.copy(isLoading = true, loadFailed = false) }
        listeners.listen("plans") {
            observePlans()
                .catch { _state.update { it.copy(isLoading = false, loadFailed = true) } }
                .collect { board -> _state.update { it.copy(isLoading = false, board = board) } }
        }
    }

    private fun newPlan() {
        val today = _state.value.board.today ?: return
        _state.update { it.copy(editor = PlanEditor(startDate = today)) }
    }

    private fun editPlan(planId: String) {
        val plan = _state.value.board.plans.firstOrNull { it.id == planId } ?: return
        _state.update { it.copy(editor = plan.toEditor()) }
    }

    private fun edit(change: (PlanEditor) -> PlanEditor) = _state.update { state ->
        state.copy(editor = state.editor?.let(change)?.copy(error = null))
    }

    // A wrong field keeps the plan open with its error; anything else closes it with a message.
    private fun save() {
        val state = _state.value
        val editor = state.editor ?: return
        if (state.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = savePlan(editor.draft())
            val error = result.exceptionOrNull()?.let { it as? PlanError ?: PlanError.Unknown }
            val fieldError = error?.takeIf { it in FIELD_ERRORS }
            _state.update { it.copy(isSaving = false, editor = fieldError?.let { field -> editor.copy(error = field) }) }
            when {
                error == null -> _effects.send(MaintenanceEffect.Saved(result.getOrNull()?.title ?: editor.title))
                fieldError == null -> _effects.send(MaintenanceEffect.Failed(error))
            }
        }
    }

    private fun MaintenancePlan.toEditor(): PlanEditor = PlanEditor(
        planId = id,
        title = title,
        scopeKind = when (scope) {
            PlanScope.AllRooms -> PlanScopeKind.ALL_ROOMS
            is PlanScope.OfType -> PlanScopeKind.ROOM_TYPE
            is PlanScope.SomeRooms -> PlanScopeKind.SOME_ROOMS
        },
        roomTypeId = (scope as? PlanScope.OfType)?.roomTypeId,
        roomIds = (scope as? PlanScope.SomeRooms)?.roomIds.orEmpty(),
        everyDaysText = everyDays.toString(),
        startDate = startDate,
        active = active,
    )

    private companion object {
        const val MAX_EVERY_DAYS_DIGITS = 3
        val FIELD_ERRORS = setOf(PlanError.BlankTitle, PlanError.InvalidEveryDays, PlanError.NoRooms, PlanError.InvalidStart)
    }
}
