package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.AvailableRoom
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.canBeHandedOverAnyway
import com.peakdevcol.project.hotelmanagement.domain.model.status
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInStart
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FindAvailableRoomsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadCheckInUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CheckInState(
    val isLoading: Boolean = true,
    /** Why the check-in could not be opened, for example because it is not the day of the arrival. */
    val loadError: ReservationError? = null,
    val start: CheckInStart? = null,
    /** RF-EST-03: the Disponible rooms free for the stay, searched only when the room of the reservation is not ready. */
    val alternatives: RoomSearch = RoomSearch.NotAsked,
    /** The room chosen instead of the one of the reservation, or null to keep it. */
    val otherRoomId: String? = null,
    /** The selector of the other room while it is open. */
    val roomPicker: RoomPicker? = null,
    /** An administrator hands over the room of the reservation although it is not ready, with a reason. */
    val handOverAnyway: Boolean = false,
    val form: CheckInForm = CheckInForm(),
    val isCheckingIn: Boolean = false,
    /** Why the last attempt failed. */
    val error: ReservationError? = null,
) {
    val reservation: Reservation? get() = start?.reservation

    /** The room of the reservation as it is now. */
    val room: Room? get() = start?.room

    val roomIsReady: Boolean get() = room?.status == RoomStatus.AVAILABLE

    /** Only the rooms that can be handed over: free for every night and Disponible. */
    val readyAlternatives: List<AvailableRoom>
        get() = (alternatives as? RoomSearch.Found)?.rooms.orEmpty().filter { it.room.status == RoomStatus.AVAILABLE && it.room.id != reservation?.roomId }

    val otherRoom: AvailableRoom? get() = readyAlternatives.firstOrNull { it.room.id == otherRoomId }

    val canHandOverAnyway: Boolean get() = start?.byAdministrator == true && room?.canBeHandedOverAnyway == true

    val canCheckIn: Boolean get() = start != null && !isCheckingIn && (roomIsReady || otherRoom != null || (handOverAnyway && canHandOverAnyway))
}

sealed interface CheckInIntent {
    data object Retry : CheckInIntent
    data class SelectOtherRoom(val roomId: String) : CheckInIntent
    data class RoomPickerChange(val intent: RoomPickerIntent) : CheckInIntent
    data object KeepRoom : CheckInIntent
    data class HandOverAnywayChange(val handOver: Boolean) : CheckInIntent
    data class Form(val intent: CheckInFormIntent) : CheckInIntent
    data object CheckIn : CheckInIntent
}

sealed interface CheckInEffect {
    data class CheckedIn(val reservationId: String, val guestName: String, val roomNumber: Int) : CheckInEffect
}

/**
 * RF-EST-01 and RF-EST-03: the check-in of a reservation that arrives today. If its room is not
 * Disponible, the reception chooses another one for the same nights, or an administrator hands it
 * over anyway with a reason.
 */
class CheckInViewModel(
    private val reservationId: String,
    private val loadCheckIn: LoadCheckInUseCase,
    private val findAvailableRooms: FindAvailableRoomsUseCase,
    private val checkIn: CheckInUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(CheckInState())
    val state: StateFlow<CheckInState> = _state.asStateFlow()

    private val _effects = Channel<CheckInEffect>(Channel.BUFFERED)
    val effects: Flow<CheckInEffect> = _effects.receiveAsFlow()

    init {
        load()
    }

    fun onIntent(intent: CheckInIntent) {
        when (intent) {
            CheckInIntent.Retry -> load()
            is CheckInIntent.SelectOtherRoom -> selectOtherRoom(intent.roomId)
            is CheckInIntent.RoomPickerChange -> changeRoomPicker(intent.intent)
            CheckInIntent.KeepRoom -> _state.update { it.copy(otherRoomId = null, error = null) }
            is CheckInIntent.HandOverAnywayChange -> _state.update { it.copy(handOverAnyway = intent.handOver, otherRoomId = null, error = null) }
            is CheckInIntent.Form -> _state.update { it.copy(form = it.form.reduce(intent.intent), error = null) }
            CheckInIntent.CheckIn -> confirm()
        }
    }

    // Choosing a room closes the selector.
    private fun selectOtherRoom(roomId: String) = _state.update { state ->
        if (state.readyAlternatives.none { it.room.id == roomId }) return@update state
        state.copy(otherRoomId = roomId, handOverAnyway = false, roomPicker = null, error = null)
    }

    // The selector opens only on rooms that can be chosen.
    private fun changeRoomPicker(intent: RoomPickerIntent) = _state.update { state ->
        if (intent == RoomPickerIntent.Open && state.readyAlternatives.isEmpty()) return@update state
        state.copy(roomPicker = state.roomPicker.reduce(intent))
    }

    private fun load() {
        _state.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            loadCheckIn(reservationId).fold(
                onSuccess = { start ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            start = start,
                            form = CheckInForm.of(start.guest, start.reservation.adults, start.reservation.children),
                        )
                    }
                    if (start.room?.status != RoomStatus.AVAILABLE) searchAlternatives(start.reservation)
                },
                onFailure = { error -> _state.update { it.copy(isLoading = false, loadError = error as? ReservationError ?: ReservationError.Unknown) } },
            )
        }
    }

    private suspend fun searchAlternatives(reservation: Reservation) {
        _state.update { it.copy(alternatives = RoomSearch.Searching, roomPicker = null) }
        val search = findAvailableRooms(reservation.stay, reservation.adults, reservation.children, changing = reservation).fold(
            onSuccess = { RoomSearch.Found(it) },
            onFailure = { RoomSearch.Failed(it as? ReservationError ?: ReservationError.Unknown) },
        )
        _state.update { it.copy(alternatives = search) }
    }

    // RF-RES-03: if someone took a night of the other room in the meantime, the rooms are searched again.
    private fun confirm() {
        val state = _state.value
        val reservation = state.reservation ?: return
        if (!state.canCheckIn) return
        val roomId = state.otherRoom?.room?.id ?: reservation.roomId
        val details = state.form.toDetails().let { if (state.handOverAnyway) it else it.copy(handoverReason = "") }
        _state.update { it.copy(isCheckingIn = true, error = null) }
        viewModelScope.launch {
            checkIn(reservation, roomId, details).fold(
                onSuccess = { checkedIn ->
                    _state.update { it.copy(isCheckingIn = false) }
                    _effects.send(CheckInEffect.CheckedIn(checkedIn.id, checkedIn.guestName, checkedIn.roomNumber))
                },
                onFailure = { failure ->
                    val error = failure as? ReservationError ?: ReservationError.Unknown
                    _state.update { it.copy(isCheckingIn = false, error = error, otherRoomId = it.otherRoomId.takeUnless { error is ReservationError.NightsTaken }) }
                    if (error is ReservationError.NightsTaken) searchAlternatives(reservation)
                },
            )
        }
    }
}
