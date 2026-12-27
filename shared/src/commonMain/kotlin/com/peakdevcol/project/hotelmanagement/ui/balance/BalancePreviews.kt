package com.peakdevcol.project.hotelmanagement.ui.balance

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.BalancePeriod
import com.peakdevcol.project.hotelmanagement.domain.model.BalanceReport
import com.peakdevcol.project.hotelmanagement.domain.model.BalanceSummary
import com.peakdevcol.project.hotelmanagement.domain.model.BalanceTotals
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.CashClosing
import com.peakdevcol.project.hotelmanagement.domain.model.CashClosingDraft
import com.peakdevcol.project.hotelmanagement.domain.model.CashClosingOverview
import com.peakdevcol.project.hotelmanagement.domain.model.CashClosingType
import com.peakdevcol.project.hotelmanagement.domain.model.DaySales
import com.peakdevcol.project.hotelmanagement.domain.model.EmployeeSales
import com.peakdevcol.project.hotelmanagement.domain.model.MethodSales
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDestination
import com.peakdevcol.project.hotelmanagement.domain.model.Payment
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.PendingCollection
import com.peakdevcol.project.hotelmanagement.domain.model.ProductSales
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewOrders
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.previewNow
import com.peakdevcol.project.hotelmanagement.ui.preview.previewToday
import kotlin.time.Duration.Companion.hours

@PhonePreviews
@WidePreviews
@Composable
private fun BalancePreview() = ScreenPreview {
    BalanceContent(state = balanceState, onIntent = {}, onCashClosingClick = {})
}

@PhonePreviews
@Composable
private fun CashClosingPreview() = ScreenPreview {
    CashClosingContent(state = cashClosingState, onIntent = {}, onBack = {})
}

@PhonePreviews
@Composable
private fun BalanceFiltersPreview() = ScreenPreview {
    BalanceFiltersSheet(state = balanceState.copy(isChoosingFilters = true), onIntent = {})
}

private val totals = BalanceTotals(paymentCount = 14, salesAmount = 1_284_000, taxAmount = 94_000, tipAmount = 46_000)

private val balanceState = BalanceState(
    isLoading = false,
    report = BalanceReport(BalancePeriod(CalendarDate(2026, 12, 1), previewToday), dayStartMinutes = 360, payments = emptyList()),
    summary = BalanceSummary(
        totals = totals,
        byDay = listOf(DaySales(previewToday, totals), DaySales(previewToday.plusDays(-1), totals)),
        byMethod = PaymentMethod.entries.map { MethodSales(it, totals) },
        byEmployee = listOf(EmployeeSales(PreviewPeople.waiter.id, PreviewPeople.waiter.fullName, totals)),
        byProduct = listOf(ProductSales("burger", PreviewOrders.burger.name, quantity = 18, amount = 576_000, taxAmount = 46_080)),
    ),
    pending = PendingCollection(inProgressCount = 3, inProgressAmount = 198_000, closedCount = 1, closedAmount = 86_000),
    daysWithoutDailyClosing = setOf(previewToday),
)

private val lastClosing = CashClosing(
    number = 41,
    from = previewNow - 35.hours,
    to = previewNow - 11.hours,
    type = CashClosingType.DAILY,
    expectedCash = 420_000,
    countedCash = 418_000,
    difference = -2_000,
    note = "Faltó el cambio de la mesa 4.",
    closedBy = PreviewPeople.admin.id,
    createdAt = previewNow - 11.hours,
)

private val cashClosingState = CashClosingState(
    isLoading = false,
    overview = CashClosingOverview(
        draft = CashClosingDraft(
            lastClosing = lastClosing,
            payments = listOf(
                Payment(
                    id = "payment",
                    amount = 96_000,
                    tipAmount = 4_000,
                    taxAmount = 0,
                    method = PaymentMethod.CASH,
                    sourceId = PreviewOrders.dinner.id,
                    receivedBy = PreviewPeople.admin.id,
                    receivedAt = previewNow - 1.hours,
                    destination = OrderDestination.Room(204),
                    lines = emptyList(),
                ),
            ),
        ),
        recentClosings = listOf(lastClosing),
    ),
    employeeNames = mapOf(PreviewPeople.admin.id to PreviewPeople.admin.fullName),
    type = CashClosingType.DAILY,
    countedText = "100000",
)
