package com.peakdevcol.project.hotelmanagement.ui.lostitems

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemError
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemListing
import com.peakdevcol.project.hotelmanagement.domain.model.formatBogotaDateTime
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.destination_room_number
import com.peakdevcol.project.hotelmanagement.resources.lost_item_error_blank_description
import com.peakdevcol.project.hotelmanagement.resources.lost_item_error_blank_place
import com.peakdevcol.project.hotelmanagement.resources.lost_item_error_blank_reason
import com.peakdevcol.project.hotelmanagement.resources.lost_item_error_blank_receiver
import com.peakdevcol.project.hotelmanagement.resources.lost_item_error_changed
import com.peakdevcol.project.hotelmanagement.resources.lost_item_error_not_allowed
import com.peakdevcol.project.hotelmanagement.resources.lost_item_error_unknown
import com.peakdevcol.project.hotelmanagement.resources.task_error_missing_room
import com.peakdevcol.project.hotelmanagement.resources.task_error_no_connection
import com.peakdevcol.project.hotelmanagement.resources.task_error_no_session
import com.peakdevcol.project.hotelmanagement.resources.task_room_unknown
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

fun LostItemError.message(): StringResource = when (this) {
    LostItemError.MissingRoom -> Res.string.task_error_missing_room
    LostItemError.BlankDescription -> Res.string.lost_item_error_blank_description
    LostItemError.BlankPlace -> Res.string.lost_item_error_blank_place
    LostItemError.BlankReceiver -> Res.string.lost_item_error_blank_receiver
    LostItemError.BlankReason -> Res.string.lost_item_error_blank_reason
    LostItemError.Changed -> Res.string.lost_item_error_changed
    LostItemError.NoConnection -> Res.string.task_error_no_connection
    LostItemError.NotAllowed -> Res.string.lost_item_error_not_allowed
    LostItemError.NoSession -> Res.string.task_error_no_session
    LostItemError.Unknown -> Res.string.lost_item_error_unknown
}

/** "Habitación 305". */
@Composable
fun LostItemListing.roomLabel(): String =
    roomNumber?.let { stringResource(Res.string.destination_room_number, it) } ?: stringResource(Res.string.task_room_unknown)

/** "Habitación 305 · Recepción, cajón 2 · 3 dic 2026, 10:00 a. m.". */
@Composable
fun LostItemListing.summary(): String =
    listOfNotNull(roomLabel(), item.storedAt, item.foundAt?.let(::formatBogotaDateTime)).joinToString(" · ")
