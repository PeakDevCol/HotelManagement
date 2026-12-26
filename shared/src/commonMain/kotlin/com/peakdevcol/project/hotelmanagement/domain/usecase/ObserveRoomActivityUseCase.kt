package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.Order
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDestination
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.RoomAccount
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.isOverdue
import com.peakdevcol.project.hotelmanagement.domain.repository.OrderRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ReservationRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomNightRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** What happens today in the rooms: who is in them, who arrives, what is owed and what has to be done. */
data class RoomActivity(
    val today: CalendarDate,
    private val staysByRoom: Map<String, Reservation> = emptyMap(),
    private val arrivalsByRoom: Map<String, Reservation> = emptyMap(),
    private val roomsWithArrival: Set<String> = emptySet(),
    private val tasksByRoom: Map<String, List<RoomTask>> = emptyMap(),
    private val ordersByRoomNumber: Map<Int, List<Order>> = emptyMap(),
) {
    fun stayIn(room: Room): Reservation? = staysByRoom[room.id]
    fun arrivalTo(room: Room): Reservation? = arrivalsByRoom[room.id]
    fun arrivesToday(room: Room): Boolean = room.id in roomsWithArrival
    fun tasksOf(room: Room): List<RoomTask> = tasksByRoom[room.id].orEmpty()

    fun accountOf(room: Room): RoomAccount? = stayIn(room)?.let { stay ->
        val orders = ordersByRoomNumber[room.number].orEmpty()
        RoomAccount(stayBalance = stay.balance, unpaidOrderCount = orders.size, unpaidOrdersAmount = orders.sumOf { it.totalAmount })
    }
}

/**
 * RF-HAB-04 with the redesign of 2026-12-26: what the board needs to say what comes next in each
 * room, live. It only listens to what is open and with the queries other screens already use
 * (RNF-12). Whoever does not receive guests learns the arrivals from the nights, which carry no
 * personal data, and never listens to the reservations or the orders (RNF-14).
 */
class ObserveRoomActivityUseCase(
    private val reservationRepository: ReservationRepository,
    private val roomNightRepository: RoomNightRepository,
    private val roomTaskRepository: RoomTaskRepository,
    private val orderRepository: OrderRepository,
) {
    operator fun invoke(today: CalendarDate, receivesGuests: Boolean): Flow<RoomActivity> =
        if (receivesGuests) activityWithGuests(today) else activityWithoutGuests(today)

    private fun activityWithGuests(today: CalendarDate): Flow<RoomActivity> = combine(
        reservationRepository.observeCheckedIn(),
        reservationRepository.observeConfirmedUntil(today),
        orderRepository.observeOpenOrders(),
        tasksByRoom(),
    ) { stays, confirmed, orders, tasks ->
        // A missed arrival only matters while its reservation holds tonight; the one of today goes over it.
        val arrivals = confirmed.filter { it.stay.checkOut > today }.sortedBy { it.stay.checkIn }
        RoomActivity(
            today = today,
            staysByRoom = stays.associateBy { it.roomId },
            arrivalsByRoom = arrivals.associateBy { it.roomId },
            roomsWithArrival = arrivals.filterNot { it.isOverdue(today) }.map { it.roomId }.toSet(),
            tasksByRoom = tasks,
            ordersByRoomNumber = orders.groupByRoomNumber(),
        )
    }

    private fun activityWithoutGuests(today: CalendarDate): Flow<RoomActivity> =
        combine(roomNightRepository.observeArrivals(today), tasksByRoom()) { arrivals, tasks ->
            RoomActivity(today = today, roomsWithArrival = arrivals.map { it.roomId }.toSet(), tasksByRoom = tasks)
        }

    private fun tasksByRoom(): Flow<Map<String, List<RoomTask>>> = roomTaskRepository.observeOpenTasks().map { tasks -> tasks.groupBy { it.roomId } }

    private fun List<Order>.groupByRoomNumber(): Map<Int, List<Order>> =
        mapNotNull { order -> (order.destination as? OrderDestination.Room)?.let { it.number to order } }
            .groupBy({ it.first }, { it.second })
}
