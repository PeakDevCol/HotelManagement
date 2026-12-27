package com.peakdevcol.project.hotelmanagement.ui.home

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.CashStatus
import com.peakdevcol.project.hotelmanagement.domain.model.DayMoney
import com.peakdevcol.project.hotelmanagement.domain.model.HotelDaySources
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentTotals
import com.peakdevcol.project.hotelmanagement.domain.model.PendingCollection
import com.peakdevcol.project.hotelmanagement.domain.model.TaskBoard
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewAttendance
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewReservations
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewRooms
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewTasks
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.previewNow
import kotlin.time.Duration.Companion.hours

@PhonePreviews
@WidePreviews
@Composable
private fun HomePreview() = ScreenPreview {
    HomeContent(state = homeState, onIntent = {})
}

@PhonePreviews
@Composable
private fun HomeWithoutConnectionPreview() = ScreenPreview {
    HomeContent(state = HomeState(loadFailed = true, now = previewNow), onIntent = {})
}

private val homeState = HomeState(
    sources = HotelDaySources(
        board = PreviewRooms.board,
        reservations = PreviewReservations.day,
        tasks = TaskBoard(user = PreviewPeople.admin, tasks = PreviewTasks.listings),
        working = PreviewAttendance.working,
        pendingCollection = PendingCollection(inProgressCount = 3, inProgressAmount = 198_000, closedCount = 1, closedAmount = 86_000),
    ),
    money = MoneyLoad.Loaded(
        DayMoney(
            today = PaymentTotals(count = 14, amount = 1_284_000, tips = 46_000),
            cash = CashStatus(lastClosingAt = previewNow - 11.hours, unclosedPayments = 14),
        ),
    ),
    now = previewNow,
    lowStockCount = 3,
)
