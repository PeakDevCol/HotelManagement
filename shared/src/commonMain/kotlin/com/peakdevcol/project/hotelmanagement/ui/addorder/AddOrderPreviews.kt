package com.peakdevcol.project.hotelmanagement.ui.addorder

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.DestinationDraft
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDestination
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewOrders
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewRooms
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.SheetPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews
import com.peakdevcol.project.hotelmanagement.ui.reservations.toOption

@PhonePreviews
@WidePreviews
@Composable
private fun AddOrderPreview() = ScreenPreview {
    AddOrderContent(state = AddOrderState(picker = PreviewOrders.picker, destination = OrderDestination.Room(204)), onIntent = {}, onClose = {})
}

@PhonePreviews
@Composable
private fun AddProductsPreview() = ScreenPreview {
    AddProductsContent(state = AddProductsState(picker = PreviewOrders.picker, order = PreviewOrders.dinner), onIntent = {}, onClose = {})
}

@PhonePreviews
@Composable
private fun ProductPickerPreview() = ScreenPreview {
    ProductPickerContent(picker = PreviewOrders.picker, onIntent = {}, onRetryCatalog = {})
}

@PhonePreviews
@Composable
private fun DestinationPreview() = ScreenPreview {
    DestinationSheet(draft = DestinationDraft(), state = AddOrderState(), onIntent = {})
}

@ComponentPreviews
@Composable
private fun OrderRoomChoicePreview() = SheetPreview {
    val rooms = PreviewRooms.available.mapIndexed { index, room ->
        room.toOption().copy(nightlyRate = null, status = null, guestName = listOf("Marta Lucía Peña", "Julián Ortiz", null)[index % 3])
    }
    OrderRoomChoice(state = AddOrderState(orderRooms = rooms, destination = OrderDestination.Room(304)), onIntent = {})
}
