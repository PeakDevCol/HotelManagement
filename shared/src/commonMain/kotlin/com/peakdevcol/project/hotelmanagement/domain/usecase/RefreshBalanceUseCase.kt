package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.BalanceReport
import com.peakdevcol.project.hotelmanagement.domain.model.operationalDateOf
import com.peakdevcol.project.hotelmanagement.domain.repository.CashClosingRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.PaymentRepository
import kotlin.time.Clock

/**
 * RF-BAL-01 with the decision of 2026-12-24 (second PR): brings a balance already read up to date
 * reading only what was saved after it. Payments and closings are never edited (their rules deny
 * it), so each reading starts at the newest one the report has, and with nothing new it costs one
 * read of each instead of the whole period again (RNF-12).
 */
class RefreshBalanceUseCase(
    private val paymentRepository: PaymentRepository,
    private val cashClosingRepository: CashClosingRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(report: BalanceReport): Result<BalanceReport> {
        val from = report.period.startsAt(report.dayStartMinutes)
        val until = report.period.endsAt(report.dayStartMinutes)
        val newestPayment = report.payments.maxOfOrNull { it.receivedAt } ?: from
        val payments = paymentRepository.paymentsReceived(newestPayment, until).getOrElse { return Result.failure(it) }
        val now = clock.now()
        val newestClosing = report.closings.mapNotNull { it.createdAt }.filter { it < until }.maxOrNull() ?: from
        val closings = cashClosingRepository.closingsOfPeriod(newestClosing, until, now).getOrElse { return Result.failure(it.toPaymentReadError()) }
        return Result.success(report.withNew(payments, closings, operationalDateOf(now, report.dayStartMinutes)))
    }
}
