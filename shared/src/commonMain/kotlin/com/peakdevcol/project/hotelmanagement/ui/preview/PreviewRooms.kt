package com.peakdevcol.project.hotelmanagement.ui.preview

import com.peakdevcol.project.hotelmanagement.domain.model.AvailableRoom
import com.peakdevcol.project.hotelmanagement.domain.model.BoardRoom
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.RoomAccount
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBoard
import com.peakdevcol.project.hotelmanagement.domain.model.RoomType
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.number
import kotlin.time.Duration.Companion.hours

/** Made-up rooms, one for each thing that can come next in a room. */
internal object PreviewRooms {
    val double = RoomType("double", "Doble", capacity = 2, baseRate = 180_000)
    val suite = RoomType("suite", "Suite con balcón", capacity = 4, baseRate = 320_000, taxId = "consumption")
    val types = listOf(double, suite)

    val free = room(303)
    val dirty = room(203, Housekeeping.DIRTY).copy(arrival = PreviewReservations.ricardo, arrivesToday = true)
    val occupied = room(204).let { vacant ->
        vacant.copy(
            room = vacant.room.copy(occupancy = Occupancy.OCCUPIED, expectedCheckOutDate = previewToday),
            stay = PreviewReservations.marta,
            account = RoomAccount(stayBalance = 160_000, unpaidOrderCount = 1, unpaidOrdersAmount = 46_000),
        )
    }
    val inMaintenance = room(305).let { vacant ->
        vacant.copy(block = RoomBlock("block", vacant.room.id, Stay(previewToday, previewToday.plusDays(3)), "El aire acondicionado gotea", "air", PreviewPeople.technician.id))
    }

    val board = RoomBoard(
        rooms = listOf(room(202).copy(arrival = PreviewReservations.andrea, arrivesToday = true), dirty, occupied, room(206, Housekeeping.CLEANING), free, inMaintenance),
        types = types,
        canManage = true,
        canReceiveGuests = true,
        viewer = PreviewPeople.admin,
        today = previewToday,
    )

    val available = listOf(AvailableRoom(free.room, double, nightlyRate = double.baseRate, taxRate = 0)) +
        listOf(304, 306, 401).map { number -> AvailableRoom(room(number).room.copy(roomTypeId = suite.id), suite, nightlyRate = suite.baseRate, taxRate = 0) }

    fun room(number: Int, housekeeping: Housekeeping = Housekeeping.CLEAN) = BoardRoom(
        room = Room("r-$number", number, double.id, floor = number / 100, housekeeping = housekeeping, housekeepingChangedAt = previewNow - 2.hours),
        type = double,
        housekeepingChangedByName = PreviewPeople.housekeeper.fullName,
        knowsReservations = true,
    )
}
