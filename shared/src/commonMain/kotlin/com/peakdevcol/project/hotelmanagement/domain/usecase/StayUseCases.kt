package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.CheckOutBlocker
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_RESERVATION_NOTES_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDestination
import com.peakdevcol.project.hotelmanagement.domain.model.Payment
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentSource
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.StayView
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.canLeaveOn
import com.peakdevcol.project.hotelmanagement.domain.model.checkOutBlockerOf
import com.peakdevcol.project.hotelmanagement.domain.model.departingOn
import com.peakdevcol.project.hotelmanagement.domain.model.newId
import com.peakdevcol.project.hotelmanagement.domain.model.snapshot
import com.peakdevcol.project.hotelmanagement.domain.model.taxOfRefund
import com.peakdevcol.project.hotelmanagement.domain.repository.CheckOutRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.OrderRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ReservationRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.StayPaymentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlin.time.Clock

/**
 * RF-EST-07 and RF-EST-09: a stay in the hotel, live, with the orders to its room that are still
 * open. It emits null once the stay is no longer in the hotel: checked out on this device or
 * on another one. Only reception and the administrators read the reservations (RNF-14).
 */
class ObserveStayUseCase(
    private val checkInPreparer: CheckInPreparer,
    private val reservationRepository: ReservationRepository,
    private val orderRepository: OrderRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock = Clock.System,
) {
    operator fun invoke(reservationId: String): Flow<StayView?> = flow {
        val user = checkInPreparer.receiver().getOrThrow()
        val today = settingsRepository.reservationToday(clock)
        emitAll(
            combine(reservationRepository.observeCheckedIn(), orderRepository.observeOpenOrders()) { stays, orders ->
                stays.firstOrNull { it.id == reservationId }?.let { reservation ->
                    StayView(
                        reservation = reservation,
                        unpaidOrders = orders.filter { it.destination == OrderDestination.Room(reservation.roomNumber) },
                        today = today,
                        byAdministrator = user.type == UserType.ADMIN,
                    )
                }
            },
        )
    }
}

/**
 * Decision 10A of M12 with decision 4A of its third PR: an administrator gives money back, from $1
 * up to what was paid, with a reason. It is a payment with a negative amount and tax, so the
 * balance and the cash closing subtract it, and it stays in the history.
 */
class RegisterRefundUseCase(
    private val checkInPreparer: CheckInPreparer,
    private val stayPaymentRepository: StayPaymentRepository,
    private val clock: Clock = Clock.System,
) {
    /** [original] is the reservation as the employee saw it. Returns it with the refund subtracted. */
    suspend operator fun invoke(original: Reservation, amount: Long, method: PaymentMethod, reason: String): Result<Reservation> {
        val user = checkInPreparer.receiver().getOrElse { return Result.failure(it) }
        if (user.type != UserType.ADMIN) return Result.failure(ReservationError.NotAllowed)
        if (original.state != ReservationState.CHECKED_IN) return Result.failure(ReservationError.Changed)
        val cleanReason = reason.trim().take(MAX_RESERVATION_NOTES_LENGTH)
        if (cleanReason.isEmpty()) return Result.failure(ReservationError.BlankReason)
        if (amount < 1 || amount > original.paidAmount) return Result.failure(ReservationError.InvalidRefundAmount)
        val taxAmount = original.taxOfRefund(amount)
        val event = ReservationEvent(id = newId(), type = ReservationEventType.REFUND, by = user.id, reason = cleanReason, amount = amount, method = method)
        val refund = Payment(
            id = stayPaymentId(original.id, event.id),
            amount = -amount,
            tipAmount = 0,
            taxAmount = -taxAmount,
            method = method,
            sourceId = original.id,
            receivedBy = user.id,
            // The server puts its own time; this one is only for the copy the screen keeps.
            receivedAt = clock.now(),
            destination = null,
            lines = emptyList(),
            source = PaymentSource.RESERVATION,
        )
        return stayPaymentRepository.register(original, refund, event).map {
            original.copy(paidAmount = original.paidAmount - amount, paidTaxAmount = original.paidTaxAmount - taxAmount)
        }
    }
}

/**
 * RF-EST-07 with decision 9A of M12 and the one of 2026-12-25: the guest leaves. Before the
 * expected day the stay is shortened to today and its nights released; a guest who paid more than
 * that must be refunded first (decision 10A). Once the expected day has passed, the stay ends on
 * the day the guest left: shortened if earlier, extended first if later. With something left to
 * pay, only an administrator lets the guest leave, with a reason. The room becomes free and to be cleaned.
 */
class CheckOutUseCase(
    private val checkInPreparer: CheckInPreparer,
    private val settingsRepository: SettingsRepository,
    private val checkOutRepository: CheckOutRepository,
    private val departureCleaningPlanner: DepartureCleaningPlanner,
    private val changeCheckOut: ChangeCheckOutUseCase,
    private val clock: Clock = Clock.System,
) {
    /**
     * [original] is the reservation as the employee saw it; [reason] only counts when something is
     * left to pay, and [leftOn] only once the expected day has passed.
     */
    suspend operator fun invoke(original: Reservation, reason: String = "", leftOn: CalendarDate? = null): Result<Reservation> {
        val user = checkInPreparer.receiver().getOrElse { return Result.failure(it) }
        if (original.state != ReservationState.CHECKED_IN) return Result.failure(ReservationError.Changed)
        val today = settingsRepository.reservationToday(clock)
        if (leftOn != null && !original.canLeaveOn(leftOn, today)) return Result.failure(ReservationError.InvalidDepartureDay)
        val staying = changeCheckOut.extendUntil(original, leftOn).getOrElse { return Result.failure(it) }
        val departed = staying.departingOn(today, leftOn)
        val cleanReason = reason.trim().take(MAX_RESERVATION_NOTES_LENGTH)
        when (val blocker = checkOutBlockerOf(departed)) {
            is CheckOutBlocker.Credit -> return Result.failure(ReservationError.CreditToRefund(blocker.amount))
            is CheckOutBlocker.Balance -> when {
                user.type != UserType.ADMIN -> return Result.failure(ReservationError.BalanceNotSettled(blocker.amount))
                cleanReason.isEmpty() -> return Result.failure(ReservationError.BlankReason)
            }
            null -> Unit
        }
        val shortened = departed.stay != staying.stay
        val event = ReservationEvent(
            id = newId(),
            type = ReservationEventType.CHECKED_OUT,
            by = user.id,
            reason = cleanReason.takeIf { departed.balance > 0 },
            before = staying.snapshot().takeIf { shortened },
            after = departed.snapshot().takeIf { shortened },
        )
        val checkedOut = departed.copy(state = ReservationState.CHECKED_OUT, checkedOutBy = user.id)
        // RF-LIM-01 with decision 6A of M15: the room it leaves gets its departure in the same transaction.
        val cleaning = departureCleaningPlanner.forRoomLeft(staying.roomId, staying.id, by = user.id)
        return checkOutRepository.checkOut(staying, checkedOut, event, cleaning).map { checkedOut }
    }
}

/**
 * Decision of 2026-12-25: a guest who stayed beyond the expected day is charged up to the day they
 * left, so the stay is extended to it before anything is charged. The nights must still be free.
 */
internal suspend fun ChangeCheckOutUseCase.extendUntil(original: Reservation, leftOn: CalendarDate?): Result<Reservation> =
    if (leftOn == null || leftOn <= original.stay.checkOut) Result.success(original) else invoke(original, leftOn)
