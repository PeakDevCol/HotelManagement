package com.peakdevcol.project.hotelmanagement.ui.preview

import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationHistory
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationHistoryEntry
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationSource
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.TodayArrival
import com.peakdevcol.project.hotelmanagement.domain.model.TodayReservations
import kotlin.time.Duration.Companion.hours

/** Made-up reservations around [previewToday], and the day they make at the reception. */
internal object PreviewReservations {
    val andrea = reservation("andrea", 202, "Andrea Castillo", nightsAgo = 0, nights = 2)
    val ricardo = reservation("ricardo", 203, "Ricardo Téllez", nightsAgo = 0, nights = 1)
    val marta = reservation("marta", 204, PreviewPeople.guest.fullName, nightsAgo = 2, nights = 2, state = ReservationState.CHECKED_IN).copy(paidAmount = 200_000)
    val julian = reservation("julian", 301, "Julián Ortiz", nightsAgo = 1, nights = 3, state = ReservationState.CHECKED_IN)
    val upcoming = listOf(
        reservation("paola", 306, "Paola Rincón", nightsAgo = -2, nights = 3),
        reservation("ivan", 302, "Iván Rueda", nightsAgo = -4, nights = 1),
    )

    val day = TodayReservations(
        today = previewToday,
        arrivals = listOf(TodayArrival(andrea, RoomStatus.AVAILABLE), TodayArrival(ricardo, RoomStatus.DIRTY)),
        departures = listOf(marta),
        inHouse = listOf(marta, julian),
    )

    val history = ReservationHistory(
        createdByName = PreviewPeople.receptionist.fullName,
        entries = listOf(
            entry(ReservationEvent("check-in", ReservationEventType.CHECKED_IN, by = "sofia", at = previewNow - 44.hours)),
            entry(ReservationEvent("payment", ReservationEventType.PAYMENT, by = "sofia", at = previewNow - 43.hours, amount = 200_000, method = PaymentMethod.TRANSFER)),
        ),
    )

    private fun entry(event: ReservationEvent) = ReservationHistoryEntry(event, PreviewPeople.receptionist.fullName)

    private fun reservation(id: String, room: Int, guest: String, nightsAgo: Long, nights: Int, state: ReservationState = ReservationState.CONFIRMED): Reservation {
        val checkIn = previewToday.plusDays(-nightsAgo)
        return Reservation(
            id = id,
            guestId = id,
            guestName = guest,
            roomId = "r-$room",
            roomNumber = room,
            stay = Stay(checkIn, checkIn.plusDays(nights.toLong())),
            adults = 2,
            children = 0,
            nightlyRates = List(nights) { 180_000L },
            taxAmount = 0,
            source = ReservationSource.WHATSAPP,
            state = state,
        )
    }
}
