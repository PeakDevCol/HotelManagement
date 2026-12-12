package com.peakdevcol.project.hotelmanagement.domain.model

/**
 * RF-ORD-03 and RF-MAN-01: a room to choose, with its type and, only for reception and the
 * administrators, the guest in it (RNF-14).
 */
data class RoomChoice(val room: Room, val type: RoomType?, val guestName: String? = null)

/** RF-ORD-03: the occupied rooms an order can go to, and whether their guests show. */
data class OrderRooms(val rooms: List<RoomChoice>, val withGuests: Boolean)
