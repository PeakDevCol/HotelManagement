package com.peakdevcol.project.hotelmanagement.ui.lostitems

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemError
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_LOST_ITEM_DESCRIPTION_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_LOST_ITEM_PLACE_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_ROOM_NUMBER
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoError
import com.peakdevcol.project.hotelmanagement.domain.usecase.LostItemDraft
import com.peakdevcol.project.hotelmanagement.domain.usecase.PreparePhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterLostItemUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SuggestLostItemPlaceUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** RF-LIM-07: an object being registered. From a cleaning or a room, the room comes chosen (decision 1A of the third PR of M15). */
data class RegisterLostItemState(
    val roomNumberText: String = "",
    val roomFixed: Boolean = false,
    val description: String = "",
    /** Decision 3A of the third PR of M15: it starts on the place used last. */
    val place: String = "",
    val photo: ByteArray? = null,
    val isPreparingPhoto: Boolean = false,
    val isViewingPhoto: Boolean = false,
    val error: LostItemError? = null,
    val isSaving: Boolean = false,
)

sealed interface RegisterLostItemIntent {
    data class Begin(val roomNumber: Int?) : RegisterLostItemIntent
    data class RoomNumberChange(val text: String) : RegisterLostItemIntent
    data class DescriptionChange(val text: String) : RegisterLostItemIntent
    data class PlaceChange(val text: String) : RegisterLostItemIntent
    data class PhotoPicked(val image: ByteArray) : RegisterLostItemIntent
    data object RemovePhoto : RegisterLostItemIntent
    data object ViewPhoto : RegisterLostItemIntent
    data object ClosePhoto : RegisterLostItemIntent
    data object Submit : RegisterLostItemIntent
}

sealed interface RegisterLostItemEffect {
    data class Registered(val roomNumber: Int) : RegisterLostItemEffect
    data class Failed(val error: LostItemError) : RegisterLostItemEffect
    data class PhotoFailed(val error: PhotoError) : RegisterLostItemEffect
}

/** RF-LIM-07 with decisions 1A and 3A of the third PR of M15: any employee registers what was found. */
class RegisterLostItemViewModel(
    private val registerLostItem: RegisterLostItemUseCase,
    private val suggestPlace: SuggestLostItemPlaceUseCase,
    private val preparePhoto: PreparePhotoUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(RegisterLostItemState())
    val state: StateFlow<RegisterLostItemState> = _state.asStateFlow()

    private val _effects = Channel<RegisterLostItemEffect>(Channel.BUFFERED)
    val effects: Flow<RegisterLostItemEffect> = _effects.receiveAsFlow()

    fun onIntent(intent: RegisterLostItemIntent) {
        when (intent) {
            is RegisterLostItemIntent.Begin -> begin(intent.roomNumber)
            is RegisterLostItemIntent.RoomNumberChange -> edit { state ->
                if (state.roomFixed) state else state.copy(roomNumberText = intent.text.filter(Char::isDigit).take(MAX_ROOM_NUMBER.toString().length))
            }
            is RegisterLostItemIntent.DescriptionChange -> edit { it.copy(description = intent.text.take(MAX_LOST_ITEM_DESCRIPTION_LENGTH)) }
            is RegisterLostItemIntent.PlaceChange -> edit { it.copy(place = intent.text.take(MAX_LOST_ITEM_PLACE_LENGTH)) }
            is RegisterLostItemIntent.PhotoPicked -> prepare(intent.image)
            RegisterLostItemIntent.RemovePhoto -> _state.update { it.copy(photo = null, isViewingPhoto = false) }
            RegisterLostItemIntent.ViewPhoto -> _state.update { it.copy(isViewingPhoto = it.photo != null) }
            RegisterLostItemIntent.ClosePhoto -> _state.update { it.copy(isViewingPhoto = false) }
            RegisterLostItemIntent.Submit -> submit()
        }
    }

    private fun begin(roomNumber: Int?) {
        _state.value = RegisterLostItemState(roomNumberText = roomNumber?.toString().orEmpty(), roomFixed = roomNumber != null)
        viewModelScope.launch {
            val suggestion = suggestPlace() ?: return@launch
            _state.update { if (it.place.isEmpty()) it.copy(place = suggestion) else it }
        }
    }

    private fun edit(change: (RegisterLostItemState) -> RegisterLostItemState) = _state.update { change(it).copy(error = null) }

    private fun prepare(image: ByteArray) {
        _state.update { it.copy(isPreparingPhoto = true) }
        viewModelScope.launch {
            val result = preparePhoto(image)
            _state.update { it.copy(isPreparingPhoto = false, photo = result.getOrNull() ?: it.photo) }
            result.exceptionOrNull()?.let { _effects.send(RegisterLostItemEffect.PhotoFailed(it as? PhotoError ?: PhotoError.Unknown)) }
        }
    }

    // A wrong field keeps the form open with its error; anything else is told with a message.
    private fun submit() {
        val state = _state.value
        if (state.isSaving || state.isPreparingPhoto) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val draft = LostItemDraft(roomNumber = state.roomNumberText.toIntOrNull(), description = state.description, place = state.place, photo = state.photo)
            val error = registerLostItem(draft).exceptionOrNull()?.let { it as? LostItemError ?: LostItemError.Unknown }
            val fieldError = error?.takeIf { it in FIELD_ERRORS }
            _state.update { it.copy(isSaving = false, error = fieldError) }
            when {
                error == null -> draft.roomNumber?.let { _effects.send(RegisterLostItemEffect.Registered(it)) }
                fieldError == null -> _effects.send(RegisterLostItemEffect.Failed(error))
            }
        }
    }

    private companion object {
        val FIELD_ERRORS = setOf(LostItemError.MissingRoom, LostItemError.BlankDescription, LostItemError.BlankPlace)
    }
}
