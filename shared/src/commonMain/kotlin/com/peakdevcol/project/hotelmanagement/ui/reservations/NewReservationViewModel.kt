package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.AvailableRoom
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.DEFAULT_NATIONALITY
import com.peakdevcol.project.hotelmanagement.domain.model.DocumentType
import com.peakdevcol.project.hotelmanagement.domain.model.Guest
import com.peakdevcol.project.hotelmanagement.domain.model.GuestError
import com.peakdevcol.project.hotelmanagement.domain.model.GuestFields
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_RESERVATION_NIGHTS
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_RESERVATION_NOTES_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_ROOM_CAPACITY
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationStart
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationSource
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.StayPrice
import com.peakdevcol.project.hotelmanagement.domain.model.canBeHandedOverAnyway
import com.peakdevcol.project.hotelmanagement.domain.model.status
import com.peakdevcol.project.hotelmanagement.domain.model.takingPeople
import com.peakdevcol.project.hotelmanagement.domain.usecase.CreateReservationUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FindFreeRoomsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.GetReservationContextUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadReservationToChangeUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ModifyReservationUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReservationChangeRequest
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReservationRequest
import com.peakdevcol.project.hotelmanagement.domain.usecase.GetRecentGuestsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveGuestUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SearchGuestsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.StayRequest
import com.peakdevcol.project.hotelmanagement.domain.usecase.WalkInUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** RF-RES-03: the free rooms for the chosen days and people. */
sealed interface RoomSearch {
    /** No days chosen yet. */
    data object NotAsked : RoomSearch
    data object Searching : RoomSearch
    data class Found(val rooms: List<AvailableRoom>) : RoomSearch
    data class Failed(val error: ReservationError) : RoomSearch
}

/** RF-RES-01: the guests found by what was typed. */
sealed interface GuestSearch {
    data object Idle : GuestSearch
    data object Searching : GuestSearch
    data class Found(val guests: List<Guest>) : GuestSearch
    data class Failed(val error: GuestError) : GuestSearch
}

/** A guest being created, or completed when [existing] is not null (decision 5A). */
data class GuestForm(
    val existing: Guest? = null,
    val fullName: String = "",
    val phone: String = "",
    val documentType: DocumentType? = null,
    val documentNumber: String = "",
    val nationality: String = DEFAULT_NATIONALITY,
    val email: String = "",
    /** The field the last attempt to save found wrong. */
    val error: GuestError? = null,
) {
    fun toFields() = GuestFields(fullName, phone, documentType, documentNumber, nationality, email)

    // S9: personal data never reaches a log through the text of the object.
    override fun toString(): String = "GuestForm(existing=${existing?.id}, error=$error)"
}

data class NewReservationState(
    val isStarting: Boolean = true,
    /** RF-RES-05: the reservation being changed, as the server had it; null for a new one. */
    val changing: Reservation? = null,
    /** Why the reservation to change could not be opened. */
    val loadError: ReservationError? = null,
    /** The first day a reservation can take: the operational day (P17). */
    val today: CalendarDate? = null,
    /** RF-RES-02: only an administrator changes the base rate. */
    val canChangeRate: Boolean = false,
    val stay: Stay? = null,
    val isPickingDates: Boolean = false,
    val adults: Int = 1,
    val children: Int = 0,
    /** The free rooms of every capacity; the people only narrow them ([listedRooms]). */
    val roomSearch: RoomSearch = RoomSearch.NotAsked,
    /** The free rooms of the last search, shown dimmed while other days are searched. */
    val previousRooms: List<AvailableRoom> = emptyList(),
    val roomId: String? = null,
    /** The room selector while it is open. */
    val roomPicker: RoomPicker? = null,
    val guestQuery: String = "",
    val guestSearch: GuestSearch = GuestSearch.Idle,
    /** RF-RES-01: the last guests created, shown while nothing is typed. */
    val recentGuests: List<Guest> = emptyList(),
    val guest: Guest? = null,
    val guestForm: GuestForm? = null,
    val isSavingGuest: Boolean = false,
    val source: ReservationSource = ReservationSource.DIRECT,
    /** The rate an administrator types, in pesos. */
    val rateText: String = "",
    val notes: String = "",
    val isReserving: Boolean = false,
    /** Why the last attempt to reserve failed. */
    val error: ReservationError? = null,
    /** RF-EST-02 with decision 3A: the guest is at the front desk, so the stay starts today and ends in the check-in. */
    val walkIn: Boolean = false,
    /** What the check-in asks for, when [walkIn]. */
    val checkInForm: CheckInForm = CheckInForm(),
) {
    /**
     * RF-RES-03: the free rooms that take the people, from the last search even while another one
     * runs. For a guest at the front desk, only those that can be handed over (RF-EST-03):
     * Disponible, or, for an administrator, free and still being cleaned.
     */
    val listedRooms: List<AvailableRoom>
        get() {
            val freeRooms = when (val search = roomSearch) {
                is RoomSearch.Found -> search.rooms
                RoomSearch.Searching -> previousRooms
                else -> emptyList()
            }
            return freeRooms.takingPeople(adults, children).filter { available ->
                !walkIn || available.room.status == RoomStatus.AVAILABLE || (canChangeRate && available.room.canBeHandedOverAnyway)
            }
        }

    /** The rooms that can be chosen: none while the days are being searched. */
    val availableRooms: List<AvailableRoom> get() = if (roomSearch is RoomSearch.Found) listedRooms else emptyList()

    val selectedRoom: AvailableRoom? get() = availableRooms.firstOrNull { it.room.id == roomId }

    /** The rate of each night: the one an administrator typed, or the base rate of the type. */
    val nightlyRate: Long? get() = selectedRoom?.let { room -> if (canChangeRate) rateText.toLongOrNull() else room.nightlyRate }

    val price: StayPrice?
        get() {
            val nights = stay?.nightCount ?: return null
            val rate = nightlyRate?.takeIf { it > 0 } ?: return null
            return StayPrice(nightlyRate = rate, nights = nights, taxRate = selectedRoom?.taxRate ?: 0)
        }

    val canReserve: Boolean get() = price != null && guest != null && !isReserving

    val isChange: Boolean get() = changing != null

    /** RF-EST-03: an administrator hands over a room that is not Disponible with a reason. */
    val needsHandoverReason: Boolean get() = walkIn && selectedRoom?.let { it.room.status != RoomStatus.AVAILABLE } == true
}

sealed interface NewReservationIntent {
    data object PickDates : NewReservationIntent
    data object DismissDates : NewReservationIntent
    data class DatesChosen(val firstEpochDay: Long, val lastEpochDay: Long) : NewReservationIntent
    data class AdultsChange(val count: Int) : NewReservationIntent
    data class ChildrenChange(val count: Int) : NewReservationIntent
    data object RetryRooms : NewReservationIntent
    data class SelectRoom(val roomId: String) : NewReservationIntent
    data class RoomPickerChange(val intent: RoomPickerIntent) : NewReservationIntent
    data class GuestQueryChange(val text: String) : NewReservationIntent
    data class SelectGuest(val guestId: String) : NewReservationIntent
    data object ChangeGuest : NewReservationIntent
    data object NewGuest : NewReservationIntent
    data object EditGuest : NewReservationIntent
    data class GuestNameChange(val text: String) : NewReservationIntent
    data class GuestPhoneChange(val text: String) : NewReservationIntent
    data class DocumentTypeSelect(val type: DocumentType?) : NewReservationIntent
    data class DocumentNumberChange(val text: String) : NewReservationIntent
    data class NationalityChange(val text: String) : NewReservationIntent
    data class EmailChange(val text: String) : NewReservationIntent
    data object SaveGuest : NewReservationIntent
    data object DismissGuestForm : NewReservationIntent
    data class SourceSelect(val source: ReservationSource) : NewReservationIntent
    data class RateChange(val text: String) : NewReservationIntent
    data class NotesChange(val text: String) : NewReservationIntent
    data object Reserve : NewReservationIntent

    /** RF-EST-02: "Llega ahora". */
    data class WalkInChange(val walkIn: Boolean) : NewReservationIntent
    data class NightsChange(val nights: Int) : NewReservationIntent
    data class CheckInFormChange(val intent: CheckInFormIntent) : NewReservationIntent
}

sealed interface NewReservationEffect {
    data class Reserved(val guestName: String, val roomNumber: Int) : NewReservationEffect
    data class Changed(val guestName: String, val roomNumber: Int) : NewReservationEffect
    data class CheckedIn(val reservationId: String, val guestName: String, val roomNumber: Int) : NewReservationEffect
    data class GuestFailed(val error: GuestError) : NewReservationEffect
}

/**
 * What the screen opens on: a reservation from nothing, from a free night of the calendar
 * ([start], decision 1A of the third PR of M11), or the change of [reservationId] (RF-RES-05).
 * With [walkIn], the guest arrives now, in [walkInRoomId] when it opens from the board (decision 3A of M12).
 */
data class NewReservationArguments(
    val reservationId: String? = null,
    val start: ReservationStart? = null,
    val walkIn: Boolean = false,
    val walkInRoomId: String? = null,
)

/**
 * RF-RES-01 to RF-RES-03: a reservation in one screen. The days and the people find the free
 * rooms; the guest is searched, or created with the name and the phone (decision 5A). With a
 * reservation to change, the same screen changes it (RF-RES-05), and its guest stays (decision 2A).
 */
class NewReservationViewModel(
    private val arguments: NewReservationArguments,
    private val getReservationContext: GetReservationContextUseCase,
    private val findFreeRooms: FindFreeRoomsUseCase,
    private val searchGuests: SearchGuestsUseCase,
    private val getRecentGuests: GetRecentGuestsUseCase,
    private val saveGuest: SaveGuestUseCase,
    private val createReservation: CreateReservationUseCase,
    private val loadReservationToChange: LoadReservationToChangeUseCase,
    private val modifyReservation: ModifyReservationUseCase,
    private val walkInGuest: WalkInUseCase,
    /** RNF-12: each search reads up to 20 guests, so it waits for a pause in the typing. */
    private val guestSearchDelay: Duration = GUEST_SEARCH_DELAY,
    /** RNF-12: each search reads the nights of the range, so a run of taps on the nights makes one. */
    private val roomSearchDelay: Duration = ROOM_SEARCH_DELAY,
) : ViewModel() {

    private val _state = MutableStateFlow(NewReservationState())
    val state: StateFlow<NewReservationState> = _state.asStateFlow()

    private val _effects = Channel<NewReservationEffect>(Channel.BUFFERED)
    val effects: Flow<NewReservationEffect> = _effects.receiveAsFlow()

    private var roomJob: Job? = null
    private var guestJob: Job? = null

    init {
        viewModelScope.launch {
            val context = getReservationContext()
            _state.update { it.copy(today = context.today, canChangeRate = context.canChangeRate) }
            val reservationId = arguments.reservationId
            val start = arguments.start
            if (reservationId == null) launch { loadRecentGuests() }
            when {
                reservationId != null -> startChange(reservationId)
                arguments.walkIn -> {
                    _state.update { it.copy(isStarting = false, roomId = arguments.walkInRoomId) }
                    changeWalkIn(walkIn = true)
                }
                start != null && start.checkIn >= context.today -> startFrom(start)
                else -> _state.update { it.copy(isStarting = false) }
            }
        }
    }

    // One night in the room touched on the calendar; the free rooms are searched as always.
    private fun startFrom(start: ReservationStart) {
        _state.update { it.copy(isStarting = false, stay = Stay(start.checkIn, start.checkIn.plusDays(1)), roomId = start.roomId) }
        searchRooms()
    }

    private suspend fun startChange(reservationId: String) {
        loadReservationToChange(reservationId).fold(
            onSuccess = { (reservation, guest) ->
                _state.update {
                    it.copy(
                        isStarting = false,
                        changing = reservation,
                        stay = reservation.stay,
                        adults = reservation.adults,
                        children = reservation.children,
                        roomId = reservation.roomId,
                        guest = guest,
                        source = reservation.source,
                        notes = reservation.notes,
                        rateText = reservation.nightlyRates.first().toString(),
                    )
                }
                searchRooms()
            },
            onFailure = { error -> _state.update { it.copy(isStarting = false, loadError = error as? ReservationError ?: ReservationError.Unknown) } },
        )
    }

    fun onIntent(intent: NewReservationIntent) {
        when (intent) {
            NewReservationIntent.PickDates -> _state.update { it.copy(isPickingDates = true) }
            NewReservationIntent.DismissDates -> _state.update { it.copy(isPickingDates = false) }
            is NewReservationIntent.DatesChosen -> chooseDates(intent.firstEpochDay, intent.lastEpochDay)
            is NewReservationIntent.AdultsChange -> changePeople { it.copy(adults = intent.count.coerceIn(1, MAX_ROOM_CAPACITY)) }
            is NewReservationIntent.ChildrenChange -> changePeople { it.copy(children = intent.count.coerceIn(0, MAX_ROOM_CAPACITY - 1)) }
            NewReservationIntent.RetryRooms -> searchRooms()
            is NewReservationIntent.SelectRoom -> selectRoom(intent.roomId)
            is NewReservationIntent.RoomPickerChange -> changeRoomPicker(intent.intent)
            is NewReservationIntent.GuestQueryChange -> typeGuestQuery(intent.text)
            is NewReservationIntent.SelectGuest -> selectGuest(intent.guestId)
            NewReservationIntent.ChangeGuest -> _state.update { if (it.isChange) it else it.copy(guest = null, error = null) }
            NewReservationIntent.NewGuest -> _state.update { it.copy(guestForm = newGuestForm(it.guestQuery)) }
            NewReservationIntent.EditGuest -> _state.update { state -> state.copy(guestForm = state.guest?.let(::formOf)) }
            is NewReservationIntent.GuestNameChange -> editGuestForm { it.copy(fullName = intent.text) }
            is NewReservationIntent.GuestPhoneChange -> editGuestForm { it.copy(phone = intent.text) }
            is NewReservationIntent.DocumentTypeSelect -> editGuestForm { it.copy(documentType = intent.type.takeIf { type -> type != it.documentType }) }
            is NewReservationIntent.DocumentNumberChange -> editGuestForm { it.copy(documentNumber = intent.text) }
            is NewReservationIntent.NationalityChange -> editGuestForm { it.copy(nationality = intent.text) }
            is NewReservationIntent.EmailChange -> editGuestForm { it.copy(email = intent.text) }
            NewReservationIntent.SaveGuest -> saveGuestForm()
            NewReservationIntent.DismissGuestForm -> _state.update { it.copy(guestForm = null) }
            is NewReservationIntent.SourceSelect -> _state.update { it.copy(source = intent.source) }
            is NewReservationIntent.RateChange -> _state.update { it.copy(rateText = intent.text.filter(Char::isDigit).take(MAX_RATE_DIGITS), error = null) }
            is NewReservationIntent.NotesChange -> _state.update { it.copy(notes = intent.text.take(MAX_RESERVATION_NOTES_LENGTH)) }
            NewReservationIntent.Reserve -> reserve()
            is NewReservationIntent.WalkInChange -> changeWalkIn(intent.walkIn)
            is NewReservationIntent.NightsChange -> changeNights(intent.nights)
            is NewReservationIntent.CheckInFormChange -> _state.update { it.copy(checkInForm = it.checkInForm.reduce(intent.intent), error = null) }
        }
    }

    // RF-EST-02: the stay starts on the operational day; its nights are kept when there were some.
    private fun changeWalkIn(walkIn: Boolean) {
        val state = _state.value
        val today = state.today ?: return
        if (state.isChange || walkIn == state.walkIn) return
        val nights = state.stay?.nightCount?.coerceIn(1, MAX_RESERVATION_NIGHTS) ?: 1
        _state.update {
            it.copy(
                walkIn = walkIn,
                stay = if (walkIn) Stay(today, today.plusDays(nights.toLong())) else it.stay,
                checkInForm = CheckInForm.of(it.guest, it.adults, it.children),
                error = null,
            )
        }
        if (_state.value.stay != null) searchRooms()
    }

    private fun changeNights(nights: Int) {
        val today = _state.value.today ?: return
        if (!_state.value.walkIn) return
        _state.update { it.copy(stay = Stay(today, today.plusDays(nights.coerceIn(1, MAX_RESERVATION_NIGHTS).toLong())), error = null) }
        searchRooms(after = roomSearchDelay)
    }

    private fun chooseDates(firstEpochDay: Long, lastEpochDay: Long) {
        val stay = Stay(CalendarDate.fromEpochDay(firstEpochDay), CalendarDate.fromEpochDay(lastEpochDay))
        _state.update { it.copy(stay = stay, isPickingDates = false, error = null) }
        searchRooms()
    }

    // The search already holds the free rooms of every capacity, so the people only narrow them.
    // While a search runs, its result settles the chosen room.
    private fun changePeople(change: (NewReservationState) -> NewReservationState) = _state.update { state ->
        val changed = change(state).let { it.copy(error = null, checkInForm = it.checkInForm.resizedFor(it.adults, it.children)) }
        if (changed.roomSearch is RoomSearch.Found) changed.keepingChosenRoomIfListed() else changed
    }

    private fun searchRooms(after: Duration = Duration.ZERO) {
        if (_state.value.stay == null) return
        roomJob?.cancel()
        _state.update { it.copy(roomSearch = RoomSearch.Searching, previousRooms = it.lastFreeRooms(), roomPicker = null) }
        roomJob = viewModelScope.launch {
            delay(after)
            val state = _state.value
            val stay = state.stay ?: return@launch
            val search = findFreeRooms(stay, changing = state.changing).fold(
                onSuccess = { RoomSearch.Found(it) },
                onFailure = { RoomSearch.Failed(it as? ReservationError ?: ReservationError.Unknown) },
            )
            _state.update { current -> current.copy(roomSearch = search, previousRooms = emptyList()).keepingChosenRoomIfListed() }
        }
    }

    private fun NewReservationState.lastFreeRooms(): List<AvailableRoom> = when (val search = roomSearch) {
        is RoomSearch.Found -> search.rooms
        RoomSearch.Searching -> previousRooms
        else -> emptyList()
    }

    // A room that is no longer free, or no longer takes everyone, stops being the chosen one.
    private fun NewReservationState.keepingChosenRoomIfListed(): NewReservationState {
        val chosen = listedRooms.firstOrNull { it.room.id == roomId }
        return copy(roomId = chosen?.room?.id, rateText = if (chosen == null) "" else rateText.ifEmpty { chosen.nightlyRate.toString() })
    }

    // Choosing a room closes the selector.
    private fun selectRoom(roomId: String) = _state.update { state ->
        val room = state.availableRooms.firstOrNull { it.room.id == roomId } ?: return@update state
        state.copy(roomId = roomId, rateText = room.nightlyRate.toString(), roomPicker = null, error = null)
    }

    // The selector opens only on rooms that can be chosen.
    private fun changeRoomPicker(intent: RoomPickerIntent) = _state.update { state ->
        if (intent == RoomPickerIntent.Open && state.availableRooms.isEmpty()) return@update state
        state.copy(roomPicker = state.roomPicker.reduce(intent))
    }

    private fun typeGuestQuery(text: String) {
        _state.update { it.copy(guestQuery = text) }
        guestJob?.cancel()
        guestJob = viewModelScope.launch {
            delay(guestSearchDelay)
            if (text.isBlank()) {
                _state.update { it.copy(guestSearch = GuestSearch.Idle) }
                return@launch
            }
            _state.update { it.copy(guestSearch = GuestSearch.Searching) }
            val search = searchGuests(text).fold(
                onSuccess = { GuestSearch.Found(it) },
                onFailure = { GuestSearch.Failed(it as? GuestError ?: GuestError.Unknown) },
            )
            _state.update { it.copy(guestSearch = search) }
        }
    }

    // A failed reading leaves the list empty: the search and the new guest still work.
    private suspend fun loadRecentGuests() {
        val recent = getRecentGuests().getOrDefault(emptyList())
        _state.update { it.copy(recentGuests = recent) }
    }

    private fun selectGuest(guestId: String) = _state.update { state ->
        val shown = (state.guestSearch as? GuestSearch.Found)?.guests.orEmpty() + state.recentGuests
        val found = shown.firstOrNull { it.id == guestId } ?: return@update state
        state.copy(guest = found, guestQuery = "", guestSearch = GuestSearch.Idle, error = null, checkInForm = CheckInForm.of(found, state.adults, state.children))
    }

    // What was typed to search starts the new guest: a document if it has digits, a name otherwise.
    private fun newGuestForm(query: String): GuestForm {
        val typed = query.trim()
        return if (typed.any(Char::isDigit)) GuestForm(documentNumber = typed) else GuestForm(fullName = typed)
    }

    private fun formOf(guest: Guest) = GuestForm(
        existing = guest,
        fullName = guest.fullName,
        phone = guest.phone,
        documentType = guest.documentType,
        documentNumber = guest.documentNumber.orEmpty(),
        nationality = guest.nationality.orEmpty(),
        email = guest.email.orEmpty(),
    )

    private fun editGuestForm(change: (GuestForm) -> GuestForm) = _state.update { state ->
        state.copy(guestForm = state.guestForm?.let { change(it).copy(error = null) })
    }

    // A wrong field keeps the form open with its error; anything else closes it.
    private fun saveGuestForm() {
        val form = _state.value.guestForm ?: return
        if (_state.value.isSavingGuest) return
        _state.update { it.copy(isSavingGuest = true) }
        viewModelScope.launch {
            val result = saveGuest(form.existing, form.toFields())
            val error = result.exceptionOrNull()?.let { it as? GuestError ?: GuestError.Unknown }
            val fieldError = error.takeIf { it in GUEST_FIELD_ERRORS }
            _state.update { state ->
                state.copy(
                    isSavingGuest = false,
                    guestForm = fieldError?.let { form.copy(error = it) },
                    guest = result.getOrNull() ?: state.guest,
                    checkInForm = result.getOrNull()?.let { saved -> CheckInForm.of(saved, state.adults, state.children) } ?: state.checkInForm,
                    guestQuery = if (result.isSuccess) "" else state.guestQuery,
                    guestSearch = if (result.isSuccess) GuestSearch.Idle else state.guestSearch,
                    error = null,
                )
            }
            if (error != null && fieldError == null) _effects.send(NewReservationEffect.GuestFailed(error))
        }
    }

    // RF-RES-03: if someone took a night in the meantime, the free rooms are searched again.
    private fun reserve() {
        val state = _state.value
        val stay = state.stay ?: return
        if (!state.canReserve) return
        _state.update { it.copy(isReserving = true, error = null) }
        viewModelScope.launch {
            val stayRequest = StayRequest(state.roomId, stay, state.adults, state.children, state.nightlyRate)
            val original = state.changing
            val request = ReservationRequest(state.guest, state.roomId, stay, state.adults, state.children, state.nightlyRate, state.source, state.notes)
            val result = when {
                original != null -> modifyReservation(original, ReservationChangeRequest(stayRequest, state.source, state.notes))
                state.walkIn -> walkInGuest(request, state.checkInForm.toDetails().let { if (state.needsHandoverReason) it else it.copy(handoverReason = "") })
                else -> createReservation(request)
            }
            result.fold(
                onSuccess = { reservation ->
                    _state.update { it.copy(isReserving = false) }
                    val done = when {
                        original != null -> NewReservationEffect.Changed(reservation.guestName, reservation.roomNumber)
                        state.walkIn -> NewReservationEffect.CheckedIn(reservation.id, reservation.guestName, reservation.roomNumber)
                        else -> NewReservationEffect.Reserved(reservation.guestName, reservation.roomNumber)
                    }
                    _effects.send(done)
                },
                onFailure = { failure ->
                    val error = failure as? ReservationError ?: ReservationError.Unknown
                    _state.update { it.copy(isReserving = false, error = error) }
                    if (error is ReservationError.NightsTaken) searchRooms()
                },
            )
        }
    }

    private companion object {
        val GUEST_SEARCH_DELAY = 400.milliseconds
        val ROOM_SEARCH_DELAY = 400.milliseconds
        const val MAX_RATE_DIGITS = 9
        val GUEST_FIELD_ERRORS = setOf(
            GuestError.BlankName,
            GuestError.InvalidPhone,
            GuestError.IncompleteDocument,
            GuestError.DuplicateDocument,
            GuestError.InvalidEmail,
        )
    }
}
