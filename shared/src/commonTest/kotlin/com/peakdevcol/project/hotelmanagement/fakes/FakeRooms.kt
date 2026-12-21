package com.peakdevcol.project.hotelmanagement.fakes

import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.HousekeepingMark
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.RoomError
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.RoomType
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.repository.HousekeepingRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTypeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlin.time.Instant
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import kotlinx.coroutines.flow.map

fun roomType(id: String, name: String, capacity: Int = 2, baseRate: Long = 250_000, taxId: String? = null, active: Boolean = true) =
    RoomType(id = id, name = name, capacity = capacity, baseRate = baseRate, taxId = taxId, active = active)

fun room(id: String, number: Int, roomTypeId: String = "double", floor: Int = number / 100) =
    Room(id = id, number = number, roomTypeId = roomTypeId, floor = floor)

class FakeRoomTypeRepository(vararg types: RoomType) : RoomTypeRepository {
    val types = MutableStateFlow(types.toList())
    var saveFailure: RoomError? = null

    override fun observeRoomTypes(): Flow<List<RoomType>> = types

    override suspend fun save(type: RoomType): Result<Unit> {
        saveFailure?.let { return Result.failure(it) }
        types.value = types.value.filterNot { it.id == type.id } + type
        return Result.success(Unit)
    }
}

/**
 * The rooms of the hotel, and the housekeeping marked by hand on them: like Firestore, a mark
 * changes the same room the board listens to, signed with the time of [now].
 */
class FakeRoomRepository(vararg rooms: Room, private val now: Instant = Instant.parse("2026-11-21T14:00:00Z")) :
    RoomRepository, HousekeepingRepository {
    val rooms = MutableStateFlow(rooms.toList())
    var readFailure: Throwable? = null
    var saveFailure: RoomError? = null
    var markFailure: RoomError? = null
    val created = mutableListOf<Room>()
    val updated = mutableListOf<Room>()

    override fun observeRooms(): Flow<List<Room>> = readFailure?.let { error -> flow { throw error } } ?: rooms

    override fun observeOccupiedRooms(): Flow<List<Room>> = observeRooms().map { rooms -> rooms.filter { it.occupancy == Occupancy.OCCUPIED } }

    override suspend fun create(room: Room): Result<Unit> {
        saveFailure?.let { return Result.failure(it) }
        created += room
        rooms.value += room
        return Result.success(Unit)
    }

    // Like the update of Firestore, only the data of the room changes, never its state.
    override suspend fun updateData(room: Room): Result<Unit> {
        saveFailure?.let { return Result.failure(it) }
        updated += room
        rooms.value = rooms.value.map { stored ->
            if (stored.id == room.id) stored.copy(number = room.number, roomTypeId = room.roomTypeId, floor = room.floor, active = room.active) else stored
        }
        return Result.success(Unit)
    }

    /** The cleanings of the rooms, which a mark by hand creates or cancels in the same write. */
    val cleanings = MutableStateFlow<List<RoomTask>>(emptyList())
    val marks = mutableListOf<HousekeepingMark>()

    override suspend fun openCleanings(roomId: String): Result<List<RoomTask>> =
        Result.success(cleanings.value.filter { it.roomId == roomId && it.isOpen })

    override suspend fun mark(mark: HousekeepingMark): Result<Unit> {
        markFailure?.let { return Result.failure(it) }
        marks += mark
        rooms.value = rooms.value.map { stored ->
            if (stored.id == mark.roomId) stored.copy(housekeeping = mark.housekeeping, housekeepingChangedBy = mark.markedBy, housekeepingChangedAt = now) else stored
        }
        val cancelledIds = mark.cancelledCleanings.map { it.task.id }.toSet()
        cleanings.value = cleanings.value.map { if (it.id in cancelledIds) it.copy(state = TaskState.CANCELLED) else it } + listOfNotNull(mark.newCleaning)
        return Result.success(Unit)
    }
}
