package com.peakdevcol.project.hotelmanagement.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_ROOM_NUMBER
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_TEXT_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoError
import com.peakdevcol.project.hotelmanagement.domain.usecase.PreparePhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.usecase.DamageReport
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReportDamageUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * RF-MAN-01: a damage being reported. From the board the room comes already chosen and cannot be
 * changed (decision 3A of M14). The priority follows the category until it is chosen by hand (4A).
 */
data class ReportDamageState(
    val roomNumberText: String = "",
    val roomFixed: Boolean = false,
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
)

sealed interface ReportDamageIntent {
    /** Starts a new report, of [roomNumber] when it comes from the board. */
    data class Begin(val roomNumber: Int?) : ReportDamageIntent
    data class RoomNumberChange(val text: String) : ReportDamageIntent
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
) : ViewModel() {

    private val _state = MutableStateFlow(ReportDamageState())
    val state: StateFlow<ReportDamageState> = _state.asStateFlow()

    private val _effects = Channel<ReportDamageEffect>(Channel.BUFFERED)
    val effects: Flow<ReportDamageEffect> = _effects.receiveAsFlow()

    fun onIntent(intent: ReportDamageIntent) {
        when (intent) {
            is ReportDamageIntent.Begin -> _state.value = ReportDamageState(
                roomNumberText = intent.roomNumber?.toString().orEmpty(),
                roomFixed = intent.roomNumber != null,
            )
            is ReportDamageIntent.RoomNumberChange -> edit { state ->
                if (state.roomFixed) state else state.copy(roomNumberText = intent.text.filter(Char::isDigit).take(MAX_ROOM_NUMBER.toString().length))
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
                roomNumber = state.roomNumberText.toIntOrNull(),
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
