package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.BoardRoom
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBoard
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.isReceptionOrAdmin
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.EmployeeDirectoryRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomBlockRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTypeRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.time.Clock

/**
 * RF-HAB-04: the rooms with their state and what comes next in each one, live, for every employee.
 * Only an administrator sets them up (RF-HAB-02), so only they get the inactive rooms (decision
 * 1A). Reception and the administrators also get the guests and what they owe (RNF-14): the rules
 * let only them read the reservations, so nobody else listens to them.
 */
class ObserveRoomBoardUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val employeeDirectoryRepository: EmployeeDirectoryRepository,
    private val roomRepository: RoomRepository,
    private val roomTypeRepository: RoomTypeRepository,
    private val observeRoomActivity: ObserveRoomActivityUseCase,
    private val roomBlockRepository: RoomBlockRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock = Clock.System,
    private val background: CoroutineContext = EmptyCoroutineContext,
) {
    operator fun invoke(): Flow<RoomBoard> = flow {
        val userId = authRepository.currentUserId()
        val viewer = userId?.let { userRepository.observeUser(it).first() }
        val canReceiveGuests = viewer?.isReceptionOrAdmin == true
        val today = settingsRepository.reservationToday(clock)
        // RF-MAN-03: the blocks that hold tonight, by room.
        val blocksTonight = roomBlockRepository.observeActiveBlocks().map { blocks -> blocks.filter { it.holdsNight(today) }.associateBy { it.roomId } }
        emitAll(
            combine(
                roomRepository.observeRooms(),
                roomTypeRepository.observeRoomTypes(),
                employeeDirectoryRepository.observeDirectory(),
                observeRoomActivity(today, receivesGuests = canReceiveGuests),
                blocksTonight,
            ) { rooms, types, employees, activity, blocks ->
                val canManage = employees.any { it.id == userId && it.type == UserType.ADMIN }
                val typesById = types.associateBy { it.id }
                val names = employees.associate { it.id to it.fullName }
                val boardRooms = rooms
                    .sortedWith(compareBy({ it.floor }, { it.number }))
                    .map { room ->
                        BoardRoom(
                            room = room,
                            type = typesById[room.roomTypeId],
                            housekeepingChangedByName = room.housekeepingChangedBy?.let(names::get),
                            stay = activity.stayIn(room),
                            block = blocks[room.id],
                            arrival = activity.arrivalTo(room),
                            arrivesToday = activity.arrivesToday(room),
                            openTasks = activity.tasksOf(room),
                            cleanerName = activity.cleanerOf(room)?.let(names::get),
                            account = activity.accountOf(room),
                            knowsReservations = canReceiveGuests,
                        )
                    }
                RoomBoard(
                    rooms = boardRooms.filter { it.room.active },
                    inactiveRooms = if (canManage) boardRooms.filterNot { it.room.active } else emptyList(),
                    types = types.sortedBy { it.name.lowercase() },
                    canManage = canManage,
                    canReceiveGuests = canReceiveGuests,
                    viewer = viewer,
                    today = today,
                )
            },
        )
    }.flowOn(background)
}

private fun RoomActivity.cleanerOf(room: Room): String? =
    tasksOf(room).firstOrNull { it.kind == TaskKind.CLEANING && it.state == TaskState.IN_PROGRESS }?.assignedTo
