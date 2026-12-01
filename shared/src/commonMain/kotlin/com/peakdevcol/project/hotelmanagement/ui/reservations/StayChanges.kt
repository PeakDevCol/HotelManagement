package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.peakdevcol.project.hotelmanagement.domain.model.AvailableRoom
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.formatDayRange
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.domain.model.nightsLeftOn
import com.peakdevcol.project.hotelmanagement.domain.model.status
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_nights
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_room_title
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.resources.stay_dates_confirm
import com.peakdevcol.project.hotelmanagement.resources.stay_dates_credit
import com.peakdevcol.project.hotelmanagement.resources.stay_dates_hint
import com.peakdevcol.project.hotelmanagement.resources.stay_dates_range
import com.peakdevcol.project.hotelmanagement.resources.stay_dates_total
import com.peakdevcol.project.hotelmanagement.resources.stay_change_room
import com.peakdevcol.project.hotelmanagement.resources.stay_refund
import com.peakdevcol.project.hotelmanagement.resources.stay_room_choices
import com.peakdevcol.project.hotelmanagement.resources.stay_room_choices_empty
import com.peakdevcol.project.hotelmanagement.resources.stay_room_hint
import com.peakdevcol.project.hotelmanagement.resources.stay_room_option
import com.peakdevcol.project.hotelmanagement.resources.stay_room_reason
import com.peakdevcol.project.hotelmanagement.resources.stay_room_reason_error
import com.peakdevcol.project.hotelmanagement.resources.stay_room_unpaid_orders
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.CountStepper
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListDivider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIcon
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.rooms.capacityLabel
import com.peakdevcol.project.hotelmanagement.ui.rooms.label
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * RF-EST-05 with decision 2A of the fourth PR of M12: the nights the stay will have, with its new
 * days, total and balance. A shorter stay than what was paid waits for the refund.
 */
@Composable
internal fun StayDatesFields(state: StayState, onIntent: (StayIntent) -> Unit) {
    val form = state.datesForm ?: return
    val change = state.datesChange ?: return
    StayNote(stringResource(Res.string.stay_dates_hint))
    CountStepper(
        label = stringResource(Res.string.new_reservation_nights),
        count = form.nights,
        onCountChange = { onIntent(StayIntent.NightsChange(it)) },
        minimum = state.fewestNights,
        maximum = state.mostNights,
    )
    StayNote(stringResource(Res.string.stay_dates_range, formatDayRange(change.stay.checkIn, change.stay.checkOut), nightsLabel(change.stay.nightCount)))
    StayNote(stringResource(Res.string.stay_dates_total, formatPesos(change.total), formatPesos(change.balance.coerceAtLeast(0))))
    if (state.datesCredit > 0) {
        Banner(tone = BannerTone.Warning, message = stringResource(Res.string.stay_dates_credit, formatPesos(state.datesCredit)))
        if (state.canRefund) {
            MajesticButton(text = stringResource(Res.string.stay_refund), onClick = { onIntent(StayIntent.StartRefund) }, style = ButtonStyle.Outline)
        }
    }
    form.error?.let { error -> Banner(tone = BannerTone.Danger, message = error.text()) }
    StayFormButtons(
        confirm = stringResource(Res.string.stay_dates_confirm),
        canConfirm = state.canConfirmDates,
        isSaving = state.isSaving,
        onConfirm = { onIntent(StayIntent.ConfirmDatesChange) },
        onIntent = onIntent,
    )
}

/**
 * RF-EST-06 with decisions 11A of M12 and 3A and 5A of its fourth PR: the rooms free for the
 * nights left, the reason for one that is not ready, and the orders that stay in the room it leaves.
 */
@Composable
internal fun RoomChangeFields(state: StayState, onIntent: (StayIntent) -> Unit) {
    val form = state.roomForm ?: return
    val view = state.view ?: return
    val reservation = view.reservation
    StayNote(stringResource(Res.string.stay_room_hint, reservation.roomNumber))
    if (view.unpaidOrders.isNotEmpty()) {
        Banner(
            tone = BannerTone.Warning,
            message = pluralStringResource(
                Res.plurals.stay_room_unpaid_orders,
                view.unpaidOrders.size,
                view.unpaidOrders.size,
                reservation.roomNumber,
                formatPesos(view.unpaidOrders.sumOf { it.totalAmount }),
            ),
        )
    }
    when (val search = form.search) {
        RoomSearch.NotAsked, RoomSearch.Searching -> MajesticLoading(Modifier.fillMaxWidth().height(MajesticSizes.controlLarge))
        is RoomSearch.Failed -> Banner(tone = BannerTone.Danger, message = search.error.text(), actionText = stringResource(Res.string.retry), onAction = { onIntent(StayIntent.StartRoomChange) })
        is RoomSearch.Found -> RoomChoices(state, onIntent)
    }
    if (state.needsHandoverReason) {
        MajesticTextField(
            value = form.reason,
            onValueChange = { onIntent(StayIntent.RoomChangeReasonChange(it)) },
            label = stringResource(Res.string.stay_room_reason),
            error = if (form.error == ReservationError.BlankReason) stringResource(Res.string.stay_room_reason_error) else null,
            singleLine = false,
            minLines = 2,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    form.error?.takeUnless { it == ReservationError.BlankReason }?.let { error -> Banner(tone = BannerTone.Danger, message = error.text()) }
    StayFormButtons(
        confirm = stringResource(Res.string.stay_change_room),
        canConfirm = state.canConfirmRoomChange,
        isSaving = state.isSaving,
        onConfirm = { onIntent(StayIntent.ConfirmRoomChange) },
        onIntent = onIntent,
    )
}

@Composable
private fun RoomChoices(state: StayState, onIntent: (StayIntent) -> Unit) {
    val nightsLeft = state.view?.let { view -> view.reservation.nightsLeftOn(view.today) } ?: return
    SectionLabel(text = stringResource(Res.string.stay_room_choices, formatDayRange(nightsLeft.checkIn, nightsLeft.checkOut)))
    val rooms = state.roomChoices
    if (rooms.isEmpty()) {
        StayNote(stringResource(Res.string.stay_room_choices_empty))
        return
    }
    ListGroup {
        rooms.forEachIndexed { index, room ->
            if (index > 0) ListDivider()
            RoomChoice(room = room, selected = room.room.id == state.roomForm?.roomId, onClick = { onIntent(StayIntent.RoomSelect(room.room.id)) })
        }
    }
}

// Decision 11A of M12: the stay keeps its rate, so the room shows its status and not its price.
@Composable
private fun RoomChoice(room: AvailableRoom, selected: Boolean, onClick: () -> Unit) {
    ListRow(
        title = stringResource(Res.string.new_reservation_room_title, room.room.number, room.type.name),
        subtitle = stringResource(Res.string.stay_room_option, capacityLabel(room.type.capacity), stringResource(room.room.status.label())),
        leading = { MajesticIcon(icon = if (selected) MajesticIcons.roomFilled else MajesticIcons.room, contentDescription = null, tint = MajesticTheme.colors.inkMuted) },
        trailing = if (selected) ({ MajesticIcon(icon = MajesticIcons.checkCircle, contentDescription = null, tint = MajesticTheme.colors.primary) }) else null,
        onClick = onClick,
    )
}
