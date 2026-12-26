package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.ArrivalStep
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyCalendar
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyPeriod
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancySpan
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationHistory
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationStart
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TodayReservations
import com.peakdevcol.project.hotelmanagement.domain.model.isOverdue
import com.peakdevcol.project.hotelmanagement.domain.model.matches
import com.peakdevcol.project.hotelmanagement.domain.usecase.CancelReservationUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.GetReservationContextUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.IsDayPanelHiddenUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadLaterReservationsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadReservationHistoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.MarkNoShowUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveFrontDeskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveOccupancyUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveUpcomingReservationsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.PrioritizeTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveDayPanelHiddenUseCase
import com.peakdevcol.project.hotelmanagement.ui.ScreenListeners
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

/** Decision 2A of M11 and decision 2A of M12: the tabs of "Reservas". */
enum class ReservationsTab {
    TODAY,

    /** RF-EST-04: the guests in the hotel. */
    IN_HOUSE,
    UPCOMING,
    CALENDAR,
}

/** Decision 4A of the reads plan: how the reservations after the live days are being read. */
enum class LaterLoad { IDLE, LOADING, FAILED }

/** The reservations that arrive on one day. */
data class ArrivalDay(val date: CalendarDate, val reservations: List<Reservation>)

/** Decision 1A: the history of the open reservation, read when it opens. */
sealed interface HistoryLoad {
    data object Loading : HistoryLoad
    data class Loaded(val history: ReservationHistory) : HistoryLoad
    data object Failed : HistoryLoad
}

data class ReservationsState(
    val tab: ReservationsTab = ReservationsTab.TODAY,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    /** "Próximas": the ones of the live days, by arrival and room. */
    val reservations: List<Reservation> = emptyList(),
    /** Decision 4A of the reads plan: the ones after the live days, read on demand, as the server gave them. */
    val later: List<Reservation> = emptyList(),
    val laterLoad: LaterLoad = LaterLoad.IDLE,
    /** Until the first page is read, there may be more. */
    val hasMoreLater: Boolean = true,
    /** Narrows what is loaded, the lists and the calendar, by the name of the guest or the number of the room. */
    val query: String = "",
    /** On the phone, the search field takes the place of the title. */
    val isSearching: Boolean = false,
    /** "Hoy": null while it is read. */
    val today: TodayReservations? = null,
    val todayFailed: Boolean = false,
    /** RF-LIM-02: the arrivals whose cleaning is being put first, so it is not sent twice. */
    val prioritizingIds: Set<String> = emptySet(),
    val openReservationId: String? = null,
    val history: HistoryLoad? = null,
    /** RF-RES-06: the reason being typed, or null when the reservation is not being cancelled. */
    val cancelReason: String? = null,
    /** A cancellation or a "no llegó" waiting for the server, so it is not sent twice. */
    val isClosing: Boolean = false,
    /** Why the last cancellation or "no llegó" failed. */
    val closeError: ReservationError? = null,
    /** RF-RES-04: the days the calendar shows, null until its tab is first opened. */
    val calendarPeriod: OccupancyPeriod? = null,
    /** The calendar of [calendarPeriod], null while it is read. */
    val occupancy: OccupancyCalendar? = null,
    val occupancyFailed: Boolean = false,
    /** The operational day, so the calendar marks today and does not offer nights that are over. */
    val calendarToday: CalendarDate? = null,
    /** There is room for the calendar beside the panel of the day, in place of the tabs. */
    val calendarBeside: Boolean = false,
    /** The panel of the day was hidden on this device, so the calendar takes the whole width. */
    val isDayPanelHidden: Boolean = false,
) {
    /** The lists of the day narrowed by [query]. */
    val shownToday: TodayReservations? get() = today?.matching(query)

    /** The weeks that fit: one beside the panel, two without it. */
    val weeksSpan: OccupancySpan get() = if (calendarBeside && !isDayPanelHidden) OccupancySpan.WEEK else OccupancySpan.TWO_WEEKS

    /** The days of [calendarPeriod], from the ones read. */
    val periodOccupancy: OccupancyCalendar?
        get() = calendarPeriod?.let { period -> occupancy?.takeIf { period in it.period }?.showing(period) }

    /** Nothing confirmed in the live days, nor after them. */
    val hasNoUpcoming: Boolean get() = reservations.isEmpty() && later.isEmpty() && !hasMoreLater

    val arrivalDays: List<ArrivalDay>
        get() = (reservations + later)
            .distinctBy { it.id }
            .filter { it.matches(query) }
            .sortedWith(compareBy({ it.stay.checkIn }, { it.roomNumber }))
            .groupBy { it.stay.checkIn }
            .map { (date, reservations) -> ArrivalDay(date, reservations) }

    val openReservation: Reservation?
        get() = openReservationId?.let { id ->
            today?.reservationOf(id) ?: (reservations + later).firstOrNull { it.id == id } ?: occupancy?.reservationOf(id)
        }

    /** Only a confirmed reservation is changed or cancelled; the stays of the hotel belong to M12. */
    val canChangeOpenReservation: Boolean get() = openReservation?.state == ReservationState.CONFIRMED

    /** Decision 4A of M12: the check-in is made on the operational day of the arrival. */
    val canCheckInOpen: Boolean
        get() {
            val day = today?.today ?: return false
            val reservation = openReservation ?: return false
            return reservation.state == ReservationState.CONFIRMED && reservation.stay.checkIn == day
        }

    /** RF-RES-07: once the operational day of its arrival is over. */
    val canMarkOpenAsNoShow: Boolean
        get() {
            val day = today?.today ?: return false
            return openReservation?.isOverdue(day) == true
        }
}

sealed interface ReservationsIntent {
    data class SelectTab(val tab: ReservationsTab) : ReservationsIntent
    data class QueryChange(val text: String) : ReservationsIntent

    /** Decision 4A of the reads plan: the next page of the reservations after the live days. */
    data object LoadLater : ReservationsIntent
    data class OpenReservation(val reservationId: String) : ReservationsIntent
    data object CloseReservation : ReservationsIntent
    data object NewReservation : ReservationsIntent
    data object ChangeReservation : ReservationsIntent
    data object StartCancel : ReservationsIntent
    data class CancelReasonChange(val text: String) : ReservationsIntent
    data object ConfirmCancel : ReservationsIntent
    data object DismissCancel : ReservationsIntent
    data object MarkNoShow : ReservationsIntent

    /** RF-EST-01. */
    data object CheckIn : ReservationsIntent

    data object OpenSearch : ReservationsIntent
    data object CloseSearch : ReservationsIntent

    /** Decision of 2026-12-12: the check-in straight from an arrival of "Hoy", without opening the reservation. */
    data class CheckInArrival(val reservationId: String) : ReservationsIntent

    /** Redesign of 2026-12-26: the cleaning of the room of an arrival goes first (RF-LIM-02). */
    data class PrioritizeArrival(val reservationId: String) : ReservationsIntent

    /** The room of an arrival is in maintenance, so the reservation goes to another one (RF-RES-05). */
    data class ChangeRoomOfArrival(val reservationId: String) : ReservationsIntent

    /** RF-EST-07: the check-out straight from a departure, with what is left to charge. */
    data class CheckOutDeparture(val reservationId: String) : ReservationsIntent
    data object Retry : ReservationsIntent

    /** RF-RES-04. */
    data class SelectSpan(val span: OccupancySpan) : ReservationsIntent

    /** The window became wide enough for the calendar beside the panel of the day, or stopped being it. */
    data class PlaceCalendar(val beside: Boolean) : ReservationsIntent
    data class HideDayPanel(val hidden: Boolean) : ReservationsIntent
    data object PreviousPeriod : ReservationsIntent
    data object NextPeriod : ReservationsIntent
    data object CalendarToday : ReservationsIntent

    /** Decision 1A of the third PR of M11: a free night of a room starts a reservation there. */
    data class ReserveNight(val roomId: String, val night: CalendarDate) : ReservationsIntent
}

sealed interface ReservationsEffect {
    /** A null [start] is a reservation from nothing. */
    data class NavigateToNewReservation(val start: ReservationStart? = null) : ReservationsEffect
    data class NavigateToChange(val reservationId: String) : ReservationsEffect
    data class NavigateToCheckIn(val reservationId: String) : ReservationsEffect
    data class Cancelled(val guestName: String) : ReservationsEffect
    data class MarkedNoShow(val guestName: String) : ReservationsEffect

    /** Decision 2A of M12: a stay in the hotel opens its own screen, with its payments and its check-out. */
    data class NavigateToStay(val reservationId: String) : ReservationsEffect

    /** The stay with its check-out already open. Nothing is charged until it is confirmed there. */
    data class NavigateToCheckOut(val reservationId: String) : ReservationsEffect
    data class CleaningPrioritized(val roomNumber: Int) : ReservationsEffect
    data class PrioritizeFailed(val error: TaskError) : ReservationsEffect
}

/**
 * Decision 2A of M11: "Hoy", "Próximas" and the calendar (RF-RES-04), live, and the detail of a
 * reservation, where it is changed (RF-RES-05), cancelled (RF-RES-06) or marked as not arrived (RF-RES-07).
 */
class ReservationsViewModel(
    private val observeUpcomingReservations: ObserveUpcomingReservationsUseCase,
    private val loadLaterReservations: LoadLaterReservationsUseCase,
    private val observeFrontDesk: ObserveFrontDeskUseCase,
    private val loadReservationHistory: LoadReservationHistoryUseCase,
    private val cancelReservation: CancelReservationUseCase,
    private val markNoShow: MarkNoShowUseCase,
    private val observeOccupancy: ObserveOccupancyUseCase,
    private val getReservationContext: GetReservationContextUseCase,
    private val prioritizeTask: PrioritizeTaskUseCase,
    isDayPanelHidden: IsDayPanelHiddenUseCase,
    private val saveDayPanelHidden: SaveDayPanelHiddenUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ReservationsState(isDayPanelHidden = isDayPanelHidden()))
    val state: StateFlow<ReservationsState> = _state.asStateFlow()
    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)

    private val _effects = Channel<ReservationsEffect>(Channel.BUFFERED)
    val effects: Flow<ReservationsEffect> = _effects.receiveAsFlow()

    private var historyJob: Job? = null

    /** The days of the calendar being listened to, which may be more than the ones shown. */
    private var readPeriod: OccupancyPeriod? = null

    init {
        listenToUpcoming()
        listenToToday()
        listeners.readAgainWhenShown { _state.value.openReservation?.let(::readHistory) }
    }

    fun onIntent(intent: ReservationsIntent) {
        when (intent) {
            is ReservationsIntent.SelectTab -> selectTab(intent.tab)
            is ReservationsIntent.QueryChange -> _state.update { it.copy(query = intent.text) }
            ReservationsIntent.LoadLater -> loadLater()
            is ReservationsIntent.OpenReservation -> open(intent.reservationId)
            ReservationsIntent.CloseReservation -> close()
            ReservationsIntent.NewReservation -> _effects.trySend(ReservationsEffect.NavigateToNewReservation())
            ReservationsIntent.ChangeReservation -> changeOpenReservation()
            ReservationsIntent.StartCancel -> _state.update { it.copy(cancelReason = "", closeError = null) }
            is ReservationsIntent.CancelReasonChange -> _state.update { it.copy(cancelReason = intent.text, closeError = null) }
            ReservationsIntent.ConfirmCancel -> cancel()
            ReservationsIntent.DismissCancel -> _state.update { it.copy(cancelReason = null, closeError = null) }
            ReservationsIntent.MarkNoShow -> markOpenAsNoShow()
            ReservationsIntent.CheckIn -> checkInOpen()
            is ReservationsIntent.CheckInArrival -> checkInArrival(intent.reservationId)
            is ReservationsIntent.PrioritizeArrival -> prioritizeArrival(intent.reservationId)
            is ReservationsIntent.ChangeRoomOfArrival -> changeRoomOfArrival(intent.reservationId)
            is ReservationsIntent.CheckOutDeparture -> checkOutDeparture(intent.reservationId)
            ReservationsIntent.OpenSearch -> _state.update { it.copy(isSearching = true) }
            ReservationsIntent.CloseSearch -> _state.update { it.copy(isSearching = false, query = "") }
            ReservationsIntent.Retry -> {
                listenToUpcoming()
                listenToToday()
                readPeriod?.let(::listenToOccupancy)
            }
            is ReservationsIntent.PlaceCalendar -> placeCalendar(intent.beside)
            is ReservationsIntent.HideDayPanel -> hideDayPanel(intent.hidden)
            is ReservationsIntent.SelectSpan -> changePeriod { period, today -> period.inSpan(intent.span, today) }
            ReservationsIntent.PreviousPeriod -> changePeriod { period, _ -> period.previous() }
            ReservationsIntent.NextPeriod -> changePeriod { period, _ -> period.next() }
            ReservationsIntent.CalendarToday -> changePeriod { period, today -> OccupancyPeriod.from(today, period.span) }
            is ReservationsIntent.ReserveNight -> reserveNight(intent.roomId, intent.night)
        }
    }

    private fun selectTab(tab: ReservationsTab) {
        _state.update { it.copy(tab = tab) }
        if (tab == ReservationsTab.CALENDAR) openCalendar()
    }

    private fun placeCalendar(beside: Boolean) {
        _state.update { it.copy(calendarBeside = beside) }
        if (beside) openCalendar()
        fitWeeks()
    }

    private fun hideDayPanel(hidden: Boolean) {
        _state.update { it.copy(isDayPanelHidden = hidden) }
        saveDayPanelHidden(hidden)
        fitWeeks()
    }

    // RF-RES-04: the calendar is read only once it is in sight (RNF-12), on the weeks from today (decision 2A).
    private fun openCalendar() {
        if (_state.value.calendarPeriod != null) return
        viewModelScope.launch {
            val today = getReservationContext().today
            if (_state.value.calendarPeriod == null) showCalendarFrom(today)
        }
    }

    private fun showCalendarFrom(today: CalendarDate) {
        val span = _state.value.calendarPeriod?.span ?: _state.value.weeksSpan
        _state.update { it.copy(calendarToday = today) }
        show(OccupancyPeriod.from(today, span), today)
    }

    private fun fitWeeks() = changePeriod { period, today -> period.resizedTo(_state.value.weeksSpan, readPeriod, today) }

    private fun changePeriod(change: (OccupancyPeriod, CalendarDate) -> OccupancyPeriod) {
        val state = _state.value
        val period = state.calendarPeriod ?: return
        val today = state.calendarToday ?: return
        val next = change(period, today)
        if (next != period) show(next, today)
    }

    private fun show(period: OccupancyPeriod, today: CalendarDate) {
        _state.update { it.copy(calendarPeriod = period) }
        val toRead = period.toRead(readPeriod, today)
        if (toRead == readPeriod) return
        readPeriod = toRead
        _state.update { it.copy(occupancy = null) }
        listenToOccupancy(toRead)
    }

    private fun listenToOccupancy(period: OccupancyPeriod) {
        val today = _state.value.calendarToday ?: return
        _state.update { it.copy(occupancyFailed = false) }
        listeners.listen("occupancy") {
            observeOccupancy(period, today)
                .catch { _state.update { it.copy(occupancyFailed = true) } }
                .collect { calendar -> _state.update { it.copy(occupancy = calendar) } }
        }
    }

    // Only a night that is not over; the new reservation checks again that it is free.
    private fun reserveNight(roomId: String, night: CalendarDate) {
        val today = _state.value.calendarToday ?: return
        if (night < today) return
        _effects.trySend(ReservationsEffect.NavigateToNewReservation(ReservationStart(roomId, night)))
    }

    private fun listenToUpcoming() {
        _state.update { it.copy(isLoading = true, loadFailed = false) }
        listeners.listen("upcoming") {
            observeUpcomingReservations()
                .catch { _state.update { it.copy(isLoading = false, loadFailed = true) } }
                .collect { reservations -> _state.update { it.copy(isLoading = false, reservations = reservations) } }
        }
    }

    // A page is read once: what changes after it shows when the pages are read again.
    private fun loadLater() {
        val state = _state.value
        if (state.laterLoad == LaterLoad.LOADING || !state.hasMoreLater) return
        _state.update { it.copy(laterLoad = LaterLoad.LOADING) }
        viewModelScope.launch {
            loadLaterReservations(after = state.later.lastOrNull())
                .onSuccess { page ->
                    _state.update { it.copy(later = it.later + page.reservations, hasMoreLater = page.hasMore, laterLoad = LaterLoad.IDLE) }
                }
                .onFailure { _state.update { it.copy(laterLoad = LaterLoad.FAILED) } }
        }
    }

    /** A change made elsewhere leaves the pages read before old, so they are read again on demand. */
    private fun forgetLater() = _state.update { it.copy(later = emptyList(), hasMoreLater = true, laterLoad = LaterLoad.IDLE) }

    private fun listenToToday() {
        _state.update { it.copy(todayFailed = false) }
        listeners.listen("today") {
            observeFrontDesk()
                .catch { _state.update { it.copy(todayFailed = true) } }
                .collect { today ->
                    _state.update { it.copy(today = today) }
                    moveCalendarTo(today.today)
                }
        }
    }

    // A computer left on overnight: the calendar goes to the new operational day with the lists.
    private fun moveCalendarTo(today: CalendarDate) {
        val before = _state.value.calendarToday ?: return
        if (before == today) return
        readPeriod = null
        showCalendarFrom(today)
    }

    private fun open(reservationId: String) {
        val stay = (_state.value.today?.inHouse.orEmpty() + _state.value.occupancy?.reservationOf(reservationId).let(::listOfNotNull))
            .firstOrNull { it.id == reservationId && it.state == ReservationState.CHECKED_IN }
        if (stay != null) {
            _effects.trySend(ReservationsEffect.NavigateToStay(stay.id))
            return
        }
        _state.update { it.copy(openReservationId = reservationId, history = HistoryLoad.Loading, cancelReason = null, closeError = null) }
        _state.value.openReservation?.let(::readHistory)
    }

    /** Without a loading sign, so the history already shown stays while it is read again. */
    private fun readHistory(reservation: Reservation) {
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            val history = loadReservationHistory(reservation).fold(onSuccess = { HistoryLoad.Loaded(it) }, onFailure = { HistoryLoad.Failed })
            _state.update { state -> if (state.openReservationId == reservation.id) state.copy(history = history) else state }
        }
    }

    private fun close() {
        historyJob?.cancel()
        _state.update { it.copy(openReservationId = null, history = null, cancelReason = null, closeError = null) }
    }

    private fun changeOpenReservation() {
        val state = _state.value
        val reservation = state.openReservation ?: return
        if (!state.canChangeOpenReservation) return
        close()
        forgetLater()
        _effects.trySend(ReservationsEffect.NavigateToChange(reservation.id))
    }

    private fun checkInOpen() {
        val state = _state.value
        val reservation = state.openReservation ?: return
        if (!state.canCheckInOpen) return
        close()
        _effects.trySend(ReservationsEffect.NavigateToCheckIn(reservation.id))
    }

    private fun checkInArrival(reservationId: String) {
        val arrival = _state.value.today?.arrivals?.firstOrNull { it.reservation.id == reservationId } ?: return
        _effects.trySend(ReservationsEffect.NavigateToCheckIn(arrival.reservation.id))
    }

    private fun prioritizeArrival(reservationId: String) {
        val state = _state.value
        val arrival = state.today?.arrivals?.firstOrNull { it.reservation.id == reservationId } ?: return
        val step = arrival.step as? ArrivalStep.Prioritize ?: return
        if (reservationId in state.prioritizingIds) return
        _state.update { it.copy(prioritizingIds = it.prioritizingIds + reservationId) }
        viewModelScope.launch {
            val result = prioritizeTask(step.cleaning)
            _state.update { it.copy(prioritizingIds = it.prioritizingIds - reservationId) }
            _effects.send(
                result.fold(
                    onSuccess = { ReservationsEffect.CleaningPrioritized(arrival.reservation.roomNumber) },
                    onFailure = { error -> ReservationsEffect.PrioritizeFailed(error as? TaskError ?: TaskError.Unknown) },
                ),
            )
        }
    }

    private fun changeRoomOfArrival(reservationId: String) {
        val arrival = _state.value.today?.arrivals?.firstOrNull { it.reservation.id == reservationId } ?: return
        forgetLater()
        _effects.trySend(ReservationsEffect.NavigateToChange(arrival.reservation.id))
    }

    private fun checkOutDeparture(reservationId: String) {
        val departure = _state.value.today?.departures?.firstOrNull { it.id == reservationId } ?: return
        _effects.trySend(ReservationsEffect.NavigateToCheckOut(departure.id))
    }

    private fun cancel() {
        val state = _state.value
        val reservation = state.openReservation ?: return
        val reason = state.cancelReason ?: return
        closeReservation(ReservationsEffect.Cancelled(reservation.guestName)) { cancelReservation(reservation, reason) }
    }

    private fun markOpenAsNoShow() {
        val state = _state.value
        val reservation = state.openReservation ?: return
        if (!state.canMarkOpenAsNoShow) return
        closeReservation(ReservationsEffect.MarkedNoShow(reservation.guestName)) { markNoShow(reservation) }
    }

    // The detail closes once done; on a failure it stays open with the reason.
    private fun closeReservation(done: ReservationsEffect, action: suspend () -> Result<Unit>) {
        if (_state.value.isClosing) return
        _state.update { it.copy(isClosing = true, closeError = null) }
        viewModelScope.launch {
            val error = action().exceptionOrNull()?.let { it as? ReservationError ?: ReservationError.Unknown }
            _state.update { it.copy(isClosing = false, closeError = error) }
            if (error == null) {
                val closedId = _state.value.openReservationId
                close()
                _state.update { state -> state.copy(later = state.later.filterNot { it.id == closedId }) }
                _effects.send(done)
            }
        }
    }
}
