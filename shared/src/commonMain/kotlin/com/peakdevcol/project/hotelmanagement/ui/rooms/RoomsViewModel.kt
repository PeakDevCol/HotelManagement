package com.peakdevcol.project.hotelmanagement.ui.rooms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.BoardRoom
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBoard
import com.peakdevcol.project.hotelmanagement.domain.model.RoomError
import com.peakdevcol.project.hotelmanagement.domain.model.RoomFloor
import com.peakdevcol.project.hotelmanagement.domain.model.RoomMainAction
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.RoomType
import com.peakdevcol.project.hotelmanagement.domain.model.byFloor
import com.peakdevcol.project.hotelmanagement.domain.model.mainActionOf
import com.peakdevcol.project.hotelmanagement.domain.model.markableAs
import com.peakdevcol.project.hotelmanagement.domain.usecase.MarkHousekeepingUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRoomBoardUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveRoomUseCase
import com.peakdevcol.project.hotelmanagement.ui.ScreenListeners
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The room being created, or edited when [roomId] is not null (RF-HAB-02, decision 1A). */
data class RoomForm(
    val roomId: String? = null,
    val numberText: String = "",
    val floorText: String = "",
    val roomTypeId: String? = null,
    val active: Boolean = true,
    /** The field the last attempt to save found wrong. */
    val error: RoomError? = null,
)

data class RoomsState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val board: RoomBoard = RoomBoard(),
    /** RF-HAB-04: only the rooms in this state, or every room when null. */
    val filter: RoomStatus? = null,
    /** The room whose detail is open. */
    val openRoomId: String? = null,
    val form: RoomForm? = null,
    val isSaving: Boolean = false,
    /** The room being marked, so its button waits for the answer and is not touched twice. */
    val markingRoomId: String? = null,
    /** Item 1 of the review of 2026-12-21: the room marked clean while a cleaning of it is pending, to confirm. */
    val confirmingCleanRoomId: String? = null,
    /** RF-MAN-01 with decision 3A of M14: the room whose damage is being reported. */
    val reportRoomNumber: Int? = null,
    /** RF-LIM-07: the form to register a forgotten object of this room is open. */
    val lostItemRoomNumber: Int? = null,
    /** The detail goes beside the board on wide windows, where it stays open while something is done with the room. */
    val detailBeside: Boolean = false,
    val now: Instant = Instant.DISTANT_PAST,
) {
    val floors: List<RoomFloor> get() = board.rooms.filter { filter == null || it.status == filter }.byFloor()

    val openRoom: BoardRoom? get() = openRoomId?.let(board::roomOf)

    /** A room needs a type, so the first step of an administrator without active types is to create one. */
    val needsTypes: Boolean get() = board.canManage && board.types.none { it.active }

    val canAddRooms: Boolean get() = board.canManage && !needsTypes

    /** What can be done with a room besides its main button, which is not repeated here. */
    fun otherActionsOf(room: BoardRoom): List<RoomOtherAction> = buildList {
        if (room.stay != null && board.mainActionOf(room) !is RoomMainAction.OpenStay) add(RoomOtherAction.STAY)
        if (room.room.active) {
            add(RoomOtherAction.REPORT_DAMAGE)
            add(RoomOtherAction.LOST_ITEM)
        }
        if (board.canManage) add(RoomOtherAction.HISTORY)
    }

    /** Decision 9A of M15: how an administrator corrects the cleaning by hand, unless the main button already does it. */
    fun housekeepingCorrectionOf(room: BoardRoom): Housekeeping? =
        room.room.markableAs.takeIf { board.canManage && board.mainActionOf(room) != RoomMainAction.MarkClean }

    /** How many rooms a filter chip would show: every active room for a null [status]. */
    fun countOf(status: RoomStatus?): Int = board.rooms.count { status == null || it.status == status }

    /** The types the form offers: the active ones, and the one the room already has. */
    val selectableTypes: List<RoomType>
        get() {
            val currentTypeId = form?.roomId?.let(board::roomOf)?.room?.roomTypeId
            return board.types.filter { it.active || it.id == currentTypeId }
        }
}

enum class RoomOtherAction {
    STAY,

    /** RF-MAN-01 with decision 3A of M14. */
    REPORT_DAMAGE,

    /** RF-LIM-07 with decision 1A of the third PR of M15. */
    LOST_ITEM,

    /** RF-TAR-08: only the administrators (P37). */
    HISTORY,
}

sealed interface RoomsIntent {
    /** Choosing the state already chosen, or "Todas" with a null [status], shows every room again. */
    data class SelectFilter(val status: RoomStatus?) : RoomsIntent
    data class OpenRoom(val roomId: String) : RoomsIntent
    data object CloseRoom : RoomsIntent

    /** The window became wide enough for the detail beside the board, or stopped being it. */
    data class PlaceDetail(val beside: Boolean) : RoomsIntent

    /** The main button of the room. It does nothing if the room changed and that is no longer its [action]. */
    data class Proceed(val roomId: String, val action: RoomMainAction) : RoomsIntent

    /** RF-HAB-03 with decision 5A. */
    data class MarkHousekeeping(val roomId: String, val housekeeping: Housekeeping) : RoomsIntent

    /** Marks clean the room of [RoomsState.confirmingCleanRoomId] and cancels its pending cleaning. */
    data object ConfirmClean : RoomsIntent
    data object DismissClean : RoomsIntent
    data object ManageTypes : RoomsIntent
    data object AddRoom : RoomsIntent
    data class EditRoom(val roomId: String) : RoomsIntent
    data class NumberChange(val text: String) : RoomsIntent
    data class FloorChange(val text: String) : RoomsIntent
    data class TypeSelect(val roomTypeId: String) : RoomsIntent
    data class ActiveChange(val active: Boolean) : RoomsIntent
    data object SaveRoom : RoomsIntent
    data object DismissForm : RoomsIntent
    data object Retry : RoomsIntent

    /** Decision 2A of M12: the stay of an occupied room, for reception and the administrators. */
    data class OpenStay(val reservationId: String) : RoomsIntent

    /** RF-TAR-08: only the administrators (P37). */
    data class OpenHistory(val roomId: String) : RoomsIntent

    /** RF-MAN-01 with decision 3A of M14: any employee reports a damage of an active room from the board. */
    data class ReportDamage(val roomId: String) : RoomsIntent
    data object CloseReport : RoomsIntent

    /** RF-LIM-07 with decision 1A of the third PR of M15. */
    data class RegisterLostItem(val roomId: String) : RoomsIntent
    data object CloseLostItem : RoomsIntent
}

sealed interface RoomsEffect {
    data object NavigateToRoomTypes : RoomsEffect
    data class NavigateToStay(val reservationId: String) : RoomsEffect
    /** RF-EST-07: the stay with its check-out ready to charge. */
    data class NavigateToCheckOut(val reservationId: String) : RoomsEffect
    data class NavigateToCheckIn(val reservationId: String) : RoomsEffect
    data class NavigateToWalkIn(val roomId: String) : RoomsEffect
    data class NavigateToTask(val taskId: String) : RoomsEffect
    data class NavigateToHistory(val roomId: String) : RoomsEffect
    data class Marked(val number: Int, val housekeeping: Housekeeping) : RoomsEffect
    data class Failed(val error: RoomError) : RoomsEffect
}

/** RF-HAB-02 to RF-HAB-04: the board of every employee, where an administrator also sets the rooms up. */
class RoomsViewModel(
    private val observeRoomBoard: ObserveRoomBoardUseCase,
    private val markHousekeeping: MarkHousekeepingUseCase,
    private val saveRoom: SaveRoomUseCase,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val _state = MutableStateFlow(RoomsState())
    val state: StateFlow<RoomsState> = _state.asStateFlow()
    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)

    private val _effects = Channel<RoomsEffect>(Channel.BUFFERED)
    val effects: Flow<RoomsEffect> = _effects.receiveAsFlow()

    init {
        listenToBoard()
    }

    fun onIntent(intent: RoomsIntent) {
        when (intent) {
            is RoomsIntent.SelectFilter -> _state.update { it.copy(filter = intent.status.takeIf { status -> status != it.filter }) }
            is RoomsIntent.OpenRoom -> _state.update { it.copy(openRoomId = intent.roomId) }
            RoomsIntent.CloseRoom -> _state.update { it.copy(openRoomId = null) }
            is RoomsIntent.PlaceDetail -> _state.update { it.copy(detailBeside = intent.beside) }
            is RoomsIntent.Proceed -> proceed(intent.roomId, intent.action)
            is RoomsIntent.MarkHousekeeping -> mark(intent.roomId, intent.housekeeping)
            RoomsIntent.ConfirmClean -> confirmClean()
            RoomsIntent.DismissClean -> _state.update { it.copy(confirmingCleanRoomId = null) }
            RoomsIntent.ManageTypes -> _effects.trySend(RoomsEffect.NavigateToRoomTypes)
            RoomsIntent.AddRoom -> addRoom()
            is RoomsIntent.EditRoom -> editRoom(intent.roomId)
            is RoomsIntent.NumberChange -> editForm { it.copy(numberText = intent.text.filter(Char::isDigit).take(MAX_NUMBER_DIGITS)) }
            is RoomsIntent.FloorChange -> editForm { it.copy(floorText = intent.text.filter(Char::isDigit).take(MAX_FLOOR_DIGITS)) }
            is RoomsIntent.TypeSelect -> editForm { it.copy(roomTypeId = intent.roomTypeId) }
            is RoomsIntent.ActiveChange -> editForm { it.copy(active = intent.active) }
            RoomsIntent.SaveRoom -> save()
            RoomsIntent.DismissForm -> _state.update { it.copy(form = null) }
            RoomsIntent.Retry -> listenToBoard()
            is RoomsIntent.OpenStay -> openStay(intent.reservationId)
            is RoomsIntent.OpenHistory -> openHistory(intent.roomId)
            is RoomsIntent.ReportDamage -> reportDamage(intent.roomId)
            RoomsIntent.CloseReport -> _state.update { it.copy(reportRoomNumber = null) }
            is RoomsIntent.RegisterLostItem -> registerLostItem(intent.roomId)
            RoomsIntent.CloseLostItem -> _state.update { it.copy(lostItemRoomNumber = null) }
        }
    }

    private fun reportDamage(roomId: String) {
        val room = _state.value.board.roomOf(roomId)?.room ?: return
        if (!room.active) return
        _state.update { it.leavingDetail().copy(reportRoomNumber = room.number) }
    }

    private fun registerLostItem(roomId: String) {
        val room = _state.value.board.roomOf(roomId)?.room ?: return
        if (!room.active) return
        _state.update { it.leavingDetail().copy(lostItemRoomNumber = room.number) }
    }

    private fun openStay(reservationId: String) {
        val state = _state.value
        if (!state.board.canReceiveGuests || state.board.rooms.none { it.stay?.id == reservationId }) return
        leaveTo(RoomsEffect.NavigateToStay(reservationId))
    }

    private fun openHistory(roomId: String) {
        if (!_state.value.board.canManage) return
        leaveTo(RoomsEffect.NavigateToHistory(roomId))
    }

    private fun proceed(roomId: String, action: RoomMainAction) {
        val board = _state.value.board
        val room = board.roomOf(roomId) ?: return
        if (board.mainActionOf(room) != action) return
        when (action) {
            is RoomMainAction.CheckOut -> leaveTo(RoomsEffect.NavigateToCheckOut(action.reservationId))
            is RoomMainAction.OpenStay -> openStay(action.reservationId)
            is RoomMainAction.CheckIn -> leaveTo(RoomsEffect.NavigateToCheckIn(action.reservationId))
            RoomMainAction.WalkIn -> leaveTo(RoomsEffect.NavigateToWalkIn(roomId))
            is RoomMainAction.OpenCleaning -> leaveTo(RoomsEffect.NavigateToTask(action.taskId))
            is RoomMainAction.OpenMaintenance -> leaveTo(RoomsEffect.NavigateToTask(action.taskId))
            RoomMainAction.MarkClean -> mark(roomId, Housekeeping.CLEAN)
        }
    }

    private fun leaveTo(effect: RoomsEffect) {
        _state.update { it.leavingDetail() }
        _effects.trySend(effect)
    }

    // Over the board, the detail closes before something else opens; beside it, it is in nobody's way.
    private fun RoomsState.leavingDetail(): RoomsState = if (detailBeside) this else copy(openRoomId = null)

    private fun listenToBoard() {
        _state.update { it.copy(isLoading = true, loadFailed = false) }
        listeners.listen("board") {
            observeRoomBoard()
                .catch { _state.update { it.copy(isLoading = false, loadFailed = true) } }
                .collect { board -> _state.update { it.copy(isLoading = false, board = board, now = clock.now()) } }
        }
    }

    // Over the board, the detail closes once marked, so a second touch never undoes what the first one did. A
    // pending cleaning is cancelled only after the administrator confirms it.
    private fun mark(roomId: String, housekeeping: Housekeeping, cancelPendingCleaning: Boolean = false) {
        val current = _state.value
        if (current.markingRoomId != null) return
        val room = current.board.roomOf(roomId)?.room ?: return
        _state.update { it.copy(markingRoomId = roomId, confirmingCleanRoomId = null) }
        viewModelScope.launch {
            val error = markHousekeeping(room, housekeeping, cancelPendingCleaning).exceptionOrNull()?.let { it as? RoomError ?: RoomError.Unknown }
            if (error == RoomError.PendingCleaning) {
                _state.update { it.copy(markingRoomId = null, confirmingCleanRoomId = roomId) }
                return@launch
            }
            _state.update { state ->
                val done = state.copy(markingRoomId = null)
                if (error == null && state.openRoomId == roomId) done.leavingDetail() else done
            }
            _effects.send(if (error == null) RoomsEffect.Marked(room.number, housekeeping) else RoomsEffect.Failed(error))
        }
    }

    private fun confirmClean() {
        val roomId = _state.value.confirmingCleanRoomId ?: return
        mark(roomId, Housekeeping.CLEAN, cancelPendingCleaning = true)
    }

    private fun addRoom() {
        val state = _state.value
        if (!state.canAddRooms) return
        _state.update { it.copy(form = RoomForm(roomTypeId = state.board.types.singleOrNull { type -> type.active }?.id)) }
    }

    private fun editRoom(roomId: String) {
        val state = _state.value
        val room = state.board.roomOf(roomId)?.room ?: return
        if (!state.board.canManage) return
        val form = RoomForm(
            roomId = room.id,
            numberText = room.number.toString(),
            floorText = room.floor.toString(),
            roomTypeId = room.roomTypeId.takeIf { typeId -> state.board.types.any { it.id == typeId } },
            active = room.active,
        )
        _state.update { it.leavingDetail().copy(form = form) }
    }

    private fun editForm(change: (RoomForm) -> RoomForm) = _state.update { state ->
        state.copy(form = state.form?.let { change(it).copy(error = null) })
    }

    // A wrong field keeps the form open with its error; anything else closes it.
    private fun save() {
        val form = _state.value.form ?: return
        if (_state.value.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val error = saveRoom(form.roomId, form.numberText.toIntOrNull(), form.floorText.toIntOrNull(), form.roomTypeId, form.active)
                .exceptionOrNull()
                ?.let { it as? RoomError ?: RoomError.Unknown }
            val fieldError = error.takeIf { it in FIELD_ERRORS }
            _state.update { it.copy(isSaving = false, form = fieldError?.let { form.copy(error = fieldError) }) }
            if (error != null && fieldError == null) _effects.send(RoomsEffect.Failed(error))
        }
    }

    private companion object {
        const val MAX_NUMBER_DIGITS = 4
        const val MAX_FLOOR_DIGITS = 2
        val FIELD_ERRORS = setOf(RoomError.InvalidNumber, RoomError.DuplicateNumber, RoomError.InvalidFloor, RoomError.MissingType)
    }
}
