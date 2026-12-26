package com.peakdevcol.project.hotelmanagement.domain.model

/** A room as the board shows it: with its type and the name of who marked its housekeeping by hand. */
data class BoardRoom(
    val room: Room,
    /** Null when the type no longer exists. The room is still shown, so nothing gets lost from sight. */
    val type: RoomType?,
    val housekeepingChangedByName: String? = null,
    /** RF-HAB-04: the guest in the room, only for reception and the administrators (RNF-14). */
    val stay: Reservation? = null,
    /** RF-MAN-03: the block that holds tonight, if any. */
    val block: RoomBlock? = null,
    /** The guest of a free room who arrives today, or who did not arrive and still holds tonight; as private as [stay]. */
    val arrival: Reservation? = null,
    /** A reservation arrives today. Every employee knows it, without the guest (RF-LIM-02). */
    val arrivesToday: Boolean = false,
    val openTasks: List<RoomTask> = emptyList(),
    /** Who is cleaning the room right now. */
    val cleanerName: String? = null,
    /** What the guest in the room owes, only for reception and the administrators (RNF-14). */
    val account: RoomAccount? = null,
    /** Whether who looks at the board reads the reservations, so an empty [arrival] means the night is free. */
    val knowsReservations: Boolean = false,
) {
    /** Section 6.8: a block in effect today wins over every other state. */
    val status: RoomStatus get() = if (block != null) RoomStatus.MAINTENANCE else room.status

    val checkOutDate: CalendarDate? get() = room.expectedCheckOutDate.takeIf { room.occupancy == Occupancy.OCCUPIED }

    /** RF-MAN-02: an urgent damage counts until its task is finished, also while it is being repaired. */
    val urgentDamage: RoomTask?
        get() = openTasks.firstOrNull { it.isOpen && it.kind == TaskKind.MAINTENANCE && it.priority == TaskPriority.URGENT }

    /** The guest the board names: the one in the room or, while it is free, the one who is to arrive. */
    val guestName: String? get() = stay?.guestName ?: arrival?.guestName?.takeIf { room.occupancy == Occupancy.VACANT }
}

/** The rooms of one floor, by number. */
data class RoomFloor(val floor: Int, val rooms: List<BoardRoom>)

/**
 * RF-HAB-04: every active room, live. An administrator also gets the inactive rooms, to turn them on
 * again, since types and rooms are set up from the board itself (decision 1A).
 */
data class RoomBoard(
    val rooms: List<BoardRoom> = emptyList(),
    val inactiveRooms: List<BoardRoom> = emptyList(),
    /** Every type, active or not, by name. */
    val types: List<RoomType> = emptyList(),
    val canManage: Boolean = false,
    /** Reception and the administrators see the guests and make the check-in (RNF-14, decision 3A of M12). */
    val canReceiveGuests: Boolean = false,
    /** Who looks at the board, for the tasks they may open (RF-TAR-01). */
    val viewer: User? = null,
    /** The operational day; null until the board is read. */
    val today: CalendarDate? = null,
) {
    val occupiedCount: Int get() = rooms.count { it.room.occupancy == Occupancy.OCCUPIED }

    fun roomOf(roomId: String): BoardRoom? = (rooms + inactiveRooms).firstOrNull { it.room.id == roomId }
}

/** The floors from the lowest, each with its rooms by number. */
fun List<BoardRoom>.byFloor(): List<RoomFloor> =
    groupBy { it.room.floor }
        .entries
        .sortedBy { it.key }
        .map { (floor, rooms) -> RoomFloor(floor, rooms.sortedBy { it.room.number }) }

/** RF-HAB-01: the types of room and the taxes their rate can include (P27). */
data class RoomTypeCatalog(
    /** By name, active or not. */
    val types: List<RoomType> = emptyList(),
    val taxes: List<Tax> = emptyList(),
) {
    fun taxOf(type: RoomType): Tax? = taxes.firstOrNull { it.id == type.taxId }
}
