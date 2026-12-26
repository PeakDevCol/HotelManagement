package com.peakdevcol.project.hotelmanagement.domain.model

/** RF-EST-09 and RF-EST-07: what the guest in a room still has to pay, only for reception and the administrators (RNF-14). */
data class RoomAccount(
    /** What is left of the stay; negative when the guest paid more than it costs. */
    val stayBalance: Long,
    val unpaidOrderCount: Int = 0,
    val unpaidOrdersAmount: Long = 0,
) {
    val due: Long get() = stayBalance.coerceAtLeast(0) + unpaidOrdersAmount

    /** Decision 10A of M12: an administrator gives it back before the check-out. */
    val credit: Long get() = (-stayBalance).coerceAtLeast(0)
}

/** What the guest of this stay owes, with the [unpaidOrders] to their room. */
fun Reservation.accountWith(unpaidOrders: List<Order>): RoomAccount =
    RoomAccount(stayBalance = balance, unpaidOrderCount = unpaidOrders.size, unpaidOrdersAmount = unpaidOrders.sumOf { it.totalAmount })

/** The orders to a room, by its number. */
fun List<Order>.byRoomNumber(): Map<Int, List<Order>> =
    mapNotNull { order -> (order.destination as? OrderDestination.Room)?.let { it.number to order } }
        .groupBy({ it.first }, { it.second })

/** RF-HAB-04: the last line of a room on the board, what comes next in it. */
sealed interface RoomNextStep {
    /** RF-MAN-03: the block says when the room is free again, or that it has no end date. */
    data class InMaintenance(val block: RoomBlock) : RoomNextStep
    data object UrgentDamage : RoomNextStep

    /** [due] is null for whoever does not see the money of the guests (RNF-14). */
    data class LeavesToday(val due: Long?) : RoomNextStep
    data class ShouldHaveLeft(val on: CalendarDate) : RoomNextStep
    data object ArrivesToday : RoomNextStep

    /** The guest of an earlier day never arrived, and the reservation still holds tonight. */
    data object ArrivalMissed : RoomNextStep
    data class BeingCleaned(val by: String) : RoomNextStep
    data object LeavesTomorrow : RoomNextStep
    data class LeavesOn(val day: CalendarDate) : RoomNextStep

    /** Only for whoever knows the reservations: nobody else can tell that the night is not held. */
    data object FreeTonight : RoomNextStep
}

/** When several apply, the first one wins, in the order approved for the redesign of 2026-12-26. */
fun BoardRoom.nextStepOn(today: CalendarDate): RoomNextStep? {
    if (!room.active) return null
    return block?.let { RoomNextStep.InMaintenance(it) }
        ?: RoomNextStep.UrgentDamage.takeIf { urgentDamage != null }
        ?: departureDueOn(today)
        ?: arrivalStepOn(today)
        ?: cleanerName?.let { RoomNextStep.BeingCleaned(it) }
        ?: quietStepOn(today)
}

private fun BoardRoom.departureDueOn(today: CalendarDate): RoomNextStep? {
    val checkOut = checkOutDate ?: return null
    return when {
        checkOut == today -> RoomNextStep.LeavesToday(account?.due)
        checkOut < today -> RoomNextStep.ShouldHaveLeft(checkOut)
        else -> null
    }
}

private fun BoardRoom.arrivalStepOn(today: CalendarDate): RoomNextStep? = when {
    room.occupancy == Occupancy.OCCUPIED -> null
    arrivesToday -> RoomNextStep.ArrivesToday
    arrival?.isOverdue(today) == true -> RoomNextStep.ArrivalMissed
    else -> null
}

private fun BoardRoom.quietStepOn(today: CalendarDate): RoomNextStep? {
    val checkOut = checkOutDate
    return when {
        checkOut == today.plusDays(1) -> RoomNextStep.LeavesTomorrow
        checkOut != null -> RoomNextStep.LeavesOn(checkOut)
        room.occupancy == Occupancy.VACANT && knowsReservations -> RoomNextStep.FreeTonight
        else -> null
    }
}

/** RF-HAB-04: the main button of a room, which leads to what comes next in it. */
sealed interface RoomMainAction {
    /** [owes] when there is something to charge with the check-out. */
    data class CheckOut(val reservationId: String, val owes: Boolean) : RoomMainAction

    /** The guest does not leave today, so nobody makes a check-out by mistake. */
    data class OpenStay(val reservationId: String) : RoomMainAction
    data class CheckIn(val reservationId: String) : RoomMainAction

    /** Decision 3A of M12: the check-in without a reservation. */
    data object WalkIn : RoomMainAction
    data class OpenCleaning(val taskId: String) : RoomMainAction
    data class OpenMaintenance(val taskId: String) : RoomMainAction

    /** Only an administrator, and only when no cleaning is open: otherwise the task is what leaves the room clean. */
    data object MarkClean : RoomMainAction
}

/** The main button of [room] for who looks at the board, or null when there is nothing for them to do. */
fun RoomBoard.mainActionOf(room: BoardRoom): RoomMainAction? {
    val today = today ?: return null
    if (!room.room.active) return null
    val visibleTasks = room.openTasks.filter { task -> viewer?.sees(task) == true }
    return if (canReceiveGuests) receptionActionOf(room, visibleTasks, today) else visibleTasks.minWithOrNull(byAttention)?.toAction()
}

private fun RoomBoard.receptionActionOf(room: BoardRoom, tasks: List<RoomTask>, today: CalendarDate): RoomMainAction? = when (room.status) {
    RoomStatus.MAINTENANCE -> tasks.firstOrNull { it.id == room.block?.taskId }?.toAction()
    RoomStatus.OCCUPIED -> room.stay?.let { stay ->
        if (stay.stay.checkOut <= today) RoomMainAction.CheckOut(stay.id, owes = (room.account?.due ?: 0) > 0) else RoomMainAction.OpenStay(stay.id)
    }
    RoomStatus.AVAILABLE -> room.arrival.let { arrival ->
        when {
            arrival == null -> RoomMainAction.WalkIn
            // Decision 4A of M12: the check-in is only made on the day of the arrival.
            arrival.isOverdue(today) -> null
            else -> RoomMainAction.CheckIn(arrival.id)
        }
    }
    RoomStatus.DIRTY, RoomStatus.CLEANING ->
        tasks.filter { it.kind == TaskKind.CLEANING }.minWithOrNull(byAttention)?.toAction()
            ?: RoomMainAction.MarkClean.takeIf { canManage && room.room.markableAs == Housekeeping.CLEAN }
}

/** The task being done, before the most urgent one. */
private val byAttention: Comparator<RoomTask> =
    compareBy({ it.state != TaskState.IN_PROGRESS }, { it.priority.ordinal }, { it.type.ordinal })

private fun RoomTask.toAction(): RoomMainAction = when (kind) {
    TaskKind.CLEANING -> RoomMainAction.OpenCleaning(id)
    TaskKind.MAINTENANCE -> RoomMainAction.OpenMaintenance(id)
}
