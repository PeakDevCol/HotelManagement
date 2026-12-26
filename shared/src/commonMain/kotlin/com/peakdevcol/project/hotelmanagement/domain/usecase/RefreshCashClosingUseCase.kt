package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.CashClosingOverview
import com.peakdevcol.project.hotelmanagement.domain.repository.CashClosingRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.PaymentRepository

/**
 * RF-BAL-06 with the decision of 2026-12-24 (second PR): brings the next closing up to date reading
 * only the newest closing and the payments after the last one counted, which are never edited. If
 * another administrator closed meanwhile, the next closing starts somewhere else and is read whole.
 */
class RefreshCashClosingUseCase(
    private val cashClosingRepository: CashClosingRepository,
    private val paymentRepository: PaymentRepository,
    private val loadCashClosing: LoadCashClosingUseCase,
) {
    suspend operator fun invoke(overview: CashClosingOverview): Result<CashClosingOverview> {
        val draft = overview.draft
        val newestClosing = cashClosingRepository.recentClosings(limit = 1).getOrElse { return Result.failure(it) }.firstOrNull()
        if (newestClosing?.number != draft.lastClosing?.number) return loadCashClosing()
        val payments = paymentRepository.paymentsReceivedAfter(draft.to).getOrElse { return Result.failure(it.toCashClosingError()) }
        return Result.success(overview.copy(draft = draft.withNew(payments)))
    }
}
