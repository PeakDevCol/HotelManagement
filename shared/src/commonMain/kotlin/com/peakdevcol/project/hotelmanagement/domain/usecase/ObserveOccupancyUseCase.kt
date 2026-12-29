package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_BLOCK_NIGHTS
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_RESERVATION_NIGHTS
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyCalendar
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyPeriod
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyRoom
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.holdsANightIn
import com.peakdevcol.project.hotelmanagement.domain.repository.ReservationRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomBlockRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTypeRepository
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/**
 * RF-RES-04: the rooms by floor and number, live, with the reservations and the blocks that hold
 * their nights in the period.
 */
class ObserveOccupancyUseCase(
    private val reservationRepository: ReservationRepository,
    private val roomRepository: RoomRepository,
    private val roomTypeRepository: RoomTypeRepository,
    private val roomBlockRepository: RoomBlockRepository,
    private val background: CoroutineContext = EmptyCoroutineContext,
) {
    operator fun invoke(period: OccupancyPeriod, today: CalendarDate): Flow<OccupancyCalendar> {
        val isAlreadyListenedTo = period.firstDay >= today && period.lastDay < liveUntil(today)
        return combine(
            if (isAlreadyListenedTo) reservationsFromToday(today) else reservationsAround(period),
            if (isAlreadyListenedTo) roomBlockRepository.observeActiveBlocks() else blocksAround(period),
            roomRepository.observeRooms(),
            roomTypeRepository.observeRoomTypes(),
        ) { reservations, blocks, rooms, types ->
            val holding = reservations
                .filter { it.state in HOLDING_STATES && it.holdsANightIn(period) }
                .groupBy { it.roomId }
            val blocked = blocks.filter { it.holdsANightIn(period) }.groupBy { it.roomId }
            val typeNames = types.associate { it.id to it.name }
            // An inactive room still shows while a reservation holds it, so no stay gets lost from sight.
            val shown = rooms
                .filter { room -> room.active || room.id in holding }
                .sortedWith(compareBy({ it.floor }, { it.number }))
                .map { room ->
                    OccupancyRoom(
                        room = room,
                        typeName = typeNames[room.roomTypeId],
                        reservations = holding[room.id].orEmpty().sortedBy { it.stay.checkIn },
                        blocks = blocked[room.id].orEmpty().sortedBy { it.days.from },
                    )
                }
            OccupancyCalendar(period = period, rooms = shown)
        }.flowOn(background)
    }

    /**
     * RNF-12: whoever holds a night from today on is in the hotel, did not arrive yet or arrives in
     * the live days. They are the same queries "Hoy", "En casa" and "Próximas" listen to, and
     * Firestore answers equal queries of a device with a single listener, so they are not charged again.
     */
    private fun reservationsFromToday(today: CalendarDate): Flow<List<Reservation>> = combine(
        reservationRepository.observeCheckedIn(),
        reservationRepository.observeConfirmedUntil(today),
        reservationRepository.observeConfirmedBetween(today, liveUntil(today)),
        // The one in the hotel wins while a check-in goes from a query to the other.
    ) { inHouse, untilToday, upcoming -> (inHouse + untilToday + upcoming).distinctBy { it.id } }

    // A reservation has at most 30 nights (decision 4A), so the ones that touch the period arrive
    // from 30 days before it: only those are read (RNF-12), with a range on one field.
    private fun reservationsAround(period: OccupancyPeriod): Flow<List<Reservation>> =
        reservationRepository.observeArrivingBetween(period.firstDay.plusDays(-MAX_RESERVATION_NIGHTS.toLong()), period.lastDay.plusDays(1))

    private fun blocksAround(period: OccupancyPeriod): Flow<List<RoomBlock>> = combine(
        // RF-MAN-03: a block also has at most 30 nights, so the same margin brings every one that touches the period.
        roomBlockRepository.observeBlocksStartingBetween(period.firstDay.plusDays(-MAX_BLOCK_NIGHTS.toLong()), period.lastDay.plusDays(1)),
        // Item 8 of the review of 2026-12-21: a block with no end date may have started long before.
        roomBlockRepository.observeActiveBlocks().map { blocks -> blocks.filter { it.isOpenEnded } },
    ) { starting, openEnded -> (starting + openEnded).distinctBy { it.id } }

    private fun liveUntil(today: CalendarDate): CalendarDate = today.plusDays(UPCOMING_LIVE_DAYS.toLong())

    private companion object {
        val HOLDING_STATES = setOf(ReservationState.CONFIRMED, ReservationState.CHECKED_IN)
    }
}
