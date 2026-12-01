package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.CheckOutBlocker
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.StayView
import com.peakdevcol.project.hotelmanagement.domain.model.checkOutBlockerOf
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadReservationHistoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveStayUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterRefundUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterStayPaymentUseCase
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

/** RF-EST-09: a payment of the stay being typed. The method is chosen each time, so a transfer is never taken for cash. */
data class StayPaymentForm(
    val amountDigits: String,
    val method: PaymentMethod? = null,
    val error: ReservationError? = null,
) {
    val amount: Long? get() = amountDigits.toLongOrNull()
}

/** Decision 10A of M12: a refund being typed, with its reason. */
data class RefundForm(
    val amountDigits: String,
    val method: PaymentMethod? = null,
    val reason: String = "",
    val error: ReservationError? = null,
) {
    val amount: Long? get() = amountDigits.toLongOrNull()
}

/** RF-EST-07: the check-out being confirmed. The reason is only for an administrator who lets the guest leave owing. */
data class CheckOutForm(val reason: String = "", val error: ReservationError? = null)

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
    /** A payment, a refund or the check-out waiting for the server, so it is not sent twice. */
    val isSaving: Boolean = false,
) {
    val reservation: Reservation? get() = view?.reservation

    val byAdministrator: Boolean get() = view?.byAdministrator == true

    /** What the stay would be if the guest left now (decision 9A of M12), and what would stop the check-out. */
    val departure: Reservation? get() = view?.departure
    val blocker: CheckOutBlocker? get() = departure?.let(::checkOutBlockerOf)

    val isFormOpen: Boolean get() = paymentForm != null || refundForm != null || checkOutForm != null

    /** RF-EST-09: while something is left to pay. */
    val canPay: Boolean get() = (reservation?.balance ?: 0) > 0

    /** Decision 4A of the third PR of M12: only an administrator, while something was paid. */
    val canRefund: Boolean get() = byAdministrator && (reservation?.paidAmount ?: 0) > 0

    val canConfirmPayment: Boolean
        get() {
            val form = paymentForm ?: return false
            val amount = form.amount ?: return false
            return form.method != null && amount in 1..(reservation?.balance ?: 0) && !isSaving
        }

    val canConfirmRefund: Boolean
        get() {
            val form = refundForm ?: return false
            val amount = form.amount ?: return false
            return form.method != null && form.reason.isNotBlank() && amount in 1..(reservation?.paidAmount ?: 0) && !isSaving
        }

    /** RF-EST-07: never with money to give back; with something to pay, only an administrator, with a reason. */
    val canConfirmCheckOut: Boolean
        get() {
            val form = checkOutForm ?: return false
            if (isSaving) return false
            return when (blocker) {
                is CheckOutBlocker.Credit -> false
                is CheckOutBlocker.Balance -> byAdministrator && form.reason.isNotBlank()
                null -> true
            }
        }
}

sealed interface StayIntent {
    data object Retry : StayIntent
    data object DismissForm : StayIntent

    data object StartPayment : StayIntent
    data class PaymentAmountChange(val digits: String) : StayIntent
    data class PaymentMethodSelect(val method: PaymentMethod) : StayIntent
    data object ConfirmPayment : StayIntent

    data object StartRefund : StayIntent
    data class RefundAmountChange(val digits: String) : StayIntent
    data class RefundMethodSelect(val method: PaymentMethod) : StayIntent
    data class RefundReasonChange(val text: String) : StayIntent
    data object ConfirmRefund : StayIntent

    data object StartCheckOut : StayIntent
    data class CheckOutReasonChange(val text: String) : StayIntent
    data object ConfirmCheckOut : StayIntent
}

sealed interface StayEffect {
    data class Paid(val guestName: String, val amount: Long) : StayEffect
    data class Refunded(val guestName: String, val amount: Long) : StayEffect
    data class CheckedOut(val guestName: String, val roomNumber: Int) : StayEffect
}

/**
 * RF-EST-07, RF-EST-09 and decision 10A of M12: a stay in the hotel, live, with its payments, the
 * refunds of an administrator and the check-out. Each action reads the history again, so it shows there.
 */
class StayViewModel(
    private val reservationId: String,
    private val observeStay: ObserveStayUseCase,
    private val loadReservationHistory: LoadReservationHistoryUseCase,
    private val registerStayPayment: RegisterStayPaymentUseCase,
    private val registerRefund: RegisterRefundUseCase,
    private val checkOut: CheckOutUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(StayState())
    val state: StateFlow<StayState> = _state.asStateFlow()

    private val _effects = Channel<StayEffect>(Channel.BUFFERED)
    val effects: Flow<StayEffect> = _effects.receiveAsFlow()

    private var stayJob: Job? = null
    private var historyJob: Job? = null
    private var checkingOut = false

    init {
        listen()
    }

    fun onIntent(intent: StayIntent) {
        when (intent) {
            StayIntent.Retry -> listen()
            StayIntent.DismissForm -> _state.update { it.copy(paymentForm = null, refundForm = null, checkOutForm = null) }
            StayIntent.StartPayment -> startPayment()
            is StayIntent.PaymentAmountChange -> _state.update { it.copy(paymentForm = it.paymentForm?.copy(amountDigits = digitsOf(intent.digits), error = null)) }
            is StayIntent.PaymentMethodSelect -> _state.update { it.copy(paymentForm = it.paymentForm?.copy(method = intent.method, error = null)) }
            StayIntent.ConfirmPayment -> confirmPayment()
            StayIntent.StartRefund -> startRefund()
            is StayIntent.RefundAmountChange -> _state.update { it.copy(refundForm = it.refundForm?.copy(amountDigits = digitsOf(intent.digits), error = null)) }
            is StayIntent.RefundMethodSelect -> _state.update { it.copy(refundForm = it.refundForm?.copy(method = intent.method, error = null)) }
            is StayIntent.RefundReasonChange -> _state.update { it.copy(refundForm = it.refundForm?.copy(reason = intent.text, error = null)) }
            StayIntent.ConfirmRefund -> confirmRefund()
            StayIntent.StartCheckOut -> _state.update { if (it.reservation == null) it else it.closingForms().copy(checkOutForm = CheckOutForm()) }
            is StayIntent.CheckOutReasonChange -> _state.update { it.copy(checkOutForm = it.checkOutForm?.copy(reason = intent.text, error = null)) }
            StayIntent.ConfirmCheckOut -> confirmCheckOut()
        }
    }

    private fun listen() {
        stayJob?.cancel()
        _state.update { it.copy(isLoading = true, loadFailed = false) }
        stayJob = viewModelScope.launch {
            observeStay(reservationId)
                .catch { _state.update { it.copy(isLoading = false, loadFailed = true) } }
                .collect { view ->
                    // A stay checked out here closes the screen with its own message, not as one that ended elsewhere.
                    _state.update { it.copy(isLoading = false, view = view ?: it.view, isOver = view == null && !checkingOut) }
                    if (view != null && _state.value.history == null) loadHistory(view.reservation)
                }
        }
    }

    private fun loadHistory(reservation: Reservation) {
        historyJob?.cancel()
        _state.update { it.copy(history = HistoryLoad.Loading) }
        historyJob = viewModelScope.launch {
            val history = loadReservationHistory(reservation).fold(onSuccess = { HistoryLoad.Loaded(it) }, onFailure = { HistoryLoad.Failed })
            _state.update { it.copy(history = history) }
        }
    }

    private fun StayState.closingForms() = copy(paymentForm = null, refundForm = null, checkOutForm = null)

    // Decision 1A of the second PR of M12: the form starts with the whole balance.
    private fun startPayment() = _state.update { state ->
        val reservation = state.reservation ?: return@update state
        if (!state.canPay) state else state.closingForms().copy(paymentForm = StayPaymentForm(amountDigits = reservation.balance.toString()))
    }

    // A credit left by leaving early is what is usually refunded; otherwise the administrator types the amount.
    private fun startRefund() = _state.update { state ->
        if (!state.canRefund) return@update state
        val credit = (state.blocker as? CheckOutBlocker.Credit)?.amount
        state.closingForms().copy(refundForm = RefundForm(amountDigits = credit?.toString().orEmpty()))
    }

    private fun confirmPayment() {
        val state = _state.value
        val reservation = state.reservation ?: return
        val form = state.paymentForm ?: return
        if (!state.canConfirmPayment) return
        save(
            action = { registerStayPayment(reservation, form.amount ?: 0, form.method ?: return@save Result.failure(ReservationError.Unknown)) },
            done = { StayEffect.Paid(reservation.guestName, form.amount ?: 0) },
            failed = { error -> copy(paymentForm = paymentForm?.copy(error = error)) },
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
        checkingOut = true
        save(
            action = { checkOut(reservation, form.reason) },
            done = { StayEffect.CheckedOut(reservation.guestName, reservation.roomNumber) },
            failed = { error ->
                checkingOut = false
                copy(checkOutForm = checkOutForm?.copy(error = error))
            },
        )
    }

    private fun save(action: suspend () -> Result<Reservation>, done: () -> StayEffect, failed: StayState.(ReservationError) -> StayState) {
        if (_state.value.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            action().fold(
                onSuccess = { saved ->
                    _state.update { it.copy(isSaving = false).closingForms() }
                    loadHistory(saved)
                    _effects.send(done())
                },
                onFailure = { failure -> _state.update { it.copy(isSaving = false).failed(failure as? ReservationError ?: ReservationError.Unknown) } },
            )
        }
    }

    private fun digitsOf(text: String) = text.filter(Char::isDigit).take(MAX_AMOUNT_DIGITS)

    private companion object {
        const val MAX_AMOUNT_DIGITS = 10
    }
}
