package com.peakdevcol.project.hotelmanagement.domain.repository

import com.peakdevcol.project.hotelmanagement.domain.model.PaymentTotals
import kotlin.time.Instant

/**
 * RF-EMP-08: counts and sums of the payments computed by the server, which costs a read per thousand
 * payments instead of one per payment (V4 and V8). They need a connection. Both fail with a
 * [PaymentReadError][com.peakdevcol.project.hotelmanagement.domain.model.PaymentReadError].
 */
interface PaymentTotalsRepository {
    /** The payments received from [from], included, to [until], excluded. */
    suspend fun totalsReceived(from: Instant, until: Instant): Result<PaymentTotals>

    /**
     * How many payments were received after [after], excluded, or since the first one when it is
     * null, and before [before], excluded, or until now when it is null.
     */
    suspend fun countReceived(after: Instant?, before: Instant?): Result<Int>
}
