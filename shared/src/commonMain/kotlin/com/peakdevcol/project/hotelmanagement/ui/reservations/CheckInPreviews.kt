package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.CompanionFields
import com.peakdevcol.project.hotelmanagement.domain.model.DocumentType
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInStart
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewReservations
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewRooms
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.previewToday

@PhonePreviews
@Composable
private fun CheckInPreview() = ScreenPreview {
    CheckInContent(
        state = CheckInState(isLoading = false, start = checkInStart(Housekeeping.CLEAN), form = checkInForm),
        onIntent = {},
        onBack = {},
    )
}

@PhonePreviews
@Composable
private fun CheckInRoomNotReadyPreview() = ScreenPreview {
    CheckInContent(
        state = CheckInState(isLoading = false, start = checkInStart(Housekeeping.DIRTY), alternatives = RoomSearch.Found(PreviewRooms.available), form = checkInForm),
        onIntent = {},
        onBack = {},
    )
}

private fun checkInStart(housekeeping: Housekeeping) = CheckInStart(
    reservation = PreviewReservations.andrea,
    guest = PreviewPeople.guest.copy(id = PreviewReservations.andrea.guestId, fullName = PreviewReservations.andrea.guestName),
    room = PreviewRooms.room(PreviewReservations.andrea.roomNumber, housekeeping).room,
    today = previewToday,
    byAdministrator = false,
)

private val checkInForm = CheckInForm(
    documentType = DocumentType.CC,
    documentNumber = "1000000000",
    nationality = "Colombiana",
    companions = listOf(CompanionFields(adult = true, fullName = "Felipe Castillo", documentType = DocumentType.CC, documentNumber = "1000000001")),
    dataConsent = true,
)
