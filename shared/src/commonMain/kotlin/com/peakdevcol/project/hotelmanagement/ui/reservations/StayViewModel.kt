package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.AvailableRoom
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.CheckOutBlocker
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_RESERVATION_NIGHTS
import com.peakdevcol.project.hotelmanagement.domain.model.Order
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.StayAccount
import com.peakdevcol.project.hotelmanagement.domain.model.StayView
import com.peakdevcol.project.hotelmanagement.domain.model.accountPayments
import com.peakdevcol.project.hotelmanagement.domain.model.checkOutBlockerOf
import com.peakdevcol.project.hotelmanagement.domain.model.departureDaysOn
import com.peakdevcol.project.hotelmanagement.domain.model.fewestNightsOn
import com.peakdevcol.project.hotelmanagement.domain.model.nightsLeftOn
import com.peakdevcol.project.hotelmanagement.domain.model.status
import com.peakdevcol.project.hotelmanagement.domain.model.withCheckOut
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChangeCheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChangeRoomUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChargeAndCheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ChargeStayUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FindAvailableRoomsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadReservationHistoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveStayUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterRefundUseCase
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

/** What the screen of a stay has open when it first shows. */
enum class StayOpening {
    DETAIL,

    /** Decision 5A of 2026-12-12: right after the check-in, its payment. */
    ARRIVAL_CHARGE,

    /** From the board or the departures: nothing is charged until it is confirmed. */
    CHECK_OUT,
}

/** What the screen shows over the stay without changing it. */
enum class StayPanel { GUEST, HISTORY }

data class StayState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val view: StayView? = null,
    /** The stay is no longer in the hotel: someone checked it out on another device. */
    val isOver: Boolean = false,
    val history: HistoryLoad? = null,
    val paymentForm: StayPaymentForm? = null,
    val refundForm: RefundForm? = null,
    val checkOutForm: CheckOutForm? = null,
    val datesForm: StayDatesForm? = null,
    val roomForm: RoomChangeForm? = null,
    /** Redesign of 2026-12-26: says what changes when the guest leaves before the expected day, before showing the charge. */
    val isEarlyNoticeOpen: Boolean = false,
    /** With nothing to charge there is no method to choose, so the check-out is confirmed apart. */
    val isConfirmingCheckOut: Boolean = false,
    val panel: StayPanel? = null,
    /** A payment, a refund, a change or the check-out waiting for the server, so it is not sent twice. */
    val isSaving: Boolean = false,
) {
    val reservation: Reservation? get() = view?.reservation

    val byAdministrator: Boolean get() = view?.byAdministrator == true

    /**
     * What the stay would be if the guest left now (decision 9A of M12), or on the day chosen once
     * the expected one has passed (decision of 2026-12-25), and what would stop the check-out.
     */
    val departure: Reservation? get() = checkOutForm?.leftOn?.let { reservation?.withCheckOut(it) } ?: view?.departure
    val blocker: CheckOutBlocker? get() = departure?.let(::checkOutBlockerOf)

    private val today: CalendarDate? get() = view?.today

    /** The guest has more nights ahead, so the check-out is asked for instead of shown. */
    val isStayingOn: Boolean get() = checkOutForm == null

    /** Decisions 9A and 10A of M12: what was paid beyond the stay as it ends now, refunded before the check-out. */
    val creditToRefund: Long get() = if (isStayingOn) 0 else (blocker as? CheckOutBlocker.Credit)?.amount ?: 0

    private val ordersOnTheAccount: List<Order>
        get() = view?.unpaidOrders.orEmpty().filterNot { it.id in checkOutForm?.ordersApart.orEmpty() }

    /** RF-EST-09: the stay as the guest pays it, up to the day they leave, with the orders to the room. */
    val account: StayAccount?
        get() {
            val lodging = (if (isStayingOn) reservation else departure) ?: return null
            return StayAccount(lodging, ordersOnTheAccount, lodging.accountPayments((history as? HistoryLoad.Loaded)?.history))
        }

    /** The one figure of the screen: what is left of the stay and the orders to the room. */
    val amountDue: Long get() = (account?.lodging?.balance ?: 0).coerceAtLeast(0) + ordersOnTheAccount.sumOf { it.totalAmount }

    /** RF-EST-09: what a payment without the check-out can cover: the stay, never more than it costs if the guest leaves now. */
    val payableBalance: Long
        get() = minOf(reservation?.balance ?: 0, account?.lodging?.balance ?: 0).coerceAtLeast(0)

    /** Decision of 2026-12-25: the days the guest may have left on, once the expected one has passed. */
    val departureDays: ClosedRange<CalendarDate>? get() = today?.let { reservation?.departureDaysOn(it) }

    /** The nights up to today, the most a guest who stayed beyond the expected day can be charged. */
    val mostDepartureNights: Int
        get() {
            val days = departureDays ?: return 1
            val checkIn = reservation?.stay?.checkIn ?: return 1
            return (days.endInclusive.epochDay - checkIn.epochDay).toInt()
        }

    /** RF-EST-05: from tomorrow, since leaving today is the check-out, up to 30 nights (decision 4A of M11). */
    val fewestNights: Int get() = today?.let { reservation?.fewestNightsOn(it) } ?: 1
    val mostNights: Int get() = MAX_RESERVATION_NIGHTS

    /** RF-EST-05: the stay with the nights chosen, to show its days, its total and its balance before saving. */
    val datesChange: Reservation?
        get() {
            val reservation = reservation ?: return null
            val form = datesForm ?: return null
            return reservation.withCheckOut(reservation.stay.checkIn.plusDays(form.nights.toLong()))
        }

    /** Decision 2A of the fourth PR of M12: what was paid beyond the shorter stay, refunded first. */
    val datesCredit: Long get() = datesChange?.let { (it.paidAmount - it.total).coerceAtLeast(0) } ?: 0

    val canConfirmDates: Boolean
        get() {
            val change = datesChange ?: return false
            return change.stay != reservation?.stay && datesCredit == 0L && !isSaving
        }

    /** RF-EST-06: while the stay has nights ahead to move. */
    val canChangeRoom: Boolean get() = today?.let { reservation?.nightsLeftOn(it) } != null

    /** RF-EST-06 with the decision of 2026-12-27: only the Disponible rooms, also for an administrator. */
    val roomChoices: List<AvailableRoom>
        get() = (roomForm?.search as? RoomSearch.Found)?.rooms.orEmpty().filter { choice ->
            choice.room.id != reservation?.roomId && choice.room.status == RoomStatus.AVAILABLE
        }

    val chosenRoom: AvailableRoom? get() = roomChoices.firstOrNull { it.room.id == roomForm?.roomId }

    val canConfirmRoomChange: Boolean get() = chosenRoom != null && !isSaving

    /** RF-EST-09: while something is left to pay. The orders alone, only while the guest stays: the check-out already charges them. */
    val canPay: Boolean get() = payableBalance > 0 || (isStayingOn && view?.unpaidOrders.orEmpty().isNotEmpty())

    /** Decision of 2026-12-29: the orders a payment can include. An order found at the arrival is of an earlier guest. */
    val payableOrders: List<Order> get() = if (paymentForm?.atArrival != false) emptyList() else view?.unpaidOrders.orEmpty()

    /** The orders the payment charges, all but the ones left apart. */
    val paymentOrders: List<Order> get() = payableOrders.filterNot { it.id in paymentForm?.ordersApart.orEmpty() }

    /** What the payment covers of the lodging: none once it is paid, whatever was typed before. */
    val lodgingPayment: Long get() = if (payableBalance > 0) paymentForm?.amount ?: 0 else 0

    val paymentTotal: Long get() = lodgingPayment + paymentOrders.sumOf { it.totalAmount }

    /** Decision 4A of the third PR of M12: only an administrator, while something was paid. */
    val canRefund: Boolean get() = byAdministrator && (reservation?.paidAmount ?: 0) > 0

    /** Decision 6A of 2026-12-12: only an administrator lets the guest leave owing the stay. */
    val canLeaveWithoutCharge: Boolean get() = byAdministrator && !isStayingOn && checkOutBalance > 0

    val canConfirmPayment: Boolean
        get() {
            val form = paymentForm ?: return false
            return form.method != null && lodgingPayment <= payableBalance && paymentTotal > 0 && !isSaving
        }

    val canConfirmRefund: Boolean
        get() {
            val form = refundForm ?: return false
            val amount = form.amount ?: return false
            return form.method != null && form.reason.isNotBlank() && amount in 1..(reservation?.paidAmount ?: 0) && !isSaving
        }

    /** RF-EST-07 with the decision of 2026-12-23: the orders to the room that the check-out charges, all but the ones left apart. */
    val checkOutOrders: List<Order>
        get() {
            val form = checkOutForm ?: return emptyList()
            if (form.withoutCharge || blocker is CheckOutBlocker.Credit) return emptyList()
            return view?.unpaidOrders.orEmpty().filterNot { it.id in form.ordersApart }
        }

    /** Decision 1A of 2026-12-12: what is left of the stay as it ends today. */
    val checkOutBalance: Long get() = (blocker as? CheckOutBlocker.Balance)?.amount ?: 0

    /** What the check-out charges first, the balance of the stay and the orders to its room; null when there is nothing to charge. */
    val checkOutCharge: Long?
        get() {
            if (checkOutForm?.withoutCharge != false || (checkOutBalance == 0L && checkOutOrders.isEmpty())) return null
            return checkOutBalance + checkOutOrders.sumOf { it.totalAmount }
        }

    /**
     * RF-EST-07: never with money to give back. With something to pay, it is charged with a method;
     * only an administrator lets the guest leave owing, with a reason (decision 6A of 2026-12-12).
     */
    val canConfirmCheckOut: Boolean
        get() {
            val form = checkOutForm ?: return false
            if (isSaving) return false
            return when (blocker) {
                is CheckOutBlocker.Credit -> false
                is CheckOutBlocker.Balance -> if (form.withoutCharge) byAdministrator && form.reason.isNotBlank() else form.method != null
                null -> checkOutCharge == null || form.method != null
            }
        }
}

sealed interface StayIntent {
    data object Retry : StayIntent
    data object DismissForm : StayIntent

    data object StartPayment : StayIntent
    data class PaymentAmountChange(val digits: String) : StayIntent
    data class PaymentMethodSelect(val method: PaymentMethod) : StayIntent

    /** Charges an order with the payment, or leaves it apart. */
    data class PaymentOrderToggle(val orderId: String) : StayIntent
    data object ConfirmPayment : StayIntent

    data object StartRefund : StayIntent
    data class RefundAmountChange(val digits: String) : StayIntent
    data class RefundMethodSelect(val method: PaymentMethod) : StayIntent
    data class RefundReasonChange(val text: String) : StayIntent
    data object ConfirmRefund : StayIntent

    /** The history or the data of the guest. */
    data class ShowPanel(val panel: StayPanel) : StayIntent

    /** For a guest who was expected to stay: says first what changes. */
    data object StartCheckOut : StayIntent
    data object ConfirmEarlyCheckOut : StayIntent
    data object CancelEarlyCheckOut : StayIntent
    data class DepartureNightsChange(val nights: Int) : StayIntent
    data class CheckOutMethodSelect(val method: PaymentMethod) : StayIntent

    /** Charges an order with the check-out, or leaves it apart. */
    data class CheckOutOrderToggle(val orderId: String) : StayIntent
    data class CheckOutWithoutChargeChange(val withoutCharge: Boolean) : StayIntent
    data class CheckOutReasonChange(val text: String) : StayIntent

    /** With nothing to charge, the first one asks and the second one checks out. */
    data object ConfirmCheckOut : StayIntent

    data object StartDatesChange : StayIntent
    data class NightsChange(val nights: Int) : StayIntent
    data object ConfirmDatesChange : StayIntent

    /** Also searches the rooms again after a failure. */
    data object StartRoomChange : StayIntent
    data class RoomSelect(val roomId: String) : StayIntent
    data object ConfirmRoomChange : StayIntent
}

sealed interface StayEffect {
    data class Paid(val guestName: String, val amount: Long) : StayEffect
    data class Refunded(val guestName: String, val amount: Long) : StayEffect
    data class CheckedOut(val guestName: String, val roomNumber: Int) : StayEffect
    data class ChargedAndCheckedOut(val guestName: String, val roomNumber: Int, val amount: Long) : StayEffect
    data class CheckOutChanged(val guestName: String, val checkOut: CalendarDate) : StayEffect
    data class RoomChanged(val guestName: String, val roomNumber: Int) : StayEffect
}

/**
 * RF-EST-05 to RF-EST-07, RF-EST-09 and decision 10A of M12: a stay in the hotel, live, with its
 * payments, the refunds of an administrator, the changes of its check-out and its room, and the
 * check-out. Each action reads the history again, so it shows there.
 */
class StayViewModel(
    private val reservationId: String,
    private val opening: StayOpening,
    private val observeStay: ObserveStayUseCase,
    private val loadReservationHistory: LoadReservationHistoryUseCase,
    private val chargeStay: ChargeStayUseCase,
    private val registerRefund: RegisterRefundUseCase,
    private val checkOut: CheckOutUseCase,
    private val chargeAndCheckOut: ChargeAndCheckOutUseCase,
    private val findAvailableRooms: FindAvailableRoomsUseCase,
    private val changeCheckOut: ChangeCheckOutUseCase,
    private val changeRoom: ChangeRoomUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(StayState())
    val state: StateFlow<StayState> = _state.asStateFlow()
    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)

    private val _effects = Channel<StayEffect>(Channel.BUFFERED)
    val effects: Flow<StayEffect> = _effects.receiveAsFlow()

    private var historyJob: Job? = null
    private var checkingOut = false
    private var hasOpened = false

    init {
        listen()
        listeners.readAgainWhenShown { _state.value.view?.reservation?.let(::readHistory) }
    }

    fun onIntent(intent: StayIntent) {
        when (intent) {
            StayIntent.Retry -> listen()
            // What is being saved keeps its form, so its error has where to show.
            StayIntent.DismissForm -> _state.update { if (it.isSaving) it else it.closingSheets() }
            is StayIntent.ShowPanel -> _state.update { it.closingSheets().copy(panel = intent.panel) }
            StayIntent.StartPayment -> startPayment()
            is StayIntent.PaymentAmountChange -> _state.update { it.copy(paymentForm = it.paymentForm?.copy(amountDigits = digitsOf(intent.digits), error = null)) }
            is StayIntent.PaymentMethodSelect -> _state.update { it.copy(paymentForm = it.paymentForm?.copy(method = intent.method, error = null)) }
            is StayIntent.PaymentOrderToggle -> _state.update { it.copy(paymentForm = it.paymentForm?.let { form -> form.copy(ordersApart = form.ordersApart.toggling(intent.orderId), error = null) }) }
            StayIntent.ConfirmPayment -> confirmPayment()
            StayIntent.StartRefund -> startRefund()
            is StayIntent.RefundAmountChange -> _state.update { it.copy(refundForm = it.refundForm?.copy(amountDigits = digitsOf(intent.digits), error = null)) }
            is StayIntent.RefundMethodSelect -> _state.update { it.copy(refundForm = it.refundForm?.copy(method = intent.method, error = null)) }
            is StayIntent.RefundReasonChange -> _state.update { it.copy(refundForm = it.refundForm?.copy(reason = intent.text, error = null)) }
            StayIntent.ConfirmRefund -> confirmRefund()
            StayIntent.StartCheckOut -> startCheckOut()
            StayIntent.ConfirmEarlyCheckOut -> _state.update { if (it.isEarlyNoticeOpen) it.closingSheets().copy(checkOutForm = CheckOutForm(early = true)) else it }
            StayIntent.CancelEarlyCheckOut -> _state.update { if (it.checkOutForm?.early == true && !it.isSaving) it.closingSheets().copy(checkOutForm = null) else it }
            is StayIntent.DepartureNightsChange -> _state.update { state ->
                val checkIn = state.reservation?.stay?.checkIn
                if (checkIn == null || state.departureDays == null) return@update state
                val leftOn = checkIn.plusDays(intent.nights.coerceIn(1, state.mostDepartureNights).toLong())
                state.copy(checkOutForm = state.checkOutForm?.copy(leftOn = leftOn, error = null))
            }
            is StayIntent.CheckOutMethodSelect -> _state.update { it.copy(checkOutForm = it.checkOutForm?.copy(method = intent.method, error = null)) }
            is StayIntent.CheckOutOrderToggle -> _state.update { state ->
                val form = state.checkOutForm ?: return@update state
                state.copy(checkOutForm = form.copy(ordersApart = form.ordersApart.toggling(intent.orderId), error = null))
            }
            is StayIntent.CheckOutWithoutChargeChange -> _state.update { state ->
                if (intent.withoutCharge && !state.canLeaveWithoutCharge) return@update state
                val closed = state.closingSheets()
                closed.copy(checkOutForm = closed.checkOutForm?.copy(withoutCharge = intent.withoutCharge))
            }
            is StayIntent.CheckOutReasonChange -> _state.update { it.copy(checkOutForm = it.checkOutForm?.copy(reason = intent.text, error = null)) }
            StayIntent.ConfirmCheckOut -> confirmCheckOut()
            StayIntent.StartDatesChange -> _state.update { state ->
                val reservation = state.reservation ?: return@update state
                state.closingSheets().copy(datesForm = StayDatesForm(nights = reservation.stay.nightCount))
            }
            is StayIntent.NightsChange -> _state.update { state ->
                state.copy(datesForm = state.datesForm?.copy(nights = intent.nights.coerceIn(state.fewestNights, state.mostNights), error = null))
            }
            StayIntent.ConfirmDatesChange -> confirmDatesChange()
            StayIntent.StartRoomChange -> startRoomChange()
            is StayIntent.RoomSelect -> _state.update { it.copy(roomForm = it.roomForm?.copy(roomId = intent.roomId, error = null)) }
            StayIntent.ConfirmRoomChange -> confirmRoomChange()
        }
    }

    private fun listen() {
        _state.update { it.copy(isLoading = true, loadFailed = false) }
        listeners.listen("stay") {
            observeStay(reservationId)
                .catch { _state.update { it.copy(isLoading = false, loadFailed = true) } }
                .collect { view ->
                    // A stay checked out here closes the screen with its own message, not as one that ended elsewhere.
                    _state.update { state ->
                        val seen = state.copy(isLoading = false, view = view ?: state.view, isOver = view == null && !checkingOut)
                        if (view == null) seen else seen.withCheckOutOf(view)
                    }
                    if (view != null && _state.value.history == null) loadHistory(view.reservation)
                    if (view != null) openAsAsked()
                }
        }
    }

    private fun loadHistory(reservation: Reservation) {
        _state.update { it.copy(history = HistoryLoad.Loading) }
        readHistory(reservation)
    }

    /** Without a loading sign, so the history already shown stays while it is read again. */
    private fun readHistory(reservation: Reservation) {
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            val history = loadReservationHistory(reservation).fold(onSuccess = { HistoryLoad.Loaded(it) }, onFailure = { HistoryLoad.Failed })
            _state.update { it.copy(history = history) }
        }
    }

    /**
     * Redesign of 2026-12-26: a guest who leaves today or should have left has the check-out on the
     * screen, and one with nights ahead only after asking for it. The day the guest left stays as
     * chosen while it can still be one of the days asked (decision of 2026-12-25).
     */
    private fun StayState.withCheckOutOf(view: StayView): StayState {
        val days = departureDays
        val form = checkOutForm
        val updated = when {
            !view.isLeaving -> form?.takeIf { it.early }
            form == null -> CheckOutForm(leftOn = days?.endInclusive)
            days == null -> form.copy(leftOn = null, early = false)
            else -> form.copy(leftOn = form.leftOn?.takeIf { it in days } ?: days.endInclusive, early = false)
        }
        val next = copy(checkOutForm = updated, isEarlyNoticeOpen = isEarlyNoticeOpen && !view.isLeaving)
        return if (next.checkOutCharge != null) next.copy(isConfirmingCheckOut = false) else next
    }

    /** Closes what is over the stay. The check-out stays: it is part of the screen. */
    private fun StayState.closingSheets() = copy(
        paymentForm = null,
        refundForm = null,
        datesForm = null,
        roomForm = null,
        panel = null,
        isEarlyNoticeOpen = false,
        isConfirmingCheckOut = false,
        checkOutForm = checkOutForm?.copy(withoutCharge = false, reason = "", error = null),
    )

    // Decision 1A of the second PR of M12: the form starts with the whole balance, and since 2026-12-29 with every order the check-out does not leave apart.
    private fun startPayment(atArrival: Boolean = false) = _state.update { state ->
        if (!state.canPay || (atArrival && state.payableBalance == 0L)) return@update state
        val form = StayPaymentForm(amountDigits = state.payableBalance.toString(), atArrival = atArrival, ordersApart = state.checkOutForm?.ordersApart.orEmpty())
        state.closingSheets().copy(paymentForm = form)
    }

    private fun startCheckOut() = _state.update { state ->
        if (state.view == null || !state.isStayingOn) state else state.closingSheets().copy(isEarlyNoticeOpen = true)
    }

    // Once, when the stay first shows, so a form the employee closed does not open again.
    private fun openAsAsked() {
        if (hasOpened) return
        hasOpened = true
        when (opening) {
            StayOpening.DETAIL -> Unit
            StayOpening.ARRIVAL_CHARGE -> startPayment(atArrival = true)
            StayOpening.CHECK_OUT -> startCheckOut()
        }
    }

    // A credit left by leaving early is what is usually refunded; otherwise the administrator types the amount.
    private fun startRefund() = _state.update { state ->
        if (!state.canRefund) return@update state
        val credit = (state.blocker as? CheckOutBlocker.Credit)?.amount
        state.closingSheets().copy(refundForm = RefundForm(amountDigits = credit?.toString().orEmpty()))
    }

    private fun confirmPayment() {
        val state = _state.value
        val reservation = state.reservation ?: return
        val form = state.paymentForm ?: return
        val method = form.method ?: return
        if (!state.canConfirmPayment) return
        save(
            action = { chargeStay(reservation, state.lodgingPayment, state.paymentOrders, method) },
            done = { StayEffect.Paid(reservation.guestName, state.paymentTotal) },
            failed = { error ->
                // The lodging goes first, so it is already in: trying again must not charge it twice.
                val amountLeft = if (error is ReservationError.PartlyCharged) "" else paymentForm?.amountDigits.orEmpty()
                copy(paymentForm = paymentForm?.copy(error = error, amountDigits = amountLeft))
            },
            afterFailure = { error -> if (error is ReservationError.PartlyCharged) readHistory(reservation) },
        )
    }

    private fun confirmRefund() {
        val state = _state.value
        val reservation = state.reservation ?: return
        val form = state.refundForm ?: return
        if (!state.canConfirmRefund) return
        save(
            action = { registerRefund(reservation, form.amount ?: 0, form.method ?: return@save Result.failure(ReservationError.Unknown), form.reason) },
            done = { StayEffect.Refunded(reservation.guestName, form.amount ?: 0) },
            failed = { error -> copy(refundForm = refundForm?.copy(error = error)) },
        )
    }

    private fun confirmCheckOut() {
        val state = _state.value
        val reservation = state.reservation ?: return
        val form = state.checkOutForm ?: return
        if (!state.canConfirmCheckOut) return
        val charge = state.checkOutCharge
        if (charge == null && !form.withoutCharge && !state.isConfirmingCheckOut) {
            _state.update { it.closingSheets().copy(isConfirmingCheckOut = true) }
            return
        }
        checkingOut = true
        _state.update { it.copy(isConfirmingCheckOut = false) }
        val method = form.method
        val orders = state.checkOutOrders
        if (charge != null && method != null) {
            save(
                action = { chargeAndCheckOut(reservation, method, expected = charge, orders = orders, leftOn = form.leftOn).map { it.checkedOut } },
                done = { StayEffect.ChargedAndCheckedOut(reservation.guestName, reservation.roomNumber, charge) },
                failed = { error ->
                    checkingOut = false
                    copy(checkOutForm = checkOutForm?.copy(error = error))
                },
                afterFailure = { error -> if (error == ReservationError.ChargeChanged) listen() },
            )
            return
        }
        save(
            action = { checkOut(reservation, form.reason, form.leftOn) },
            done = { StayEffect.CheckedOut(reservation.guestName, reservation.roomNumber) },
            failed = { error ->
                checkingOut = false
                copy(checkOutForm = checkOutForm?.copy(error = error))
            },
        )
    }

    private fun confirmDatesChange() {
        val state = _state.value
        val reservation = state.reservation ?: return
        val checkOut = state.datesChange?.stay?.checkOut ?: return
        if (!state.canConfirmDates) return
        save(
            action = { changeCheckOut(reservation, checkOut) },
            done = { StayEffect.CheckOutChanged(reservation.guestName, checkOut) },
            failed = { error -> copy(datesForm = datesForm?.copy(error = error)) },
        )
    }

    private fun startRoomChange() {
        if (_state.value.reservation == null) return
        _state.update { it.closingSheets().copy(roomForm = RoomChangeForm()) }
        searchRooms()
    }

    // RF-EST-06: only the nights left, with the own nights of the stay counted as free.
    private fun searchRooms() {
        val state = _state.value
        val reservation = state.reservation ?: return
        val nightsLeft = state.view?.today?.let(reservation::nightsLeftOn) ?: return
        _state.update { it.copy(roomForm = it.roomForm?.copy(search = RoomSearch.Searching)) }
        viewModelScope.launch {
            val search = findAvailableRooms(nightsLeft, reservation.adults, reservation.children, changing = reservation).fold(
                onSuccess = { RoomSearch.Found(it) },
                onFailure = { RoomSearch.Failed(it as? ReservationError ?: ReservationError.Unknown) },
            )
            _state.update { it.copy(roomForm = it.roomForm?.copy(search = search)) }
        }
    }

    // RF-RES-03: if someone took a night of the room, or the room itself, in the meantime, the rooms are searched again.
    private fun confirmRoomChange() {
        val state = _state.value
        val reservation = state.reservation ?: return
        val room = state.chosenRoom?.room ?: return
        if (!state.canConfirmRoomChange) return
        save(
            action = { changeRoom(reservation, room.id) },
            done = { StayEffect.RoomChanged(reservation.guestName, room.number) },
            failed = { error -> copy(roomForm = roomForm?.copy(error = error, roomId = roomForm.roomId.takeUnless { error.takesTheRoom })) },
            afterFailure = { error -> if (error.takesTheRoom) searchRooms() },
        )
    }

    private val ReservationError.takesTheRoom: Boolean get() = takesAnotherRoom || this is ReservationError.RoomNotReady

    private fun save(
        action: suspend () -> Result<Reservation>,
        done: () -> StayEffect,
        failed: StayState.(ReservationError) -> StayState,
        afterFailure: (ReservationError) -> Unit = {},
    ) {
        if (_state.value.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            action().fold(
                onSuccess = { saved ->
                    // After the check-out the screen closes, so nothing can be sent again meanwhile.
                    _state.update { state ->
                        val closed = state.copy(isSaving = checkingOut).closingSheets()
                        closed.copy(checkOutForm = closed.checkOutForm?.copy(method = null))
                    }
                    loadHistory(saved)
                    _effects.send(done())
                },
                onFailure = { failure ->
                    val error = failure as? ReservationError ?: ReservationError.Unknown
                    _state.update { it.copy(isSaving = false).failed(error) }
                    afterFailure(error)
                },
            )
        }
    }

    private fun Set<String>.toggling(id: String): Set<String> = if (id in this) this - id else this + id

    private fun digitsOf(text: String) = text.filter(Char::isDigit).take(MAX_AMOUNT_DIGITS)

    private companion object {
        const val MAX_AMOUNT_DIGITS = 10
    }
}
