package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyPeriod
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancySpan
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveFrontDeskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveHotelDayUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveOccupancyUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObservePendingCollectionUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRoomBoardUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskBoardUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTodayReservationsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveWhoIsWorkingUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAttendanceRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeOrderRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomBlockRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTeamAttendanceRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.roomActivity
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.test.runTest

/** Decision of 2026-12-27: Inicio, Habitaciones, Reservas and Tareas are put together in the context they are given. */
class BackgroundBoardsTest {
    private val background = CoroutineName("background")
    private val auth = FakeAuthRepository(userId = "ana")
    private val users = FakeUserRepository(employee("ana", "Ana Rojas"))
    private val rooms = ContextRecordingRooms(FakeRoomRepository(room("r-101", 101)))
    private val types = FakeRoomTypeRepository()
    private val reservations = FakeReservationRepository()
    private val orders = FakeOrderRepository()
    private val tasks = FakeRoomTaskRepository(nights = reservations.nights)
    private val blocks = FakeRoomBlockRepository()
    private val settings = FakeSettingsRepository()

    private val today = ObserveTodayReservationsUseCase(reservations, rooms, settings)

    private fun roomBoard(context: CoroutineContext = EmptyCoroutineContext) =
        ObserveRoomBoardUseCase(auth, users, users, rooms, types, roomActivity(reservations, tasks, orders), blocks, settings, background = context)

    private fun taskBoard(context: CoroutineContext = EmptyCoroutineContext) =
        ObserveTaskBoardUseCase(auth, users, users, rooms, tasks, settings, tasks, reservations, background = context)

    @Test
    fun theDayOfTheHotel() = runTest {
        val working = ObserveWhoIsWorkingUseCase(auth, users, users, FakeTeamAttendanceRepository(FakeAttendanceRepository()), settings)
        ObserveHotelDayUseCase(roomBoard(), today, taskBoard(), working, ObservePendingCollectionUseCase(orders), background).invoke().first()

        assertInBackground()
    }

    @Test
    fun theRooms() = runTest {
        roomBoard(background).invoke().first()

        assertInBackground()
    }

    @Test
    fun theFrontDesk() = runTest {
        ObserveFrontDeskUseCase(today, orders, tasks, blocks, background).invoke().first()

        assertInBackground()
    }

    @Test
    fun theCalendar() = runTest {
        val day = CalendarDate(2026, 11, 22)
        ObserveOccupancyUseCase(reservations, rooms, types, blocks, background)(OccupancyPeriod(OccupancySpan.WEEK, day), day).first()

        assertInBackground()
    }

    @Test
    fun theTasks() = runTest {
        taskBoard(background).invoke().first()

        assertInBackground()
    }

    private fun assertInBackground() = assertEquals(setOf<CoroutineName?>(background), rooms.contexts)
}

private class ContextRecordingRooms(private val rooms: RoomRepository) : RoomRepository by rooms {
    val contexts = mutableSetOf<CoroutineName?>()

    override fun observeRooms(): Flow<List<Room>> = rooms.observeRooms().onStart { contexts += currentCoroutineContext()[CoroutineName] }
}
