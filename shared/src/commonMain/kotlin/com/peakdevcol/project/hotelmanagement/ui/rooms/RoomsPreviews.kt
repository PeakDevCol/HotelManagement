package com.peakdevcol.project.hotelmanagement.ui.rooms

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTypeCatalog
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewOrders
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewRooms
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.SheetPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.previewNow

@PhonePreviews
@Composable
private fun RoomsPreview() = ScreenPreview {
    RoomsContent(state = roomsState, onIntent = {})
}

@WidePreviews
@Composable
private fun RoomsWithDetailPreview() = ScreenPreview {
    RoomsContent(state = roomsState.copy(openRoomId = PreviewRooms.occupied.room.id, detailBeside = true), onIntent = {})
}

@ComponentPreviews
@Composable
private fun RoomDetailOccupiedPreview() = SheetPreview {
    RoomDetailFields(room = PreviewRooms.occupied, state = roomsState, onIntent = {})
}

@ComponentPreviews
@Composable
private fun RoomDetailToCleanPreview() = SheetPreview {
    RoomDetailFields(room = PreviewRooms.dirty, state = roomsState, onIntent = {})
}

@ComponentPreviews
@Composable
private fun RoomDetailAvailablePreview() = SheetPreview {
    RoomDetailFields(room = PreviewRooms.free, state = roomsState, onIntent = {})
}

@ComponentPreviews
@Composable
private fun RoomDetailInMaintenancePreview() = SheetPreview {
    RoomDetailFields(room = PreviewRooms.inMaintenance, state = roomsState, onIntent = {})
}

@ComponentPreviews
@Composable
private fun RoomFormPreview() = SheetPreview {
    val form = RoomForm(roomId = "r-303", numberText = "303", floorText = "3", roomTypeId = PreviewRooms.double.id)
    RoomFormFields(form = form, state = roomsState.copy(form = form), onIntent = {})
}

@PhonePreviews
@Composable
private fun RoomTypesPreview() = ScreenPreview {
    RoomTypesContent(state = roomTypesState, onIntent = {}, onBack = {})
}

@ComponentPreviews
@Composable
private fun RoomTypeFormPreview() = SheetPreview {
    val form = RoomTypeForm(typeId = PreviewRooms.suite.id, name = PreviewRooms.suite.name, capacityText = "4", rateDigits = "320000", taxId = PreviewRooms.suite.taxId)
    RoomTypeFormFields(form = form, state = roomTypesState.copy(form = form), onIntent = {})
}

private val roomsState = RoomsState(isLoading = false, board = PreviewRooms.board, now = previewNow)

private val roomTypesState = RoomTypesState(isLoading = false, catalog = RoomTypeCatalog(types = PreviewRooms.types, taxes = PreviewOrders.taxes))
