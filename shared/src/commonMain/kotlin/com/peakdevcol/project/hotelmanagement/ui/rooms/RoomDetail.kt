package com.peakdevcol.project.hotelmanagement.ui.rooms

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.peakdevcol.project.hotelmanagement.domain.model.BoardRoom
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.RoomAccount
import com.peakdevcol.project.hotelmanagement.domain.model.RoomMainAction
import com.peakdevcol.project.hotelmanagement.domain.model.formatBogotaDayAndTime
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.domain.model.isOverdue
import com.peakdevcol.project.hotelmanagement.domain.model.mainActionOf
import com.peakdevcol.project.hotelmanagement.domain.model.operationalDateOf
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.destination_room_number
import com.peakdevcol.project.hotelmanagement.resources.room_history_open
import com.peakdevcol.project.hotelmanagement.resources.room_status_cleaning
import com.peakdevcol.project.hotelmanagement.resources.room_status_dirty
import com.peakdevcol.project.hotelmanagement.resources.rooms_account_balance
import com.peakdevcol.project.hotelmanagement.resources.rooms_account_credit
import com.peakdevcol.project.hotelmanagement.resources.rooms_account_due
import com.peakdevcol.project.hotelmanagement.resources.rooms_account_orders
import com.peakdevcol.project.hotelmanagement.resources.rooms_account_settled
import com.peakdevcol.project.hotelmanagement.resources.rooms_charge_and_check_out
import com.peakdevcol.project.hotelmanagement.resources.rooms_check_in
import com.peakdevcol.project.hotelmanagement.resources.rooms_detail_empty
import com.peakdevcol.project.hotelmanagement.resources.rooms_edit
import com.peakdevcol.project.hotelmanagement.resources.rooms_fact_arrival_missed
import com.peakdevcol.project.hotelmanagement.resources.rooms_fact_arrives_today
import com.peakdevcol.project.hotelmanagement.resources.rooms_fact_clean
import com.peakdevcol.project.hotelmanagement.resources.rooms_fact_last_cleaning
import com.peakdevcol.project.hotelmanagement.resources.rooms_fact_leaves_today
import com.peakdevcol.project.hotelmanagement.resources.rooms_floor
import com.peakdevcol.project.hotelmanagement.resources.rooms_inactive_hint
import com.peakdevcol.project.hotelmanagement.resources.rooms_lost_item
import com.peakdevcol.project.hotelmanagement.resources.rooms_mark_clean
import com.peakdevcol.project.hotelmanagement.resources.rooms_mark_dirty
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_arrives_today
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_being_cleaned
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_leaves_on
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_should_have_left
import com.peakdevcol.project.hotelmanagement.resources.rooms_next_urgent_damage
import com.peakdevcol.project.hotelmanagement.resources.rooms_open_cleaning
import com.peakdevcol.project.hotelmanagement.resources.rooms_open_maintenance
import com.peakdevcol.project.hotelmanagement.resources.rooms_open_stay
import com.peakdevcol.project.hotelmanagement.resources.rooms_walk_in
import com.peakdevcol.project.hotelmanagement.resources.stay_check_out
import com.peakdevcol.project.hotelmanagement.resources.tasks_report
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ActionGrid
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AmountDueRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonSize
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FactGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FactRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.GridAction
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIconButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomStatusBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SheetHeader
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SheetHeaderExtras
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskSheet
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import com.peakdevcol.project.hotelmanagement.ui.reservations.peopleLabel
import kotlin.time.Instant
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The detail over the board: a sheet on the phone, a dialog on a window too narrow for [RoomDetailCard]. */
@Composable
internal fun RoomDetailSheet(room: BoardRoom, state: RoomsState, onIntent: (RoomsIntent) -> Unit) {
    TaskSheet(
        title = stringResource(Res.string.destination_room_number, room.room.number),
        subtitle = room.summary(),
        header = roomHeaderExtras(room, state, onIntent),
        onDismiss = { onIntent(RoomsIntent.CloseRoom) },
        asDialog = LocalWideWindow.current,
    ) {
        RoomDetailFields(room = room, state = state, onIntent = onIntent)
    }
}

/** The detail beside the board, or what to do to see one. */
@Composable
internal fun RoomDetailCard(room: BoardRoom?, state: RoomsState, onIntent: (RoomsIntent) -> Unit) {
    SectionCard {
        if (room == null) {
            Text(text = stringResource(Res.string.rooms_detail_empty), style = MajesticTheme.typography.body, color = MajesticTheme.colors.inkMuted)
        } else {
            SheetHeader(
                title = stringResource(Res.string.destination_room_number, room.room.number),
                subtitle = room.summary(),
                extras = roomHeaderExtras(room, state, onIntent),
            )
            RoomDetailFields(room = room, state = state, onIntent = onIntent)
        }
    }
}

private fun roomHeaderExtras(room: BoardRoom, state: RoomsState, onIntent: (RoomsIntent) -> Unit) = SheetHeaderExtras(
    badge = if (room.room.active) ({ RoomStatusBadge(status = room.status) }) else null,
    action = if (state.board.canManage) ({ EditRoomButton(onClick = { onIntent(RoomsIntent.EditRoom(room.room.id)) }) }) else null,
)

@Composable
private fun EditRoomButton(onClick: () -> Unit) {
    MajesticIconButton(icon = MajesticIcons.edit, contentDescription = stringResource(Res.string.rooms_edit), onClick = onClick, tint = MajesticTheme.colors.ink)
}

/** RF-HAB-04: who is in the room and how it is, what is owed, what comes next and what else can be done with it. */
@Composable
fun RoomDetailFields(room: BoardRoom, state: RoomsState, onIntent: (RoomsIntent) -> Unit) {
    if (!room.room.active) {
        Text(text = stringResource(Res.string.rooms_inactive_hint), style = MajesticTheme.typography.body, color = MajesticTheme.colors.inkMuted)
    } else {
        RoomFacts(room = room, state = state, onIntent = onIntent)
    }
    room.account?.let { account ->
        AmountDueRow(label = stringResource(Res.string.rooms_account_due), supporting = account.breakdown(), amount = account.due)
    }
    state.board.mainActionOf(room)?.let { action ->
        MajesticButton(
            text = stringResource(action.label()),
            onClick = { onIntent(RoomsIntent.Proceed(room.room.id, action)) },
            size = ButtonSize.Large,
            icon = action.icon(),
            loading = action == RoomMainAction.MarkClean && state.markingRoomId == room.room.id,
            maxLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    ActionGrid(actions = state.otherActionsOf(room).map { it.toGridAction(room, onIntent) })
}

@Composable
private fun RoomFacts(room: BoardRoom, state: RoomsState, onIntent: (RoomsIntent) -> Unit) {
    val today = state.board.today
    FactGroup {
        room.stay?.let { stay ->
            FactRow(icon = MajesticIcons.person, title = stay.guestName, supporting = "${peopleLabel(stay.adults, stay.children)} · ${departureLabel(stay.stay.checkOut, today)}")
        } ?: room.checkOutDate?.let { checkOut -> FactRow(icon = MajesticIcons.person, title = departureLabel(checkOut, today)) }
        ArrivalFact(room = room, today = today)
        room.urgentDamage?.let { damage ->
            FactRow(icon = MajesticIcons.error, title = stringResource(Res.string.rooms_next_urgent_damage), supporting = damage.description.ifBlank { null }, danger = true)
        }
        room.block?.let { block -> FactRow(icon = MajesticIcons.maintenance, title = block.freeAgainLabel(), supporting = block.reason) }
        CleaningFact(room = room, state = state, onIntent = onIntent)
    }
}

/** Also while another guest is still in the room, so reception knows it has to be ready today. */
@Composable
private fun ArrivalFact(room: BoardRoom, today: CalendarDate?) {
    val arrival = room.arrival
    if (arrival != null && today != null) {
        val day = formatWeekday(arrival.stay.checkIn)
        val label = if (arrival.isOverdue(today)) Res.string.rooms_fact_arrival_missed else Res.string.rooms_fact_arrives_today
        FactRow(icon = MajesticIcons.reservation, title = arrival.guestName, supporting = "${peopleLabel(arrival.adults, arrival.children)} · ${stringResource(label, day)}")
    } else if (room.nextStepArrives) {
        FactRow(icon = MajesticIcons.reservation, title = stringResource(Res.string.rooms_next_arrives_today))
    }
}

// The night of the arrival stays marked after the check-in, when nobody else is to arrive.
private val BoardRoom.nextStepArrives: Boolean get() = arrivesToday && room.occupancy == Occupancy.VACANT

/**
 * How clean the room is. The room keeps who changed its cleaning last, whatever the change was, so
 * it only tells the last cleaning while the room is clean.
 */
@Composable
private fun CleaningFact(room: BoardRoom, state: RoomsState, onIntent: (RoomsIntent) -> Unit) {
    val changedAt = room.room.housekeepingChangedAt
    val title = when (room.room.housekeeping) {
        Housekeeping.DIRTY -> stringResource(Res.string.room_status_dirty)
        Housekeeping.CLEANING -> stringResource(Res.string.room_status_cleaning)
        Housekeeping.CLEAN -> changedAt?.let { stringResource(Res.string.rooms_fact_last_cleaning, momentLabel(it, state)) } ?: stringResource(Res.string.rooms_fact_clean)
    }
    val supporting = if (room.room.housekeeping == Housekeeping.CLEAN) {
        room.housekeepingChangedByName
    } else {
        room.cleanerName?.let { stringResource(Res.string.rooms_next_being_cleaned, it) }
    }
    val correction = state.housekeepingCorrectionOf(room)
    FactRow(
        icon = MajesticIcons.cleaning,
        title = title,
        supporting = supporting,
        action = if (correction == null) null else ({ CorrectionButton(room = room, correction = correction, state = state, onIntent = onIntent) }),
    )
}

/** Decision 9A of M15: the cleaning tasks change the housekeeping; an administrator corrects it by hand. */
@Composable
private fun CorrectionButton(room: BoardRoom, correction: Housekeeping, state: RoomsState, onIntent: (RoomsIntent) -> Unit) {
    MajesticButton(
        text = stringResource(if (correction == Housekeeping.CLEAN) Res.string.rooms_mark_clean else Res.string.rooms_mark_dirty),
        onClick = { onIntent(RoomsIntent.MarkHousekeeping(room.room.id, correction)) },
        style = ButtonStyle.Text,
        loading = state.markingRoomId == room.room.id,
    )
}

/** "hoy, 9:10 a. m.", inside a sentence and never cut in the middle of the hour. Days go from midnight, as people say them. */
private fun momentLabel(at: Instant, state: RoomsState): String =
    formatBogotaDayAndTime(at, today = operationalDateOf(state.now, dayStartMinutes = 0)).replaceFirstChar(Char::lowercase)
        .let { moment -> moment.substringBeforeLast(", ") + ", " + moment.substringAfterLast(", ").replace(' ', NON_BREAKING_SPACE) }

private const val NON_BREAKING_SPACE = '\u00A0'

@Composable
private fun departureLabel(checkOut: CalendarDate, today: CalendarDate?): String {
    val day = formatWeekday(checkOut)
    return when {
        today != null && checkOut == today -> stringResource(Res.string.rooms_fact_leaves_today, day)
        today != null && checkOut < today -> stringResource(Res.string.rooms_next_should_have_left, day)
        else -> stringResource(Res.string.rooms_next_leaves_on, day)
    }
}

/** "Saldo $160.000 + pedido $46.000", or that nothing is owed. */
@Composable
private fun RoomAccount.breakdown(): String {
    val parts = listOfNotNull(
        if (stayBalance > 0) stringResource(Res.string.rooms_account_balance, formatPesos(stayBalance)) else null,
        if (unpaidOrderCount > 0) pluralStringResource(Res.plurals.rooms_account_orders, unpaidOrderCount, unpaidOrderCount, formatPesos(unpaidOrdersAmount)) else null,
    ).joinToString(" + ").replaceFirstChar(Char::uppercase)
    return listOfNotNull(
        parts.ifEmpty { if (credit > 0) null else stringResource(Res.string.rooms_account_settled) },
        if (credit > 0) stringResource(Res.string.rooms_account_credit, formatPesos(credit)) else null,
    ).joinToString(" · ")
}

private fun RoomMainAction.label() = when (this) {
    is RoomMainAction.CheckOut -> if (owes) Res.string.rooms_charge_and_check_out else Res.string.stay_check_out
    is RoomMainAction.OpenStay -> Res.string.rooms_open_stay
    is RoomMainAction.CheckIn -> Res.string.rooms_check_in
    RoomMainAction.WalkIn -> Res.string.rooms_walk_in
    is RoomMainAction.OpenCleaning -> Res.string.rooms_open_cleaning
    is RoomMainAction.OpenMaintenance -> Res.string.rooms_open_maintenance
    RoomMainAction.MarkClean -> Res.string.rooms_mark_clean
}

private fun RoomMainAction.icon(): DrawableResource = when (this) {
    is RoomMainAction.CheckOut -> MajesticIcons.logOut
    is RoomMainAction.OpenStay -> MajesticIcons.reservation
    is RoomMainAction.CheckIn, RoomMainAction.WalkIn, RoomMainAction.MarkClean -> MajesticIcons.checkCircle
    is RoomMainAction.OpenCleaning -> MajesticIcons.cleaning
    is RoomMainAction.OpenMaintenance -> MajesticIcons.maintenance
}

@Composable
private fun RoomOtherAction.toGridAction(room: BoardRoom, onIntent: (RoomsIntent) -> Unit): GridAction = when (this) {
    RoomOtherAction.STAY -> GridAction(stringResource(Res.string.rooms_open_stay), MajesticIcons.reservation) { room.stay?.let { onIntent(RoomsIntent.OpenStay(it.id)) } }
    RoomOtherAction.REPORT_DAMAGE -> GridAction(stringResource(Res.string.tasks_report), MajesticIcons.maintenance) { onIntent(RoomsIntent.ReportDamage(room.room.id)) }
    RoomOtherAction.LOST_ITEM -> GridAction(stringResource(Res.string.rooms_lost_item), MajesticIcons.search) { onIntent(RoomsIntent.RegisterLostItem(room.room.id)) }
    RoomOtherAction.HISTORY -> GridAction(stringResource(Res.string.room_history_open), MajesticIcons.timelapse) { onIntent(RoomsIntent.OpenHistory(room.room.id)) }
}

/** "Doble · 2 personas · Piso 2". */
@Composable
private fun BoardRoom.summary(): String =
    listOfNotNull(typeName(), type?.let { capacityLabel(it.capacity) }, stringResource(Res.string.rooms_floor, room.floor))
        .joinToString(" · ")
