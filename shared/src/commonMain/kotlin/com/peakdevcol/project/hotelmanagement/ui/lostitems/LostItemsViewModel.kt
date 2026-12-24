package com.peakdevcol.project.hotelmanagement.ui.lostitems

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemBoard
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemError
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemListing
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_RECEIVER_CONTACT_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_RECEIVER_NAME_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_TEXT_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.isDueToDiscard
import com.peakdevcol.project.hotelmanagement.domain.usecase.CurrentReportMonthUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.DiscardLostItemUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadClosedLostItemsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadPhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveLostItemsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReturnLostItemUseCase
import com.peakdevcol.project.hotelmanagement.ui.ScreenListeners
import com.peakdevcol.project.hotelmanagement.ui.currentorders.everyMinute
import com.peakdevcol.project.hotelmanagement.ui.tasks.PhotoLoad
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Instant

/** Decision 2A of the third PR of M15: the tabs of "Objetos olvidados". */
enum class LostItemsTab {
    STORED,
    CLOSED,
}

/** Returning or discarding an object asks something first. [error] is what the last attempt found wrong. */
sealed interface LostItemForm {
    val itemId: String
    val error: LostItemError?

    /** Decision 4A of the third PR of M15. */
    data class Return(override val itemId: String, val receiver: String = "", val contact: String = "", override val error: LostItemError? = null) : LostItemForm

    /** Decision 5A of the third PR of M15: the reason is asked only before its days pass. */
    data class Discard(override val itemId: String, val needsReason: Boolean, val reason: String = "", override val error: LostItemError? = null) : LostItemForm
}

data class LostItemsState(
    val tab: LostItemsTab = LostItemsTab.STORED,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val board: LostItemBoard = LostItemBoard(),
    val search: String = "",
    val month: ReportMonth? = null,
    val currentMonth: ReportMonth? = null,
    val closed: List<LostItemListing>? = null,
    val isLoadingClosed: Boolean = false,
    val closedFailed: Boolean = false,
    val openItemId: String? = null,
    val photo: PhotoLoad? = null,
    val isViewingPhoto: Boolean = false,
    val form: LostItemForm? = null,
    val isWorking: Boolean = false,
    /** The form to register an object from here, for what is found at reception. */
    val isRegistering: Boolean = false,
    val now: Instant = Instant.DISTANT_PAST,
) {
    val loadedPhoto: ByteArray? get() = (photo as? PhotoLoad.Loaded)?.jpeg

    /** The objects of the tab, with what is searched in their description, their place or their room. */
    val shown: List<LostItemListing>
        get() {
            val all = if (tab == LostItemsTab.STORED) board.stored else closed.orEmpty()
            val words = search.trim().lowercase()
            if (words.isEmpty()) return all
            return all.filter { listing ->
                listing.item.description.lowercase().contains(words) || listing.item.storedAt.lowercase().contains(words) || listing.roomNumber?.toString() == words
            }
        }

    val openItem: LostItemListing? get() = openItemId?.let { id -> (board.stored + closed.orEmpty()).firstOrNull { it.item.id == id } }

    fun isDueToDiscard(listing: LostItemListing): Boolean = listing.item.isDueToDiscard(now, board.settings)

    val canGoForward: Boolean get() = month != null && currentMonth != null && month < currentMonth
}

sealed interface LostItemsIntent {
    data class SelectTab(val tab: LostItemsTab) : LostItemsIntent
    data class SearchChange(val text: String) : LostItemsIntent
    data object PreviousMonth : LostItemsIntent
    data object NextMonth : LostItemsIntent
    data object RetryClosed : LostItemsIntent
    data class OpenItem(val itemId: String) : LostItemsIntent
    data object CloseItem : LostItemsIntent
    data object ViewPhoto : LostItemsIntent
    data object ClosePhoto : LostItemsIntent
    data object RetryPhoto : LostItemsIntent
    data class OpenReturn(val itemId: String) : LostItemsIntent
    data class ReceiverChange(val text: String) : LostItemsIntent
    data class ContactChange(val text: String) : LostItemsIntent
    data class OpenDiscard(val itemId: String) : LostItemsIntent
    data class ReasonChange(val text: String) : LostItemsIntent
    data object SubmitForm : LostItemsIntent
    data object DismissForm : LostItemsIntent
    data object Register : LostItemsIntent
    data object CloseRegister : LostItemsIntent
    data object Retry : LostItemsIntent
}

sealed interface LostItemsEffect {
    data class Returned(val description: String) : LostItemsEffect
    data class Discarded(val description: String) : LostItemsEffect
    data class Failed(val error: LostItemError) : LostItemsEffect
}

/** RF-LIM-07 with decisions 2A, 4A and 5A of the third PR of M15: what reception keeps, returns and discards. */
class LostItemsViewModel(
    private val observeLostItems: ObserveLostItemsUseCase,
    private val loadClosedLostItems: LoadClosedLostItemsUseCase,
    private val currentReportMonth: CurrentReportMonthUseCase,
    private val loadPhoto: LoadPhotoUseCase,
    private val returnLostItem: ReturnLostItemUseCase,
    private val discardLostItem: DiscardLostItemUseCase,
    minuteTicks: Flow<Instant> = everyMinute(),
) : ViewModel() {

    private val _state = MutableStateFlow(LostItemsState())
    val state: StateFlow<LostItemsState> = _state.asStateFlow()
    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)

    private val _effects = Channel<LostItemsEffect>(Channel.BUFFERED)
    val effects: Flow<LostItemsEffect> = _effects.receiveAsFlow()

    private var closedJob: Job? = null
    private var photoJob: Job? = null

    init {
        listenToStored()
        listeners.readAgainWhenShown(::readClosedAgain)
        listeners.listen("minuteTicks") { minuteTicks.collect { now -> _state.update { it.copy(now = now) } } }
    }

    fun onIntent(intent: LostItemsIntent) {
        when (intent) {
            is LostItemsIntent.SelectTab -> selectTab(intent.tab)
            is LostItemsIntent.SearchChange -> _state.update { it.copy(search = intent.text.take(MAX_SEARCH_LENGTH)) }
            LostItemsIntent.PreviousMonth -> _state.value.month?.previous()?.let(::loadClosed)
            LostItemsIntent.NextMonth -> if (_state.value.canGoForward) _state.value.month?.next()?.let(::loadClosed)
            LostItemsIntent.RetryClosed -> _state.value.month?.let(::loadClosed)
            is LostItemsIntent.OpenItem -> openItem(intent.itemId)
            LostItemsIntent.CloseItem -> closeItem()
            LostItemsIntent.ViewPhoto -> _state.update { it.copy(isViewingPhoto = it.loadedPhoto != null) }
            LostItemsIntent.ClosePhoto -> _state.update { it.copy(isViewingPhoto = false) }
            LostItemsIntent.RetryPhoto -> _state.value.openItem?.item?.photoId?.let(::showPhoto)
            is LostItemsIntent.OpenReturn -> openForm(intent.itemId) { LostItemForm.Return(it.item.id) }
            is LostItemsIntent.ReceiverChange -> editForm { (it as? LostItemForm.Return)?.copy(receiver = intent.text.take(MAX_RECEIVER_NAME_LENGTH), error = null) }
            is LostItemsIntent.ContactChange -> editForm { (it as? LostItemForm.Return)?.copy(contact = intent.text.take(MAX_RECEIVER_CONTACT_LENGTH), error = null) }
            is LostItemsIntent.OpenDiscard -> openForm(intent.itemId) { LostItemForm.Discard(it.item.id, needsReason = !_state.value.isDueToDiscard(it)) }
            is LostItemsIntent.ReasonChange -> editForm { (it as? LostItemForm.Discard)?.copy(reason = intent.text.take(MAX_TASK_TEXT_LENGTH), error = null) }
            LostItemsIntent.SubmitForm -> submitForm()
            LostItemsIntent.DismissForm -> _state.update { it.copy(form = null) }
            LostItemsIntent.Register -> _state.update { it.copy(isRegistering = true, openItemId = null, form = null) }
            LostItemsIntent.CloseRegister -> _state.update { it.copy(isRegistering = false) }
            LostItemsIntent.Retry -> listenToStored()
        }
    }

    private fun listenToStored() {
        _state.update { it.copy(isLoading = true, loadFailed = false) }
        listeners.listen("stored") {
            observeLostItems()
                .catch { _state.update { it.copy(isLoading = false, loadFailed = true) } }
                .collect { board -> _state.update { it.copy(isLoading = false, board = board) } }
        }
    }

    // RNF-12: the closed ones are read only once their tab is opened, a month at a time.
    private fun selectTab(tab: LostItemsTab) {
        _state.update { it.copy(tab = tab, openItemId = null, form = null) }
        if (tab != LostItemsTab.CLOSED || _state.value.closed != null || _state.value.isLoadingClosed) return
        viewModelScope.launch {
            val current = currentReportMonth()
            _state.update { it.copy(currentMonth = current) }
            loadClosed(current)
        }
    }

    /** The closed ones already shown are read again without hiding them meanwhile. */
    private fun readClosedAgain() {
        val month = _state.value.month ?: return
        if (_state.value.closed != null) loadClosed(month, showLoading = false)
    }

    private fun loadClosed(month: ReportMonth, showLoading: Boolean = true) {
        closedJob?.cancel()
        _state.update { it.copy(month = month, isLoadingClosed = showLoading, closedFailed = false) }
        closedJob = viewModelScope.launch {
            val result = loadClosedLostItems(month)
            _state.update { state ->
                if (state.month != month) return@update state
                result.fold(
                    onSuccess = { state.copy(isLoadingClosed = false, closed = it) },
                    onFailure = { state.copy(isLoadingClosed = false, closedFailed = true) },
                )
            }
        }
    }

    private fun openItem(itemId: String) {
        _state.update { it.copy(openItemId = itemId, photo = null, isViewingPhoto = false, form = null) }
        _state.value.openItem?.item?.photoId?.let(::showPhoto)
    }

    private fun closeItem() {
        photoJob?.cancel()
        _state.update { it.copy(openItemId = null, photo = null, isViewingPhoto = false, form = null) }
    }

    // V7: the photo is read only when its detail opens.
    private fun showPhoto(photoId: String) {
        photoJob?.cancel()
        _state.update { it.copy(photo = PhotoLoad.Loading(photoId)) }
        photoJob = viewModelScope.launch {
            val load = loadPhoto(photoId).fold(
                onSuccess = { photo -> photo?.let { PhotoLoad.Loaded(photoId, it.jpeg) } ?: PhotoLoad.Missing(photoId) },
                onFailure = { PhotoLoad.Failed(photoId) },
            )
            _state.update { state -> if (state.photo?.photoId == photoId) state.copy(photo = load) else state }
        }
    }

    private fun openForm(itemId: String, form: (LostItemListing) -> LostItemForm) {
        val listing = _state.value.board.stored.firstOrNull { it.item.id == itemId } ?: return
        _state.update { it.copy(form = form(listing)) }
    }

    private fun editForm(change: (LostItemForm) -> LostItemForm?) = _state.update { state ->
        state.copy(form = state.form?.let { form -> change(form) ?: form })
    }

    // A wrong field keeps the form open with its error; anything else closes it with a message.
    private fun submitForm() {
        val state = _state.value
        val form = state.form ?: return
        val listing = state.board.stored.firstOrNull { it.item.id == form.itemId } ?: return
        if (state.isWorking) return
        _state.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            val result = when (form) {
                is LostItemForm.Return -> returnLostItem(listing.item, form.receiver, form.contact)
                is LostItemForm.Discard -> discardLostItem(listing.item, form.reason)
            }
            val error = result.exceptionOrNull()?.let { it as? LostItemError ?: LostItemError.Unknown }
            val fieldError = error?.takeIf { it == LostItemError.BlankReceiver || it == LostItemError.BlankReason }
            _state.update { current ->
                current.copy(
                    isWorking = false,
                    form = fieldError?.let { form.withError(it) },
                    openItemId = current.openItemId.takeIf { fieldError != null },
                )
            }
            if (error == null) readClosedAgain()
            when {
                error == null && form is LostItemForm.Return -> _effects.send(LostItemsEffect.Returned(listing.item.description))
                error == null -> _effects.send(LostItemsEffect.Discarded(listing.item.description))
                fieldError == null -> _effects.send(LostItemsEffect.Failed(error))
            }
        }
    }

    private fun LostItemForm.withError(error: LostItemError): LostItemForm = when (this) {
        is LostItemForm.Return -> copy(error = error)
        is LostItemForm.Discard -> copy(error = error)
    }

    private companion object {
        const val MAX_SEARCH_LENGTH = 60
    }
}
