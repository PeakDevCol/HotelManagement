package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toTimestamp
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentReadError
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentTotals
import com.peakdevcol.project.hotelmanagement.domain.repository.PaymentTotalsRepository
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.FirestoreExceptionCode
import dev.gitlive.firebase.firestore.Query
import dev.gitlive.firebase.firestore.code
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * RF-EMP-08 with V8: `count()` and `sum()` run on the server and cost one read per thousand payments
 * they cover (V4). The sums need the composite indexes of `Payments` in `firestore.indexes.json`,
 * `receivedAt` with `amount` and with `tipAmount`; without them the server answers FAILED_PRECONDITION.
 */
internal class FirestorePaymentTotalsRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = 20.seconds,
) : PaymentTotalsRepository {

    override suspend fun totalsReceived(from: Instant, until: Instant): Result<PaymentTotals> = onServer {
        val query = payments.where {
            all(RECEIVED_AT_FIELD greaterThanOrEqualTo from.toTimestamp(), RECEIVED_AT_FIELD lessThan until.toTimestamp())
        }
        // Money is in whole pesos, far below where a Double stops being exact.
        PaymentTotals(
            count = query.count().toInt(),
            amount = query.sum(AMOUNT_FIELD).roundToLong(),
            tips = query.sum(TIP_FIELD).roundToLong(),
        )
    }

    override suspend fun countReceived(after: Instant?, before: Instant?): Result<Int> = onServer {
        val query: Query = when {
            after != null && before != null -> payments.where {
                all(RECEIVED_AT_FIELD greaterThan after.toTimestamp(), RECEIVED_AT_FIELD lessThan before.toTimestamp())
            }
            after != null -> payments.where { RECEIVED_AT_FIELD greaterThan after.toTimestamp() }
            before != null -> payments.where { RECEIVED_AT_FIELD lessThan before.toTimestamp() }
            else -> payments
        }
        query.count().toInt()
    }

    private val payments get() = firestore.value.collection(FirestorePaths.PAYMENTS)

    private suspend fun <T> onServer(read: suspend () -> T): Result<T> = try {
        withTimeoutOrNull(serverWait) { read() }
            ?.let { Result.success(it) }
            ?: Result.failure(PaymentReadError.NoConnection)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.toPaymentReadError())
    }

    private fun Exception.toPaymentReadError(): PaymentReadError = when ((this as? FirebaseFirestoreException)?.code) {
        FirestoreExceptionCode.UNAVAILABLE, FirestoreExceptionCode.DEADLINE_EXCEEDED -> PaymentReadError.NoConnection
        FirestoreExceptionCode.PERMISSION_DENIED -> PaymentReadError.NotAllowed
        else -> PaymentReadError.Unknown
    }

    private companion object {
        const val RECEIVED_AT_FIELD = "receivedAt"
        const val AMOUNT_FIELD = "amount"
        const val TIP_FIELD = "tipAmount"
    }
}
