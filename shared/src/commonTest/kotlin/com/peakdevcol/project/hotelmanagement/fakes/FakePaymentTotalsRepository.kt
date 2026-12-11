package com.peakdevcol.project.hotelmanagement.fakes

import com.peakdevcol.project.hotelmanagement.domain.model.PaymentReadError
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentTotals
import com.peakdevcol.project.hotelmanagement.domain.repository.PaymentTotalsRepository
import kotlin.time.Instant

/** Counts and sums the payments of [payments] like the server does: from included, until excluded. */
class FakePaymentTotalsRepository(private val payments: FakePaymentRepository) : PaymentTotalsRepository {
    var failure: PaymentReadError? = null

    override suspend fun totalsReceived(from: Instant, until: Instant): Result<PaymentTotals> {
        failure?.let { return Result.failure(it) }
        val received = payments.payments.filter { it.receivedAt >= from && it.receivedAt < until }
        return Result.success(PaymentTotals(count = received.size, amount = received.sumOf { it.amount }, tips = received.sumOf { it.tipAmount }))
    }

    override suspend fun countReceived(after: Instant?, before: Instant?): Result<Int> {
        failure?.let { return Result.failure(it) }
        return Result.success(payments.payments.count { (after == null || it.receivedAt > after) && (before == null || it.receivedAt < before) })
    }
}
