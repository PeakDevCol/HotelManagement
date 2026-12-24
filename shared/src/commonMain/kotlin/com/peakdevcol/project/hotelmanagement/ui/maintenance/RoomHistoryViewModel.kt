package com.peakdevcol.project.hotelmanagement.ui.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.RoomHistoryEntry
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadRoomHistoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRoomsUseCase
import com.peakdevcol.project.hotelmanagement.ui.ScreenListeners
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RoomHistoryState(
    /** Every room, active or not, by number: an inactive one keeps its history. */
    val rooms: List<Room> = emptyList(),
    val roomId: String? = null,
    val entries: List<RoomHistoryEntry> = emptyList(),
    val hasMore: Boolean = false,
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
) {
    val room: Room? get() = rooms.firstOrNull { it.id == roomId }
}

sealed interface RoomHistoryIntent {
    data class SelectRoom(val roomId: String) : RoomHistoryIntent
    data object ChangeRoom : RoomHistoryIntent
    data object LoadMore : RoomHistoryIntent
    data object Retry : RoomHistoryIntent
}

/**
 * RF-TAR-08 with decision 5A of the fifth PR of M14: every task of a room, twenty at a time. It
 * reads the history only of the room chosen, once (RNF-12), and its first page again when the screen
 * comes back, so a task done meanwhile shows. Nothing happens once, so it has no effects.
 */
class RoomHistoryViewModel(
    private val observeRooms: ObserveRoomsUseCase,
    private val loadRoomHistory: LoadRoomHistoryUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(RoomHistoryState())
    val state: StateFlow<RoomHistoryState> = _state.asStateFlow()
    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)

    private var pageJob: Job? = null
    private var olderPagesShown = false

    init {
        listeners.readAgainWhenShown(::readFirstPageAgain)
        listeners.listen("rooms") {
            observeRooms()
                .catch { emit(emptyList()) }
                .collect { rooms -> _state.update { it.copy(rooms = rooms.sortedBy(Room::number)) } }
        }
    }

    fun onIntent(intent: RoomHistoryIntent) {
        when (intent) {
            is RoomHistoryIntent.SelectRoom -> selectRoom(intent.roomId)
            RoomHistoryIntent.ChangeRoom -> {
                pageJob?.cancel()
                olderPagesShown = false
                _state.update { it.copy(roomId = null, entries = emptyList(), hasMore = false, isLoading = false, loadFailed = false) }
            }
            RoomHistoryIntent.LoadMore -> if (_state.value.hasMore) {
                olderPagesShown = true
                loadPage(append = true)
            }
            RoomHistoryIntent.Retry -> loadPage(append = _state.value.entries.isNotEmpty())
        }
    }

    private fun selectRoom(roomId: String) {
        if (roomId == _state.value.roomId) return
        pageJob?.cancel()
        olderPagesShown = false
        _state.update { it.copy(roomId = roomId, entries = emptyList(), hasMore = false, isLoading = false) }
        loadPage(append = false)
    }

    // The older pages are read once (RNF-12): reading the first one again would drop them from the list.
    private fun readFirstPageAgain() {
        if (!olderPagesShown) loadPage(append = false)
    }

    private fun loadPage(append: Boolean) {
        val roomId = _state.value.roomId ?: return
        if (_state.value.isLoading) return
        val after = _state.value.entries.lastOrNull()?.task?.takeIf { append }
        _state.update { it.copy(isLoading = true, loadFailed = false) }
        pageJob = viewModelScope.launch {
            val result = loadRoomHistory(roomId, after)
            _state.update { state ->
                if (state.roomId != roomId) return@update state
                result.fold(
                    onSuccess = { page -> state.copy(isLoading = false, entries = (if (append) state.entries else emptyList()) + page.entries, hasMore = page.hasMore) },
                    onFailure = { state.copy(isLoading = false, loadFailed = true) },
                )
            }
        }
    }
}
