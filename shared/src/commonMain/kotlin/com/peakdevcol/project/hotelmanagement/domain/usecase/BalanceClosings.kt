package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.CashClosing
import com.peakdevcol.project.hotelmanagement.domain.repository.CashClosingRepository
import kotlin.time.Instant

private const val LATEST_CLOSINGS = 10

/**
 * RF-BAL-06: the closings saved from [from] to [until], the end of the period. Once it has ended at
 * [now], also the latest ones, since a late "Cierre del día" may cover its last days. They are a
 * handful, because the newest daily closing covers every payment before it (RNF-12).
 */
internal suspend fun CashClosingRepository.closingsOfPeriod(from: Instant, until: Instant, now: Instant): Result<List<CashClosing>> {
    val duringThePeriod = closingsCreated(from, until).getOrElse { return Result.failure(it) }
    if (now < until) return Result.success(duringThePeriod)
    return recentClosings(LATEST_CLOSINGS).map { latest -> (duringThePeriod + latest).distinctBy { it.number } }
}
