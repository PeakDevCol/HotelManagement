package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.repository.ReservationRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/**
 * Decision 2A of M11: "Próximas", the confirmed reservations that arrive today or later, by arrival
 * and room. Decision 4A of the reads plan: only the next [UPCOMING_LIVE_DAYS] days are live.
 */
class ObserveUpcomingReservationsUseCase(
    private val reservationRepository: ReservationRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock = Clock.System,
) {
    operator fun invoke(): Flow<List<Reservation>> = flow {
        val today = settingsRepository.reservationToday(clock)
        emitAll(
            reservationRepository.observeConfirmedBetween(today, today.plusDays(UPCOMING_LIVE_DAYS.toLong()))
                .map { reservations -> reservations.sortedWith(byArrivalAndRoom) },
        )
    }
}

/**
 * Decision 4A of the reads plan: the confirmed reservations that arrive after the live days, read
 * once and [LATER_RESERVATIONS_PAGE] at a time, after [after] when given.
 */
class LoadLaterReservationsUseCase(
    private val reservationRepository: ReservationRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(after: Reservation?): Result<ReservationPage> {
        val firstLaterDay = settingsRepository.reservationToday(clock).plusDays(UPCOMING_LIVE_DAYS.toLong())
        // One more than shown tells whether there are more, without counting them.
        val found = reservationRepository.confirmedFrom(firstLaterDay, after, LATER_RESERVATIONS_PAGE + 1)
            .getOrElse { return Result.failure(it) }
        return Result.success(ReservationPage(found.take(LATER_RESERVATIONS_PAGE), hasMore = found.size > LATER_RESERVATIONS_PAGE))
    }
}

/** A page of reservations; [hasMore] when more come after its last one. */
data class ReservationPage(val reservations: List<Reservation>, val hasMore: Boolean)

/** Decision 4A of the reads plan: the days of "Próximas" listened to live, today included. */
const val UPCOMING_LIVE_DAYS = 14

const val LATER_RESERVATIONS_PAGE = 20

private val byArrivalAndRoom = compareBy<Reservation>({ it.stay.checkIn }, { it.roomNumber })
