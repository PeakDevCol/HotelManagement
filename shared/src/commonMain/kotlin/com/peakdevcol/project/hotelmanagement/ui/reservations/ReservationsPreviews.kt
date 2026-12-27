package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyCalendar
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyPeriod
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyRoom
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancySpan
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationHistory
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewReservations
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewRooms
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.SheetPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.previewToday

@PhonePreviews
@Composable
private fun ReservationsTodayPreview() = ScreenPreview {
    ReservationsContent(state = reservationsState, onIntent = {})
}

@WidePreviews
@Composable
private fun ReservationsWithCalendarPreview() = ScreenPreview {
    ReservationsContent(state = reservationsState.copy(calendarBeside = true, calendarPeriod = calendarPeriod.copy(span = OccupancySpan.WEEK)), onIntent = {})
}

@PhonePreviews
@Composable
private fun ReservationsCalendarPreview() = ScreenPreview {
    ReservationsContent(state = reservationsState.copy(tab = ReservationsTab.CALENDAR), onIntent = {})
}

@PhonePreviews
@Composable
private fun ReservationsInHousePreview() = ScreenPreview {
    ReservationsContent(state = reservationsState.copy(tab = ReservationsTab.IN_HOUSE), onIntent = {})
}

@PhonePreviews
@Composable
private fun ReservationsUpcomingPreview() = ScreenPreview {
    ReservationsContent(state = reservationsState.copy(tab = ReservationsTab.UPCOMING), onIntent = {})
}

@ComponentPreviews
@Composable
private fun ReservationDetailPreview() = SheetPreview {
    val arriving = PreviewReservations.andrea
    ReservationDetailContent(
        reservation = arriving,
        state = reservationsState.copy(openReservationId = arriving.id, history = HistoryLoad.Loaded(ReservationHistory(PreviewPeople.receptionist.fullName, emptyList()))),
        onIntent = {},
    )
}

private val calendarPeriod = OccupancyPeriod.from(previewToday)

private val reservationsState = ReservationsState(
    isLoading = false,
    reservations = PreviewReservations.upcoming,
    today = PreviewReservations.day,
    calendarToday = previewToday,
    calendarPeriod = calendarPeriod,
    occupancy = OccupancyCalendar(
        period = calendarPeriod,
        rooms = (listOf(PreviewReservations.andrea, PreviewReservations.ricardo, PreviewReservations.marta, PreviewReservations.julian) + PreviewReservations.upcoming)
            .sortedBy { it.roomNumber }
            .map { OccupancyRoom(PreviewRooms.room(it.roomNumber).room, PreviewRooms.double.name, listOf(it)) },
    ),
)
