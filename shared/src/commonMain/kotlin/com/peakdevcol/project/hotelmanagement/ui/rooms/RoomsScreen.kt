package com.peakdevcol.project.hotelmanagement.ui.rooms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.BoardRoom
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.nextStepOn
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.cancel
import com.peakdevcol.project.hotelmanagement.resources.error_check_connection
import com.peakdevcol.project.hotelmanagement.resources.nav_rooms
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.resources.rooms_add
import com.peakdevcol.project.hotelmanagement.resources.rooms_clean_pending_message
import com.peakdevcol.project.hotelmanagement.resources.rooms_clean_pending_title
import com.peakdevcol.project.hotelmanagement.resources.rooms_create_type
import com.peakdevcol.project.hotelmanagement.resources.rooms_detail
import com.peakdevcol.project.hotelmanagement.resources.rooms_empty_admin_message
import com.peakdevcol.project.hotelmanagement.resources.rooms_empty_filter_message
import com.peakdevcol.project.hotelmanagement.resources.rooms_empty_filter_title
import com.peakdevcol.project.hotelmanagement.resources.rooms_empty_message
import com.peakdevcol.project.hotelmanagement.resources.rooms_empty_title
import com.peakdevcol.project.hotelmanagement.resources.rooms_error
import com.peakdevcol.project.hotelmanagement.resources.rooms_filter_all
import com.peakdevcol.project.hotelmanagement.resources.rooms_floor
import com.peakdevcol.project.hotelmanagement.resources.rooms_inactive_title
import com.peakdevcol.project.hotelmanagement.resources.rooms_mark_clean
import com.peakdevcol.project.hotelmanagement.resources.rooms_marked_clean
import com.peakdevcol.project.hotelmanagement.resources.rooms_marked_dirty
import com.peakdevcol.project.hotelmanagement.resources.rooms_no_types_message
import com.peakdevcol.project.hotelmanagement.resources.rooms_no_types_title
import com.peakdevcol.project.hotelmanagement.resources.rooms_occupied_of
import com.peakdevcol.project.hotelmanagement.resources.rooms_types
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ConfirmDialog
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticOverflowMenu
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MenuAction
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomDetailTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomTile
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomTileMinWidth
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.RoomTileBesideDetailMinWidth
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ScrollingChipRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.lostitems.RegisterLostItemSheet
import com.peakdevcol.project.hotelmanagement.ui.main.AppMessagesHost
import com.peakdevcol.project.hotelmanagement.ui.main.LocalAppMessages
import com.peakdevcol.project.hotelmanagement.ui.tasks.ReportDamageSheet
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * RF-HAB-04: the board of the rooms, live, by floor. [onBack] is the arrow back to "Más", when the
 * section was opened from there on the phone.
 */
@Composable
fun RoomsScreen(
    onTypesClick: () -> Unit,
    onOpenStay: (reservationId: String) -> Unit,
    onCheckOut: (reservationId: String) -> Unit,
    onCheckIn: (reservationId: String) -> Unit,
    onWalkIn: (roomId: String) -> Unit,
    onOpenTask: (taskId: String) -> Unit,
    onOpenHistory: (roomId: String) -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: RoomsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val messages = LocalAppMessages.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                RoomsEffect.NavigateToRoomTypes -> onTypesClick()
                is RoomsEffect.NavigateToStay -> onOpenStay(effect.reservationId)
                is RoomsEffect.NavigateToCheckOut -> onCheckOut(effect.reservationId)
                is RoomsEffect.NavigateToCheckIn -> onCheckIn(effect.reservationId)
                is RoomsEffect.NavigateToTask -> onOpenTask(effect.taskId)
                is RoomsEffect.NavigateToWalkIn -> onWalkIn(effect.roomId)
                is RoomsEffect.NavigateToHistory -> onOpenHistory(effect.roomId)
                is RoomsEffect.Marked -> {
                    val message = if (effect.housekeeping == Housekeeping.CLEAN) Res.string.rooms_marked_clean else Res.string.rooms_marked_dirty
                    messages.show(getString(message, effect.number))
                }
                is RoomsEffect.Failed -> messages.show(getString(effect.error.message()))
            }
        }
    }

    RoomsContent(state = state, onIntent = viewModel::onIntent, onBack = onBack)
    state.reportRoomNumber?.let { number -> ReportDamageSheet(roomNumber = number, onClose = { viewModel.onIntent(RoomsIntent.CloseReport) }) }
    state.lostItemRoomNumber?.let { number -> RegisterLostItemSheet(roomNumber = number, onClose = { viewModel.onIntent(RoomsIntent.CloseLostItem) }) }
}

/** From [MajesticSizes.twoColumnsWidth] on, the detail goes beside the board; with less room, over it. */
@Composable
fun RoomsContent(state: RoomsState, onIntent: (RoomsIntent) -> Unit, onBack: (() -> Unit)? = null) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val detailBeside = maxWidth >= MajesticSizes.twoColumnsWidth
        LaunchedEffect(detailBeside) { onIntent(RoomsIntent.PlaceDetail(beside = detailBeside)) }
        Scaffold(
            topBar = { RoomsTopBar(state = state, showsSummary = detailBeside, onIntent = onIntent, onBack = onBack) },
            snackbarHost = { AppMessagesHost() },
            containerColor = MajesticTheme.colors.surface,
        ) { padding ->
            RoomsBoard(state = state, detailBeside = detailBeside, onIntent = onIntent, modifier = Modifier.padding(padding))
        }
        if (!detailBeside) state.openRoom?.let { room -> RoomDetailSheet(room = room, state = state, onIntent = onIntent) }
    }
    state.form?.let { form -> RoomFormSheet(form = form, state = state, onIntent = onIntent) }
    if (state.confirmingCleanRoomId != null) ConfirmCleanDialog(onIntent)
}

/** What sets the hotel up is used little, so it goes in the menu, only for the administrators (RF-HAB-01 and RF-HAB-02). */
@Composable
private fun RoomsTopBar(state: RoomsState, showsSummary: Boolean, onIntent: (RoomsIntent) -> Unit, onBack: (() -> Unit)?) {
    val board = state.board
    MajesticTopBar(
        title = stringResource(Res.string.nav_rooms),
        subtitle = if (showsSummary && board.rooms.isNotEmpty()) pluralStringResource(Res.plurals.rooms_occupied_of, board.occupiedCount, board.occupiedCount, board.rooms.size) else null,
        onBack = onBack,
    ) {
        if (board.canManage) {
            MajesticOverflowMenu(
                actions = listOfNotNull(
                    MenuAction(text = stringResource(Res.string.rooms_add), icon = MajesticIcons.add, onClick = { onIntent(RoomsIntent.AddRoom) }).takeIf { state.canAddRooms },
                    MenuAction(text = stringResource(Res.string.rooms_types), icon = MajesticIcons.category, onClick = { onIntent(RoomsIntent.ManageTypes) }),
                ),
            )
        }
    }
}

// Item 1 of the review of 2026-12-21: the pending cleaning is cancelled with the reason the history keeps.
@Composable
private fun ConfirmCleanDialog(onIntent: (RoomsIntent) -> Unit) {
    ConfirmDialog(
        title = stringResource(Res.string.rooms_clean_pending_title),
        message = stringResource(Res.string.rooms_clean_pending_message),
        confirmText = stringResource(Res.string.rooms_mark_clean),
        dismissText = stringResource(Res.string.cancel),
        onConfirm = { onIntent(RoomsIntent.ConfirmClean) },
        onDismiss = { onIntent(RoomsIntent.DismissClean) },
    )
}

@Composable
private fun RoomsBoard(state: RoomsState, detailBeside: Boolean, onIntent: (RoomsIntent) -> Unit, modifier: Modifier = Modifier) {
    when {
        state.isLoading -> MajesticLoading(modifier)
        state.loadFailed -> EmptyState(
            icon = MajesticIcons.error,
            title = stringResource(Res.string.rooms_error),
            message = stringResource(Res.string.error_check_connection),
            actionText = stringResource(Res.string.retry),
            onAction = { onIntent(RoomsIntent.Retry) },
            modifier = modifier,
        )
        detailBeside && state.board.rooms.isNotEmpty() -> BoardWithDetail(state, onIntent, modifier)
        else -> RoomGrid(state = state, showsFilters = true, onIntent = onIntent, modifier = modifier)
    }
}

@Composable
private fun BoardWithDetail(state: RoomsState, onIntent: (RoomsIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        RoomFilters(state, onIntent, modifier = Modifier.padding(horizontal = MajesticSpacing.space4, vertical = MajesticSpacing.space2))
        Row(modifier = Modifier.weight(1f)) {
            RoomGrid(state = state, showsFilters = false, onIntent = onIntent, modifier = Modifier.weight(1f))
            Column(
                modifier = Modifier
                    .width(MajesticSizes.listPane)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(end = MajesticSpacing.space4, top = MajesticSpacing.space2, bottom = MajesticSpacing.space4),
                verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
            ) {
                FloorTitle(stringResource(Res.string.rooms_detail))
                RoomDetailCard(room = state.openRoom, state = state, onIntent = onIntent)
            }
        }
    }
}

@Composable
private fun RoomGrid(state: RoomsState, showsFilters: Boolean, onIntent: (RoomsIntent) -> Unit, modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(if (showsFilters) RoomTileMinWidth else RoomTileBesideDetailMinWidth),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = MajesticSpacing.space4, vertical = MajesticSpacing.space2),
        horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
        verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
    ) {
        if (state.board.rooms.isEmpty()) {
            wholeRow("empty") { EmptyBoard(state, onIntent) }
        } else {
            if (showsFilters) wholeRow("filters") { RoomFilters(state, onIntent) }
            activeRooms(state, onIntent)
        }
        inactiveRooms(state, onIntent)
    }
}

private fun LazyGridScope.wholeRow(key: String, content: @Composable () -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

private fun LazyGridScope.activeRooms(state: RoomsState, onIntent: (RoomsIntent) -> Unit) {
    val floors = state.floors
    if (floors.isEmpty()) {
        wholeRow("empty-filter") {
            EmptyState(
                icon = MajesticIcons.filter,
                title = stringResource(Res.string.rooms_empty_filter_title),
                message = stringResource(Res.string.rooms_empty_filter_message),
            )
        }
    }
    // Prefixed, so a room id never takes the key of a heading.
    floors.forEach { floor ->
        wholeRow("floor-${floor.floor}") { FloorTitle(stringResource(Res.string.rooms_floor, floor.floor)) }
        items(floor.rooms, key = { "room-${it.room.id}" }) { room -> BoardRoomTile(room = room, state = state, onIntent = onIntent) }
    }
}

/** Only administrators get the inactive rooms, to turn them on again. They are not part of any state. */
private fun LazyGridScope.inactiveRooms(state: RoomsState, onIntent: (RoomsIntent) -> Unit) {
    val inactive = state.board.inactiveRooms
    if (inactive.isEmpty() || state.filter != null) return
    wholeRow("inactive") { FloorTitle(stringResource(Res.string.rooms_inactive_title)) }
    items(inactive, key = { "inactive-${it.room.id}" }) { room -> BoardRoomTile(room = room, state = state, onIntent = onIntent) }
}

@Composable
private fun FloorTitle(text: String) {
    SectionLabel(text = text, modifier = Modifier.padding(top = MajesticSpacing.space2))
}

@Composable
private fun BoardRoomTile(room: BoardRoom, state: RoomsState, onIntent: (RoomsIntent) -> Unit) {
    val nextStep = state.board.today?.let(room::nextStepOn)
    RoomTile(
        number = room.room.number,
        typeName = room.typeName(),
        status = room.status,
        detail = nextStep?.label(),
        detailTone = nextStep?.tone() ?: RoomDetailTone.Quiet,
        inactive = !room.room.active,
        guest = room.guestName,
        showsGuests = state.board.canReceiveGuests,
        selected = state.detailBeside && state.openRoomId == room.room.id,
        onClick = { onIntent(RoomsIntent.OpenRoom(room.room.id)) },
    )
}

/** RF-HAB-04: each chip says how many rooms are in that state. */
@Composable
private fun RoomFilters(state: RoomsState, onIntent: (RoomsIntent) -> Unit, modifier: Modifier = Modifier) {
    ScrollingChipRow(modifier = modifier) {
        MajesticChip(
            text = stringResource(Res.string.rooms_filter_all),
            selected = state.filter == null,
            count = state.countOf(null),
            onClick = { onIntent(RoomsIntent.SelectFilter(null)) },
        )
        RoomStatus.entries.forEach { status ->
            MajesticChip(
                text = stringResource(status.filterLabel()),
                selected = state.filter == status,
                count = state.countOf(status),
                onClick = { onIntent(RoomsIntent.SelectFilter(status)) },
            )
        }
    }
}

@Composable
private fun EmptyBoard(state: RoomsState, onIntent: (RoomsIntent) -> Unit) {
    when {
        state.needsTypes -> EmptyState(
            icon = MajesticIcons.category,
            title = stringResource(Res.string.rooms_no_types_title),
            message = stringResource(Res.string.rooms_no_types_message),
            actionText = stringResource(Res.string.rooms_create_type),
            actionIcon = MajesticIcons.add,
            onAction = { onIntent(RoomsIntent.ManageTypes) },
        )
        state.board.canManage -> EmptyState(
            icon = MajesticIcons.room,
            title = stringResource(Res.string.rooms_empty_title),
            message = stringResource(Res.string.rooms_empty_admin_message),
            actionText = stringResource(Res.string.rooms_add),
            actionIcon = MajesticIcons.add,
            onAction = { onIntent(RoomsIntent.AddRoom) },
        )
        else -> EmptyState(
            icon = MajesticIcons.room,
            title = stringResource(Res.string.rooms_empty_title),
            message = stringResource(Res.string.rooms_empty_message),
        )
    }
}
