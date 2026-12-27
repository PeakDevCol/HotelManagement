package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.DocumentType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationSource
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewRooms
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.SheetPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.previewToday

@PhonePreviews
@WidePreviews
@Composable
private fun NewReservationPreview() = ScreenPreview {
    NewReservationContent(
        state = NewReservationState(
            isStarting = false,
            today = previewToday,
            canChangeRate = true,
            stay = Stay(previewToday.plusDays(2), previewToday.plusDays(4)),
            adults = 2,
            roomSearch = RoomSearch.Found(PreviewRooms.available),
            roomId = PreviewRooms.available.first().room.id,
            guest = PreviewPeople.guest,
            source = ReservationSource.WHATSAPP,
            rateText = "180000",
        ),
        onIntent = {},
        onBack = {},
    )
}

@PhonePreviews
@Composable
private fun NewReservationEmptyPreview() = ScreenPreview {
    NewReservationContent(state = NewReservationState(isStarting = false, today = previewToday), onIntent = {}, onBack = {})
}

@ComponentPreviews
@Composable
private fun GuestFormPreview() = SheetPreview {
    val guest = PreviewPeople.guest
    GuestFormFields(
        form = GuestForm(existing = guest, fullName = guest.fullName, phone = guest.phone, documentType = DocumentType.CC, documentNumber = guest.documentNumber.orEmpty()),
        isSaving = false,
        onIntent = {},
    )
}

@ComponentPreviews
@Composable
private fun RoomPickerPreview() = SheetPreview {
    RoomPickerFields(
        picker = RoomPicker(),
        rooms = PreviewRooms.available.map { it.toOption() },
        selectedRoomId = PreviewRooms.available.first().room.id,
        onPickerIntent = {},
        onSelect = {},
    )
}
