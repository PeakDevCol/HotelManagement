package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.domain.model.status
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.check_in_alternatives
import com.peakdevcol.project.hotelmanagement.resources.check_in_alternatives_empty
import com.peakdevcol.project.hotelmanagement.resources.check_in_confirm
import com.peakdevcol.project.hotelmanagement.resources.check_in_done
import com.peakdevcol.project.hotelmanagement.resources.check_in_error_title
import com.peakdevcol.project.hotelmanagement.resources.check_in_hand_over_anyway
import com.peakdevcol.project.hotelmanagement.resources.check_in_keep_room
import com.peakdevcol.project.hotelmanagement.resources.check_in_pick_other_room
import com.peakdevcol.project.hotelmanagement.resources.check_in_ready_rooms
import com.peakdevcol.project.hotelmanagement.resources.check_in_room
import com.peakdevcol.project.hotelmanagement.resources.check_in_room_chosen
import com.peakdevcol.project.hotelmanagement.resources.check_in_room_not_ready
import com.peakdevcol.project.hotelmanagement.resources.check_in_room_not_ready_admin
import com.peakdevcol.project.hotelmanagement.resources.check_in_room_occupied
import com.peakdevcol.project.hotelmanagement.resources.check_in_room_ready
import com.peakdevcol.project.hotelmanagement.resources.check_in_title
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_room_option
import com.peakdevcol.project.hotelmanagement.resources.reservation_stay
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonSize
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticSwitchRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomStatusBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.AppMessagesHost
import com.peakdevcol.project.hotelmanagement.ui.main.LocalAppMessages
import com.peakdevcol.project.hotelmanagement.ui.rooms.capacityLabel
import com.peakdevcol.project.hotelmanagement.ui.rooms.label
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** RF-EST-01 and RF-EST-03: the check-in of [reservationId], which arrives today. */
@Composable
fun CheckInScreen(
    reservationId: String,
    onBack: () -> Unit,
    /** Decision 5A of 2026-12-12: the stay opens next, with its payment ready. */
    onCheckedIn: (reservationId: String) -> Unit = { onBack() },
    viewModel: CheckInViewModel = koinViewModel(key = "check-in-$reservationId") { parametersOf(reservationId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val messages = LocalAppMessages.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is CheckInEffect.CheckedIn -> {
                    messages.show(getString(Res.string.check_in_done, effect.guestName, effect.roomNumber))
                    onCheckedIn(effect.reservationId)
                }
            }
        }
    }

    CheckInContent(state = state, onIntent = viewModel::onIntent, onBack = onBack)
}

@Composable
fun CheckInContent(state: CheckInState, onIntent: (CheckInIntent) -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = { MajesticTopBar(title = stringResource(Res.string.check_in_title), onBack = onBack) },
        snackbarHost = { AppMessagesHost() },
        containerColor = MajesticTheme.colors.surface,
    ) { padding ->
        val loadError = state.loadError
        when {
            state.isLoading -> MajesticLoading(Modifier.padding(padding))
            loadError != null -> EmptyState(
                icon = MajesticIcons.error,
                title = stringResource(Res.string.check_in_error_title),
                message = loadError.text(),
                actionText = stringResource(Res.string.retry),
                onAction = { onIntent(CheckInIntent.Retry) },
                modifier = Modifier.padding(padding),
            )
            else -> Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                CheckInBody(state = state, onIntent = onIntent)
            }
        }
    }
    state.roomPicker?.let { picker ->
        RoomPickerSheet(
            title = stringResource(Res.string.check_in_pick_other_room),
            subtitle = readyRoomsText(state.readyAlternatives.size),
            picker = picker,
            rooms = state.readyAlternatives.map { it.toOption() },
            selectedRoomId = state.otherRoomId,
            onPickerIntent = { onIntent(CheckInIntent.RoomPickerChange(it)) },
            onSelect = { onIntent(CheckInIntent.SelectOtherRoom(it)) },
        )
    }
}

@Composable
private fun CheckInBody(state: CheckInState, onIntent: (CheckInIntent) -> Unit) {
    val reservation = state.reservation ?: return
    Column(
        modifier = Modifier
            .widthIn(max = MajesticSizes.content)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(MajesticSpacing.space4),
        verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
    ) {
        Text(text = reservation.guestName, style = MajesticTheme.typography.title, color = MajesticTheme.colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            text = "${stringResource(Res.string.reservation_stay, formatWeekday(reservation.stay.checkIn), formatWeekday(reservation.stay.checkOut))} · " +
                "${nightsLabel(reservation.stay.nightCount)} · ${peopleLabel(reservation.adults, reservation.children)}",
            style = MajesticTheme.typography.body,
            color = MajesticTheme.colors.inkMuted,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        SectionLabel(text = stringResource(Res.string.check_in_room), modifier = Modifier.padding(top = MajesticSpacing.space2))
        RoomCheck(state = state, onIntent = onIntent)
        CheckInFormFields(
            form = state.form,
            error = state.error,
            showHandoverReason = state.handOverAnyway && state.otherRoom == null,
            onChange = { onIntent(CheckInIntent.Form(it)) },
        )
        state.error?.takeUnless { it.isCheckInFieldError }?.let { error -> Banner(tone = BannerTone.Danger, message = error.text()) }
        MajesticButton(
            text = stringResource(Res.string.check_in_confirm),
            onClick = { onIntent(CheckInIntent.CheckIn) },
            size = ButtonSize.Large,
            icon = MajesticIcons.checkCircle,
            enabled = state.canCheckIn,
            loading = state.isCheckingIn,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** RF-EST-03: the room of the reservation, and what to do when it is not Disponible. */
@Composable
private fun RoomCheck(state: CheckInState, onIntent: (CheckInIntent) -> Unit) {
    val reservation = state.reservation ?: return
    val room = state.room
    val otherRoom = state.otherRoom
    SectionCard {
        room?.let { RoomStatusBadge(status = it.status) }
        when {
            otherRoom != null -> {
                Info(stringResource(Res.string.check_in_room_chosen, otherRoom.room.number, reservation.roomNumber))
                MajesticButton(
                    text = stringResource(Res.string.check_in_keep_room, reservation.roomNumber),
                    onClick = { onIntent(CheckInIntent.KeepRoom) },
                    style = ButtonStyle.Text,
                )
            }
            state.roomIsReady -> Info(stringResource(Res.string.check_in_room_ready, reservation.roomNumber))
            room == null || room.status == RoomStatus.OCCUPIED -> Info(stringResource(Res.string.check_in_room_occupied, reservation.roomNumber))
            state.canHandOverAnyway -> {
                Info(stringResource(Res.string.check_in_room_not_ready_admin, reservation.roomNumber, stringResource(room.status.label())))
                MajesticSwitchRow(
                    title = stringResource(Res.string.check_in_hand_over_anyway),
                    checked = state.handOverAnyway,
                    onCheckedChange = { onIntent(CheckInIntent.HandOverAnywayChange(it)) },
                )
            }
            else -> Info(stringResource(Res.string.check_in_room_not_ready, reservation.roomNumber, stringResource(room.status.label())))
        }
    }
    if (!state.roomIsReady && !state.handOverAnyway) Alternatives(state = state, onIntent = onIntent)
}

// RF-EST-03: one line for the other room, however many are ready; the selector opens from it.
@Composable
private fun Alternatives(state: CheckInState, onIntent: (CheckInIntent) -> Unit) {
    when (val search = state.alternatives) {
        RoomSearch.NotAsked -> Unit
        RoomSearch.Searching -> MajesticLoading(Modifier.fillMaxWidth().height(MajesticSizes.controlLarge))
        is RoomSearch.Failed -> Banner(tone = BannerTone.Danger, message = search.error.text(), actionText = stringResource(Res.string.retry), onAction = { onIntent(CheckInIntent.Retry) })
        is RoomSearch.Found -> {
            SectionLabel(text = stringResource(Res.string.check_in_alternatives))
            val rooms = state.readyAlternatives
            val otherRoom = state.otherRoom
            if (rooms.isEmpty()) {
                Info(stringResource(Res.string.check_in_alternatives_empty))
            } else {
                RoomField(
                    chosen = otherRoom?.toOption(),
                    prompt = stringResource(Res.string.check_in_pick_other_room),
                    summary = if (otherRoom == null) {
                        readyRoomsText(rooms.size)
                    } else {
                        stringResource(Res.string.new_reservation_room_option, capacityLabel(otherRoom.type.capacity), formatPesos(otherRoom.nightlyRate))
                    },
                    enabled = true,
                    onClick = { onIntent(CheckInIntent.RoomPickerChange(RoomPickerIntent.Open)) },
                )
            }
        }
    }
}

@Composable
private fun readyRoomsText(count: Int): String = pluralStringResource(Res.plurals.check_in_ready_rooms, count, count)

@Composable
private fun Info(text: String) {
    Text(text = text, style = MajesticTheme.typography.body, color = MajesticTheme.colors.ink, maxLines = 4, overflow = TextOverflow.Ellipsis)
}
