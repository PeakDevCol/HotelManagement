package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TodayArrival
import com.peakdevcol.project.hotelmanagement.domain.model.TodayReservations
import com.peakdevcol.project.hotelmanagement.domain.model.byRoomNumber
import com.peakdevcol.project.hotelmanagement.domain.repository.OrderRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomBlockRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTaskRepository
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

/**
 * RF-RES-09 with the redesign of 2026-12-26: the day of the reception, live, with what each guest
 * who leaves owes and what each arrival waits for. The orders, the tasks and the blocks are only
 * the open ones, with the queries other screens already use (RNF-12).
 */
class ObserveFrontDeskUseCase(
    private val observeTodayReservations: ObserveTodayReservationsUseCase,
    private val orderRepository: OrderRepository,
    private val roomTaskRepository: RoomTaskRepository,
    private val roomBlockRepository: RoomBlockRepository,
    private val background: CoroutineContext = EmptyCoroutineContext,
) {
    operator fun invoke(): Flow<TodayReservations> = combine(
        observeTodayReservations(),
        orderRepository.observeOpenOrders(),
        roomTaskRepository.observeOpenTasks(),
        roomBlockRepository.observeActiveBlocks(),
    ) { day, orders, tasks, blocks ->
        val cleanings = tasks.filter { it.kind == TaskKind.CLEANING }.groupBy { it.roomId }
        val blockedTonight = blocks.filter { it.holdsNight(day.today) }.map(RoomBlock::roomId).toSet()
        day.copy(
            arrivals = day.arrivals.map { arrival -> arrival.inRoom(cleanings[arrival.reservation.roomId].orEmpty(), blockedTonight) },
            unpaidOrders = orders.byRoomNumber(),
        )
    }.flowOn(background)

    private fun TodayArrival.inRoom(cleanings: List<RoomTask>, blockedTonight: Set<String>): TodayArrival = copy(
        roomStatus = if (reservation.roomId in blockedTonight) RoomStatus.MAINTENANCE else roomStatus,
        // The one already put first, so the row never asks for it twice.
        cleaning = cleanings.minWithOrNull(compareBy({ it.priority != TaskPriority.URGENT }, { it.type.ordinal })),
    )
}
