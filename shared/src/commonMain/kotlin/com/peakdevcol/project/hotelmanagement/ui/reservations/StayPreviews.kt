package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.Order
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.StayView
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewOrders
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewReservations
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewRooms
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.SheetPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.previewToday

@PhonePreviews
@WidePreviews
@Composable
private fun StayLeavingTodayPreview() = ScreenPreview {
    StayContent(state = leavingToday, onIntent = {}, onBack = {})
}

@PhonePreviews
@Composable
private fun StayInHousePreview() = ScreenPreview {
    StayContent(state = stayState(PreviewReservations.julian, unpaidOrders = emptyList()), onIntent = {}, onBack = {})
}

@ComponentPreviews
@Composable
private fun StayPaymentPreview() = SheetPreview {
    StayPaymentFields(
        form = StayPaymentForm(amountDigits = "160000", method = PaymentMethod.TRANSFER),
        balance = PreviewReservations.marta.balance,
        canConfirm = true,
        isPaying = false,
        onIntent = {},
    )
}

@ComponentPreviews
@Composable
private fun StayRefundPreview() = SheetPreview {
    RefundFields(state = leavingToday.copy(refundForm = RefundForm(amountDigits = "50000", method = PaymentMethod.CASH, reason = "Una noche menos")), onIntent = {})
}

@ComponentPreviews
@Composable
private fun EarlyCheckOutPreview() = SheetPreview {
    EarlyCheckOutFields(view = StayView(PreviewReservations.julian, emptyList(), previewToday, byAdministrator = true), onIntent = {})
}

@ComponentPreviews
@Composable
private fun CheckOutWithoutChargePreview() = SheetPreview {
    WithoutChargeFields(state = leavingToday.copy(checkOutForm = CheckOutForm(withoutCharge = true)), onIntent = {})
}

@ComponentPreviews
@Composable
private fun StayDatesPreview() = SheetPreview {
    StayDatesFields(state = stayState(PreviewReservations.julian).copy(datesForm = StayDatesForm(nights = 4)), onIntent = {})
}

@ComponentPreviews
@Composable
private fun StayRoomChangePreview() = SheetPreview {
    val form = RoomChangeForm(search = RoomSearch.Found(PreviewRooms.available), roomId = PreviewRooms.available.first().room.id)
    val state = stayState(PreviewReservations.julian).copy(roomForm = form)
    RoomChangeFields(state = state, onIntent = {})
    RoomChangeFooter(state = state, onIntent = {})
}

private val leavingToday = stayState(PreviewReservations.marta, listOf(PreviewOrders.dinner)).copy(checkOutForm = CheckOutForm(method = PaymentMethod.CASH))

private fun stayState(reservation: Reservation, unpaidOrders: List<Order> = emptyList()) = StayState(
    isLoading = false,
    view = StayView(reservation, unpaidOrders, previewToday, byAdministrator = true),
    history = HistoryLoad.Loaded(PreviewReservations.history),
)
