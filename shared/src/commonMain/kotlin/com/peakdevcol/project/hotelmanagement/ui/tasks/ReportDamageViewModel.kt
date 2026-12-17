package com.peakdevcol.project.hotelmanagement.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_TEXT_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.usecase.DamageReport
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRoomsToReportUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.PreparePhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReportDamageUseCase
import com.peakdevcol.project.hotelmanagement.ui.ScreenListeners
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomOption
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPicker
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPickerIntent
import com.peakdevcol.project.hotelmanagement.ui.reservations.reduce
import com.peakdevcol.project.hotelmanagement.ui.reservations.toOption
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * RF-MAN-01: a damage being reported. From the board the room comes already chosen and cannot be
 * changed (decision 3A of M14). The priority follows the category until it is chosen by hand (4A).
 */
data class ReportDamageState(
    val roomNumber: Int? = null,
    val roomFixed: Boolean = false,
    /** The active rooms to choose from (decision of 2026-12-12); null while they load. */
    val rooms: List<RoomOption>? = null,
    val roomsFailed: Boolean = false,
    /** Open while the room is being chosen. */
    val roomPicker: RoomPicker? = null,
    val category: DamageCategory? = null,
    val priority: TaskPriority = TaskPriority.NORMAL,
    val priorityChosen: Boolean = false,
    val description: String = "",
    /** RF-TAR-07: the photo, already compressed to the size of the parameter. */
    val photo: ByteArray? = null,
    val isPreparingPhoto: Boolean = false,
    val isViewingPhoto: Boolean = false,
    /** The field the last attempt to report found wrong. */
    val error: TaskError? = null,
    val isSaving: Boolean = false,
) {
    val chosenRoom: RoomOption? get() = roomNumber?.let { number -> rooms?.firstOrNull { it.number == number } }
}

sealed interface ReportDamageIntent {
    /** Starts a new report, of [roomNumber] when it comes from the board. */
    data class Begin(val roomNumber: Int?) : ReportDamageIntent

    /** The sheet closed: the rooms stop being listened to. */
    data object End : ReportDamageIntent
    data class RoomPickerChange(val intent: RoomPickerIntent) : ReportDamageIntent
    data class SelectRoom(val roomId: String) : ReportDamageIntent
    data class SelectCategory(val category: DamageCategory) : ReportDamageIntent
    data class SelectPriority(val priority: TaskPriority) : ReportDamageIntent
    data class DescriptionChange(val text: String) : ReportDamageIntent

    /** RF-TAR-07: a photo as the camera, the gallery or the file left it. */
    data class PhotoPicked(val image: ByteArray) : ReportDamageIntent
    data object RemovePhoto : ReportDamageIntent
    data object ViewPhoto : ReportDamageIntent
    data object ClosePhoto : ReportDamageIntent
    data object Submit : ReportDamageIntent
}

sealed interface ReportDamageEffect {
    data class Reported(val roomNumber: Int) : ReportDamageEffect
    data class Failed(val error: TaskError) : ReportDamageEffect
    data class PhotoFailed(val error: PhotoError) : ReportDamageEffect
}

/** RF-MAN-01: the form to report a damage, from the tasks or from a room of the board. */
class ReportDamageViewModel(
    private val reportDamage: ReportDamageUseCase,
    private val preparePhoto: PreparePhotoUseCase,
    private val observeRoomsToReport: ObserveRoomsToReportUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ReportDamageState())
    val state: StateFlow<ReportDamageState> = _state.asStateFlow()
    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)

    private val _effects = Channel<ReportDamageEffect>(Channel.BUFFERED)
    val effects: Flow<ReportDamageEffect> = _effects.receiveAsFlow()

    fun onIntent(intent: ReportDamageIntent) {
        when (intent) {
            is ReportDamageIntent.Begin -> begin(intent.roomNumber)
            ReportDamageIntent.End -> stopRooms()
            is ReportDamageIntent.RoomPickerChange -> _state.update { state ->
                if (state.roomFixed || state.rooms.isNullOrEmpty()) state else state.copy(roomPicker = state.roomPicker.reduce(intent.intent))
            }
            is ReportDamageIntent.SelectRoom -> edit { state ->
                val room = state.rooms?.firstOrNull { it.roomId == intent.roomId }
                if (state.roomFixed || room == null) state else state.copy(roomNumber = room.number, roomPicker = null)
            }
            is ReportDamageIntent.SelectCategory -> edit { state ->
                state.copy(category = intent.category, priority = if (state.priorityChosen) state.priority else intent.category.suggestedPriority)
            }
            is ReportDamageIntent.SelectPriority -> edit { it.copy(priority = intent.priority, priorityChosen = true) }
            is ReportDamageIntent.DescriptionChange -> edit { it.copy(description = intent.text.take(MAX_TASK_TEXT_LENGTH)) }
            is ReportDamageIntent.PhotoPicked -> prepare(intent.image)
            ReportDamageIntent.RemovePhoto -> _state.update { it.copy(photo = null, isViewingPhoto = false) }
            ReportDamageIntent.ViewPhoto -> _state.update { it.copy(isViewingPhoto = it.photo != null) }
            ReportDamageIntent.ClosePhoto -> _state.update { it.copy(isViewingPhoto = false) }
            ReportDamageIntent.Submit -> submit()
        }
    }

    private fun edit(change: (ReportDamageState) -> ReportDamageState) = _state.update { change(it).copy(error = null) }

    private fun begin(roomNumber: Int?) {
        stopRooms()
        _state.value = ReportDamageState(roomNumber = roomNumber, roomFixed = roomNumber != null)
        if (roomNumber != null) return
        // RNF-12: the rooms are listened to only while the sheet is open and the room is not given.
        listeners.listen("rooms") {
            observeRoomsToReport()
                .catch { _state.update { it.copy(roomsFailed = true) } }
                .collect { rooms -> _state.update { it.copy(rooms = rooms.map { room -> room.toOption() }, roomsFailed = false) } }
        }
    }

    private fun stopRooms() {
        listeners.stop("rooms")
    }

    private fun prepare(image: ByteArray) {
        _state.update { it.copy(isPreparingPhoto = true) }
        viewModelScope.launch {
            val result = preparePhoto(image)
            _state.update { it.copy(isPreparingPhoto = false, photo = result.getOrNull() ?: it.photo) }
            result.exceptionOrNull()?.let { _effects.send(ReportDamageEffect.PhotoFailed(it as? PhotoError ?: PhotoError.Unknown)) }
        }
    }

    // A wrong field keeps the form open with its error; anything else is told with a message.
    private fun submit() {
        val state = _state.value
        if (state.isSaving || state.isPreparingPhoto) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val report = DamageReport(
                roomNumber = state.roomNumber,
                category = state.category,
                priority = state.priority,
                description = state.description,
                photo = state.photo,
            )
            val result = reportDamage(report)
            val error = result.exceptionOrNull()?.let { it as? TaskError ?: TaskError.Unknown }
            val fieldError = error?.takeIf { it in FIELD_ERRORS }
            _state.update { it.copy(isSaving = false, error = fieldError) }
            when {
                // A report is only taken with the number of an active room.
                error == null -> report.roomNumber?.let { _effects.send(ReportDamageEffect.Reported(it)) }
                fieldError == null -> _effects.send(ReportDamageEffect.Failed(error))
            }
        }
    }

    private companion object {
        val FIELD_ERRORS = setOf(TaskError.MissingRoom, TaskError.MissingCategory, TaskError.BlankDescription)
    }
}
