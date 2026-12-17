package com.peakdevcol.project.hotelmanagement.ui.addorder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.DestinationDraft
import com.peakdevcol.project.hotelmanagement.domain.model.DestinationKind
import com.peakdevcol.project.hotelmanagement.domain.model.Order
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDelivery
import com.peakdevcol.project.hotelmanagement.domain.model.ProductSelection
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDestination
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveOrderCatalogUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveOrderRoomsUseCase
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomOption
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPicker
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPickerIntent
import com.peakdevcol.project.hotelmanagement.ui.reservations.reduce
import com.peakdevcol.project.hotelmanagement.ui.reservations.toOption
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import com.peakdevcol.project.hotelmanagement.domain.usecase.OrderError
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveOrderUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SaveFailure { NoSession, Unknown }

data class AddOrderState(
    val picker: ProductPickerState = ProductPickerState(),
    val destination: OrderDestination? = null,
    /** Open while the destination is being chosen. */
    val destinationDraft: DestinationDraft? = null,
    /** RF-ORD-03: the occupied rooms while a room is being chosen; null while they load. */
    val orderRooms: List<RoomOption>? = null,
    val orderRoomsFailed: Boolean = false,
    val roomPicker: RoomPicker = RoomPicker(),
    val isSaving: Boolean = false,
) {
    /** The room the order already goes to, to mark it among the occupied ones. */
    val chosenRoomId: String?
        get() {
            val number = (destination as? OrderDestination.Room)?.number ?: return null
            return orderRooms?.firstOrNull { it.number == number }?.roomId
        }

    /** RF-ORD-04: an order is confirmed only with products and a destination. */
    val canConfirm: Boolean get() = !picker.selection.isEmpty && destination != null && !isSaving
}

sealed interface AddOrderIntent {
    data object RetryCatalog : AddOrderIntent
    data class Picker(val intent: ProductPickerIntent) : AddOrderIntent
    data object OpenDestination : AddOrderIntent
    data class SelectDestinationKind(val kind: DestinationKind) : AddOrderIntent
    data class DestinationNumberChange(val text: String) : AddOrderIntent

    /** RF-ORD-03: the room is chosen among the occupied ones, never typed (decision of 2026-12-12). */
    data class DestinationRoomPicker(val intent: RoomPickerIntent) : AddOrderIntent
    data class SelectDestinationRoom(val roomId: String) : AddOrderIntent
    data object ConfirmDestination : AddOrderIntent
    data object DismissDestination : AddOrderIntent

    /** Without a destination it opens the destination first: an order is never confirmed without one. */
    data object Confirm : AddOrderIntent
}

sealed interface AddOrderEffect {
    /** RF-ORD-09: [delivery] says whether the server has it or it waits on the device. */
    data class Saved(val delivery: OrderDelivery) : AddOrderEffect
    data class SaveFailed(val reason: SaveFailure) : AddOrderEffect
}

/** RF-ORD-01 to RF-ORD-05. */
class AddOrderViewModel(
    private val observeOrderCatalog: ObserveOrderCatalogUseCase,
    private val saveOrder: SaveOrderUseCase,
    private val observeOrderRooms: ObserveOrderRoomsUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(AddOrderState())
    val state: StateFlow<AddOrderState> = _state.asStateFlow()

    private val _effects = Channel<AddOrderEffect>(Channel.BUFFERED)
    val effects: Flow<AddOrderEffect> = _effects.receiveAsFlow()

    // Kept between retries so a save that reached the server is overwritten, not duplicated.
    private var draftOrderId = Order.newId()

    // RNF-12: the occupied rooms are listened to only while the room of an order is being chosen.
    private var roomsJob: Job? = null

    private var catalogJob: Job? = null

    init {
        listenToCatalog()
    }

    fun onIntent(intent: AddOrderIntent) {
        when (intent) {
            AddOrderIntent.RetryCatalog -> listenToCatalog()
            is AddOrderIntent.Picker -> _state.update { it.copy(picker = it.picker.after(intent.intent)) }
            AddOrderIntent.OpenDestination -> openDestination()
            is AddOrderIntent.SelectDestinationKind -> {
                editDestination { it.copy(kind = intent.kind) }
                if (intent.kind == DestinationKind.ROOM) listenToRooms() else stopRooms()
            }
            is AddOrderIntent.DestinationNumberChange ->
                editDestination { it.copy(numberText = intent.text.filter(Char::isDigit).take(MAX_NUMBER_DIGITS)) }
            AddOrderIntent.ConfirmDestination -> confirmDestination()
            AddOrderIntent.DismissDestination -> {
                stopRooms()
                _state.update { it.copy(destinationDraft = null) }
            }
            is AddOrderIntent.DestinationRoomPicker -> _state.update { it.copy(roomPicker = it.roomPicker.reduce(intent.intent) ?: it.roomPicker) }
            is AddOrderIntent.SelectDestinationRoom -> selectRoom(intent.roomId)
            AddOrderIntent.Confirm -> if (_state.value.destination == null) openDestination() else confirm()
        }
    }

    // RF-INV-08: the stock of the picker changes with each sale while it is open.
    private fun listenToCatalog() {
        catalogJob?.cancel()
        catalogJob = viewModelScope.launch {
            observeOrderCatalog()
                .catch { _state.update { it.copy(picker = it.picker.copy(catalogFailed = true)) } }
                .collect { catalog -> _state.update { it.copy(picker = it.picker.withCatalog(catalog)) } }
        }
    }

    private fun openDestination() {
        _state.update { it.copy(destinationDraft = DestinationDraft.of(it.destination)) }
        if (_state.value.destinationDraft?.kind == DestinationKind.ROOM) listenToRooms()
    }

    // A room is only chosen from the list, so the typed number never counts for it.
    private fun confirmDestination() {
        val draft = _state.value.destinationDraft ?: return
        if (draft.kind == DestinationKind.ROOM) return
        val destination = draft.destination ?: return
        stopRooms()
        _state.update { it.copy(destination = destination, destinationDraft = null) }
    }

    private fun selectRoom(roomId: String) {
        val room = _state.value.orderRooms?.firstOrNull { it.roomId == roomId } ?: return
        stopRooms()
        _state.update { it.copy(destination = OrderDestination.Room(room.number), destinationDraft = null) }
    }

    private fun listenToRooms() {
        if (roomsJob?.isActive == true) return
        _state.update { it.copy(orderRooms = null, orderRoomsFailed = false, roomPicker = RoomPicker()) }
        roomsJob = viewModelScope.launch {
            observeOrderRooms()
                .catch { _state.update { it.copy(orderRoomsFailed = true) } }
                .collect { rooms ->
                    _state.update { state ->
                        state.copy(
                            orderRooms = rooms.rooms.map { it.toOption() },
                            orderRoomsFailed = false,
                            roomPicker = state.roomPicker.copy(byGuest = rooms.withGuests),
                        )
                    }
                }
        }
    }

    private fun stopRooms() {
        roomsJob?.cancel()
        roomsJob = null
        _state.update { it.copy(orderRooms = null, orderRoomsFailed = false, roomPicker = RoomPicker()) }
    }

    private fun editDestination(change: (DestinationDraft) -> DestinationDraft) = _state.update { state ->
        state.destinationDraft?.let { state.copy(destinationDraft = change(it)) } ?: state
    }

    private fun confirm() {
        val state = _state.value
        val destination = state.destination ?: return
        if (!state.canConfirm) return

        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = saveOrder(state.picker.selection.products, destination, orderId = draftOrderId)
            _state.update { it.copy(isSaving = false) }
            result
                .onSuccess { delivery ->
                    draftOrderId = Order.newId()
                    _state.update { it.copy(picker = it.picker.copy(selection = ProductSelection()), destination = null) }
                    _effects.send(AddOrderEffect.Saved(delivery))
                }
                .onFailure { error -> _effects.send(AddOrderEffect.SaveFailed(error.toSaveFailure())) }
        }
    }

    private fun Throwable.toSaveFailure(): SaveFailure = when (this) {
        OrderError.NoSession -> SaveFailure.NoSession
        else -> SaveFailure.Unknown
    }

    private companion object {
        const val MAX_NUMBER_DIGITS = 4
    }
}
