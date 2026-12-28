package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.CashStatus
import com.peakdevcol.project.hotelmanagement.domain.model.DayMoney
import com.peakdevcol.project.hotelmanagement.domain.model.HotelDaySources
import com.peakdevcol.project.hotelmanagement.domain.model.operationalDateOf
import com.peakdevcol.project.hotelmanagement.domain.model.startOfOperationalDay
import com.peakdevcol.project.hotelmanagement.domain.repository.CashClosingRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.PaymentTotalsRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.time.Clock

/**
 * RF-EMP-08 with decision 2A of 2026-12-10: the hotel today, live, for the panel "Inicio". It joins
 * what the other sections already listen to, so a device that has them open pays only the changes.
 */
class ObserveHotelDayUseCase(
    private val observeRoomBoard: ObserveRoomBoardUseCase,
    private val observeTodayReservations: ObserveTodayReservationsUseCase,
    private val observeTaskBoard: ObserveTaskBoardUseCase,
    private val observeWhoIsWorking: ObserveWhoIsWorkingUseCase,
    private val observePendingCollection: ObservePendingCollectionUseCase,
    private val background: CoroutineContext = EmptyCoroutineContext,
) {
    operator fun invoke(): Flow<HotelDaySources> = combine(
        observeRoomBoard(),
        observeTodayReservations(),
        observeTaskBoard(),
        observeWhoIsWorking(),
        observePendingCollection(),
    ) { board, reservations, tasks, working, pending ->
        HotelDaySources(board, reservations, tasks, working.orEmpty(), pending)
    }.flowOn(background)
}

/**
 * RF-EMP-08: what came in during the operational day and how the cash is (RF-BAL-06), counted and
 * summed by the server: a few reads however many payments there are (V4).
 */
class LoadDayMoneyUseCase(
    private val settingsRepository: SettingsRepository,
    private val paymentTotalsRepository: PaymentTotalsRepository,
    private val cashClosingRepository: CashClosingRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(): Result<DayMoney> {
        val dayStart = settingsRepository.observeSettings().first().operationalDayStartMinutes
        val today = operationalDateOf(clock.now(), dayStart)
        val startOfToday = startOfOperationalDay(today, dayStart)
        val totals = paymentTotalsRepository.totalsReceived(startOfToday, startOfOperationalDay(today.plusDays(1), dayStart))
            .getOrElse { return Result.failure(it) }
        val lastClosing = cashClosingRepository.recentClosings(1).getOrElse { return Result.failure(it) }.firstOrNull()
        val closedUntil = lastClosing?.to
        val unclosed = paymentTotalsRepository.countReceived(after = closedUntil, before = null).getOrElse { return Result.failure(it) }
        // Only when the cash was last closed before today can a payment of an earlier day be waiting.
        val closedBeforeToday = closedUntil == null || closedUntil < startOfToday
        val fromBeforeToday = unclosed > 0 && closedBeforeToday &&
            paymentTotalsRepository.countReceived(after = closedUntil, before = startOfToday).getOrElse { return Result.failure(it) } > 0
        return Result.success(DayMoney(totals, CashStatus(lastClosing?.createdAt, unclosed, fromBeforeToday)))
    }
}
