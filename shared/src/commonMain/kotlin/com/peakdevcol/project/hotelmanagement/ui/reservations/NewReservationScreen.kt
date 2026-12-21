package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.Guest
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_RESERVATION_NIGHTS
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_ROOM_CAPACITY
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.status
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationSource
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationStart
import com.peakdevcol.project.hotelmanagement.domain.model.formatDayRange
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.change_reservation_done
import com.peakdevcol.project.hotelmanagement.resources.change_reservation_error_title
import com.peakdevcol.project.hotelmanagement.resources.change_reservation_save
import com.peakdevcol.project.hotelmanagement.resources.change_reservation_title
import com.peakdevcol.project.hotelmanagement.resources.check_in_confirm
import com.peakdevcol.project.hotelmanagement.resources.check_in_done
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_nights
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_room_not_ready
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_walk_in
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_walk_in_hint
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_adults
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_children
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_dates
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_dates_hint
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_done
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_free_rooms
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_guest
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_guest_change
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_guest_edit
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_guest_new
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_guest_not_found
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_guest_search
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_notes
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_pick_dates
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_pick_room
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_rate_and_source
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_rate_fixed
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_rate_hint
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_reserve
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_room
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_room_option
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_rooms_empty
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_rooms_without_dates
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_searching_rooms
import com.peakdevcol.project.hotelmanagement.resources.reservation_nights_times_rate
import com.peakdevcol.project.hotelmanagement.resources.reservation_rate
import com.peakdevcol.project.hotelmanagement.resources.reservation_source
import com.peakdevcol.project.hotelmanagement.resources.reservation_tax
import com.peakdevcol.project.hotelmanagement.resources.reservation_total
import com.peakdevcol.project.hotelmanagement.resources.reservations_new
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AmountRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Avatar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonSize
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.CountStepper
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListDivider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticProgressBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticSwitchRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MoneyField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SearchField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.initialsOf
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.AppMessagesHost
import com.peakdevcol.project.hotelmanagement.ui.main.DaysRangeDialog
import com.peakdevcol.project.hotelmanagement.ui.main.LocalAppMessages
import com.peakdevcol.project.hotelmanagement.ui.rooms.capacityLabel
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import com.peakdevcol.project.hotelmanagement.resources.new_reservation_recent_guests

/**
 * RF-RES-01 to RF-RES-03: a new reservation, from the days and the people to the guest, or from a
 * free night of the calendar ([start]). With a [reservationId], the same screen changes that reservation (RF-RES-05).
 */
@Composable
fun NewReservationScreen(
    onBack: () -> Unit,
    reservationId: String? = null,
    start: ReservationStart? = null,
    walkIn: Boolean = false,
    walkInRoomId: String? = null,
    /** Decision 5A of 2026-12-12: after "Llega ahora", the stay opens next, with its payment ready. */
    onCheckedIn: (reservationId: String) -> Unit = { onBack() },
    viewModel: NewReservationViewModel = koinViewModel(key = screenKey(reservationId, start, walkIn, walkInRoomId)) {
        parametersOf(NewReservationArguments(reservationId, start, walkIn, walkInRoomId))
    },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val messages = LocalAppMessages.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is NewReservationEffect.Reserved -> {
                    messages.show(getString(Res.string.new_reservation_done, effect.guestName, effect.roomNumber))
                    onBack()
                }
                is NewReservationEffect.Changed -> {
                    messages.show(getString(Res.string.change_reservation_done, effect.guestName, effect.roomNumber))
                    onBack()
                }
                is NewReservationEffect.CheckedIn -> {
                    messages.show(getString(Res.string.check_in_done, effect.guestName, effect.roomNumber))
                    onCheckedIn(effect.reservationId)
                }
                is NewReservationEffect.GuestFailed -> messages.show(getString(effect.error.message()))
            }
        }
    }

    NewReservationContent(state = state, onIntent = viewModel::onIntent, onBack = onBack)
}

@Composable
fun NewReservationContent(state: NewReservationState, onIntent: (NewReservationIntent) -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            MajesticTopBar(title = stringResource(if (state.isChange) Res.string.change_reservation_title else Res.string.reservations_new), onBack = onBack)
        },
        snackbarHost = { AppMessagesHost() },
        containerColor = MajesticTheme.colors.surface,
    ) { padding ->
        val loadError = state.loadError
        if (state.isStarting) {
            MajesticLoading(Modifier.padding(padding))
        } else if (loadError != null) {
            EmptyState(
                icon = MajesticIcons.error,
                title = stringResource(Res.string.change_reservation_error_title),
                message = loadError.text(),
                modifier = Modifier.padding(padding),
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                NewReservationForm(state = state, onIntent = onIntent)
            }
        }
    }
    val today = state.today
    if (state.isPickingDates && today != null) {
        val stay = state.stay
        DaysRangeDialog(
            firstDay = stay?.checkIn ?: today,
            lastDay = stay?.checkOut ?: today.plusDays(1),
            onConfirm = { first, last -> onIntent(NewReservationIntent.DatesChosen(first, last)) },
            onDismiss = { onIntent(NewReservationIntent.DismissDates) },
            title = Res.string.new_reservation_pick_dates,
            firstSelectableDay = today,
            differentDays = true,
        )
    }
    state.guestForm?.let { form -> GuestFormSheet(form = form, isSaving = state.isSavingGuest, onIntent = onIntent) }
    state.roomPicker?.let { picker ->
        RoomPickerSheet(
            title = stringResource(Res.string.new_reservation_pick_room),
            subtitle = freeRoomsText(state.availableRooms.size),
            picker = picker,
            rooms = state.availableRooms.map { it.toOption() },
            selectedRoomId = state.roomId,
            onPickerIntent = { onIntent(NewReservationIntent.RoomPickerChange(it)) },
            onSelect = { onIntent(NewReservationIntent.SelectRoom(it)) },
        )
    }
}

@Composable
private fun NewReservationForm(state: NewReservationState, onIntent: (NewReservationIntent) -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(max = MajesticSizes.content)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(MajesticSpacing.space4),
        verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
    ) {
        SectionLabel(text = stringResource(Res.string.new_reservation_dates))
        StayAndPeople(state = state, onIntent = onIntent)
        SectionLabel(text = stringResource(Res.string.new_reservation_room), modifier = Modifier.padding(top = MajesticSpacing.space2))
        RoomChoice(state = state, onIntent = onIntent)
        SectionLabel(text = stringResource(Res.string.new_reservation_guest), modifier = Modifier.padding(top = MajesticSpacing.space2))
        GuestChoice(state = state, onIntent = onIntent)
        if (state.walkIn && state.guest != null) {
            CheckInFormFields(
                form = state.checkInForm,
                error = state.error,
                showHandoverReason = state.needsHandoverReason,
                onChange = { onIntent(NewReservationIntent.CheckInFormChange(it)) },
            )
        }
        SectionLabel(text = stringResource(Res.string.new_reservation_rate_and_source), modifier = Modifier.padding(top = MajesticSpacing.space2))
        RateAndSource(state = state, onIntent = onIntent)
        Summary(state = state, onIntent = onIntent)
    }
}

@Composable
private fun StayAndPeople(state: NewReservationState, onIntent: (NewReservationIntent) -> Unit) {
    val stay = state.stay
    SectionCard(help = if (state.walkIn) null else stringResource(Res.string.new_reservation_dates_hint)) {
        if (!state.isChange) {
            MajesticSwitchRow(
                title = stringResource(Res.string.new_reservation_walk_in),
                help = stringResource(Res.string.new_reservation_walk_in_hint),
                checked = state.walkIn,
                onCheckedChange = { onIntent(NewReservationIntent.WalkInChange(it)) },
            )
        }
        if (state.walkIn && stay != null) {
            Text(text = formatDayRange(stay.checkIn, stay.checkOut), style = MajesticTheme.typography.label, color = MajesticTheme.colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            CountStepper(
                label = stringResource(Res.string.new_reservation_nights),
                count = stay.nightCount,
                onCountChange = { onIntent(NewReservationIntent.NightsChange(it)) },
                minimum = 1,
                maximum = MAX_RESERVATION_NIGHTS,
            )
        } else {
            MajesticButton(
                text = stay?.let { formatDayRange(it.checkIn, it.checkOut) } ?: stringResource(Res.string.new_reservation_pick_dates),
                onClick = { onIntent(NewReservationIntent.PickDates) },
                style = if (stay == null) ButtonStyle.Primary else ButtonStyle.Outline,
                icon = MajesticIcons.calendar,
                modifier = Modifier.fillMaxWidth(),
            )
            stay?.let { Text(text = nightsLabel(it.nightCount), style = MajesticTheme.typography.label, color = MajesticTheme.colors.ink, maxLines = 1) }
        }
        CountStepper(
            label = stringResource(Res.string.new_reservation_adults),
            count = state.adults,
            onCountChange = { onIntent(NewReservationIntent.AdultsChange(it)) },
            minimum = 1,
            maximum = MAX_ROOM_CAPACITY,
        )
        CountStepper(
            label = stringResource(Res.string.new_reservation_children),
            count = state.children,
            onCountChange = { onIntent(NewReservationIntent.ChildrenChange(it)) },
            maximum = MAX_ROOM_CAPACITY - 1,
        )
    }
}

/**
 * RF-RES-03: the room takes one line, however many are free; the selector opens from it. While
 * other days are searched, the line stays with the chosen room, dimmed under a thin bar.
 */
@Composable
private fun RoomChoice(state: NewReservationState, onIntent: (NewReservationIntent) -> Unit) {
    val openPicker = { onIntent(NewReservationIntent.RoomPickerChange(RoomPickerIntent.Open)) }
    when (val search = state.roomSearch) {
        RoomSearch.NotAsked -> Hint(stringResource(Res.string.new_reservation_rooms_without_dates))
        RoomSearch.Searching -> {
            MajesticProgressBar()
            RoomField(
                chosen = state.listedRooms.firstOrNull { it.room.id == state.roomId }?.toOption(),
                prompt = stringResource(Res.string.new_reservation_pick_room),
                summary = stringResource(Res.string.new_reservation_searching_rooms),
                enabled = false,
                onClick = openPicker,
            )
        }
        is RoomSearch.Failed -> Banner(
            tone = BannerTone.Danger,
            message = search.error.text(),
            actionText = stringResource(Res.string.retry),
            onAction = { onIntent(NewReservationIntent.RetryRooms) },
        )
        is RoomSearch.Found -> if (state.availableRooms.isEmpty()) {
            Hint(stringResource(Res.string.new_reservation_rooms_empty))
        } else {
            RoomField(
                chosen = state.selectedRoom?.toOption(),
                prompt = stringResource(Res.string.new_reservation_pick_room),
                summary = roomSummary(state),
                enabled = true,
                onClick = openPicker,
            )
        }
    }
}

// RF-EST-03: a chosen room that is not Disponible says so, since only an administrator hands it over like that.
@Composable
private fun roomSummary(state: NewReservationState): String {
    val chosen = state.selectedRoom ?: return freeRoomsText(state.availableRooms.size)
    return if (chosen.room.status != RoomStatus.AVAILABLE) {
        stringResource(Res.string.new_reservation_room_not_ready)
    } else {
        stringResource(Res.string.new_reservation_room_option, capacityLabel(chosen.type.capacity), formatPesos(chosen.nightlyRate))
    }
}

@Composable
private fun freeRoomsText(count: Int): String = pluralStringResource(Res.plurals.new_reservation_free_rooms, count, count)

/**
 * RF-RES-01: the guest is chosen among the last ones created, searched by name, document or phone,
 * or created with the name and the phone (decision 5A).
 */
@Composable
private fun GuestChoice(state: NewReservationState, onIntent: (NewReservationIntent) -> Unit) {
    val guest = state.guest
    if (guest != null) {
        ChosenGuest(guest = guest, canChange = !state.isChange, onIntent = onIntent)
        return
    }
    SearchField(
        query = state.guestQuery,
        onQueryChange = { onIntent(NewReservationIntent.GuestQueryChange(it)) },
        placeholder = stringResource(Res.string.new_reservation_guest_search),
        modifier = Modifier.fillMaxWidth(),
    )
    when (val search = state.guestSearch) {
        GuestSearch.Idle -> if (state.guestQuery.isBlank() && state.recentGuests.isNotEmpty()) {
            FieldLabel(text = stringResource(Res.string.new_reservation_recent_guests))
            GuestRows(guests = state.recentGuests, onIntent = onIntent)
        }
        GuestSearch.Searching -> MajesticLoading(Modifier.fillMaxWidth().height(MajesticSizes.controlLarge))
        is GuestSearch.Failed -> Banner(tone = BannerTone.Danger, message = stringResource(search.error.message()))
        is GuestSearch.Found -> if (search.guests.isEmpty()) {
            Hint(stringResource(Res.string.new_reservation_guest_not_found))
        } else {
            GuestRows(guests = search.guests, onIntent = onIntent)
        }
    }
    MajesticButton(
        text = stringResource(Res.string.new_reservation_guest_new),
        onClick = { onIntent(NewReservationIntent.NewGuest) },
        style = ButtonStyle.Outline,
        icon = MajesticIcons.add,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun GuestRows(guests: List<Guest>, onIntent: (NewReservationIntent) -> Unit) {
    ListGroup {
        guests.forEachIndexed { index, found ->
            if (index > 0) ListDivider()
            ListRow(
                title = found.fullName,
                subtitle = found.identityLabel(),
                leading = { Avatar(initials = initialsOf(found.fullName)) },
                onClick = { onIntent(NewReservationIntent.SelectGuest(found.id)) },
            )
        }
    }
}

// Decision 2A of the second PR of M11: the guest of a reservation being changed stays.
@Composable
private fun ChosenGuest(guest: Guest, canChange: Boolean, onIntent: (NewReservationIntent) -> Unit) {
    ListGroup {
        ListRow(
            title = guest.fullName,
            subtitle = guest.identityLabel(),
            leading = { Avatar(initials = initialsOf(guest.fullName)) },
            trailing = if (canChange) {
                {
                    MajesticButton(
                        text = stringResource(Res.string.new_reservation_guest_change),
                        onClick = { onIntent(NewReservationIntent.ChangeGuest) },
                        style = ButtonStyle.Text,
                    )
                }
            } else {
                null
            },
        )
    }
    MajesticButton(
        text = stringResource(Res.string.new_reservation_guest_edit),
        onClick = { onIntent(NewReservationIntent.EditGuest) },
        style = ButtonStyle.Text,
        icon = MajesticIcons.edit,
    )
}

/** RF-RES-02: where the reservation came from and, for an administrator, the rate of each night. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RateAndSource(state: NewReservationState, onIntent: (NewReservationIntent) -> Unit) {
    SectionCard {
        Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            FieldLabel(text = stringResource(Res.string.reservation_source))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
                ReservationSource.entries.forEach { source ->
                    MajesticChip(text = stringResource(source.label()), selected = state.source == source, onClick = { onIntent(NewReservationIntent.SourceSelect(source)) })
                }
            }
        }
        state.selectedRoom?.let { room ->
            if (state.canChangeRate) {
                MoneyField(
                    digits = state.rateText,
                    onDigitsChange = { onIntent(NewReservationIntent.RateChange(it)) },
                    label = stringResource(Res.string.reservation_rate),
                    help = stringResource(Res.string.new_reservation_rate_hint, room.type.name, formatPesos(room.nightlyRate)),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Hint(stringResource(Res.string.new_reservation_rate_fixed, formatPesos(room.nightlyRate)))
            }
        }
        MajesticTextField(
            value = state.notes,
            onValueChange = { onIntent(NewReservationIntent.NotesChange(it)) },
            label = stringResource(Res.string.new_reservation_notes),
            singleLine = false,
            minLines = 2,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** What the stay costs, with the tax it includes, and the button that reserves it. */
@Composable
private fun Summary(state: NewReservationState, onIntent: (NewReservationIntent) -> Unit) {
    SectionCard {
        state.price?.let { price ->
            AmountRow(
                label = stringResource(Res.string.reservation_nights_times_rate, nightsLabel(price.nights), formatPesos(price.nightlyRate)),
                amount = price.total,
            )
            if (price.taxAmount > 0) AmountRow(label = stringResource(Res.string.reservation_tax), amount = price.taxAmount)
            ListDivider()
            AmountRow(label = stringResource(Res.string.reservation_total), amount = price.total, emphasized = true)
        }
        state.error?.takeUnless { state.walkIn && it.isCheckInFieldError }?.let { error -> Banner(tone = BannerTone.Danger, message = error.text()) }
        val action = when {
            state.isChange -> Res.string.change_reservation_save
            state.walkIn -> Res.string.check_in_confirm
            else -> Res.string.new_reservation_reserve
        }
        MajesticButton(
            text = stringResource(action),
            onClick = { onIntent(NewReservationIntent.Reserve) },
            size = ButtonSize.Large,
            icon = MajesticIcons.reservation,
            enabled = state.canReserve,
            loading = state.isReserving,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Hint(text: String) {
    Text(text = text, style = MajesticTheme.typography.body, color = MajesticTheme.colors.inkMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
}

// One screen for each way it opens, so a reservation being changed never shows another one.
private fun screenKey(reservationId: String?, start: ReservationStart?, walkIn: Boolean, walkInRoomId: String?): String = when {
    reservationId != null -> "change-$reservationId"
    walkIn -> "walk-in-$walkInRoomId"
    start != null -> "new-${start.roomId}-${start.checkIn.isoText}"
    else -> "new-reservation"
}
