package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.StockHistory
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovement
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovementEntry
import com.peakdevcol.project.hotelmanagement.domain.model.namesById
import com.peakdevcol.project.hotelmanagement.domain.repository.EmployeeDirectoryRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.StockMovementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/**
 * RF-INV-09 with decision 6A of the reads plan: the last [STOCK_MOVEMENTS_PAGE] movements of a
 * product, live, the most recent first, with who made each one.
 */
class ObserveStockMovementsUseCase(
    private val stockMovementRepository: StockMovementRepository,
    private val employeeDirectoryRepository: EmployeeDirectoryRepository,
) {
    operator fun invoke(productId: String): Flow<StockHistory> =
        combine(
            stockMovementRepository.observeMovements(productId, STOCK_MOVEMENTS_PAGE + 1),
            employeeDirectoryRepository.observeDirectory(),
        ) { movements, employees -> movements.toHistory(employees.namesById()) }
}

/** Decision 6A of the reads plan: the [STOCK_MOVEMENTS_PAGE] movements before [before], read once. */
class LoadOlderStockMovementsUseCase(
    private val stockMovementRepository: StockMovementRepository,
    private val employeeDirectoryRepository: EmployeeDirectoryRepository,
) {
    suspend operator fun invoke(productId: String, before: StockMovement): Result<StockHistory> {
        val movements = stockMovementRepository.movementsBefore(productId, before, STOCK_MOVEMENTS_PAGE + 1)
            .getOrElse { return Result.failure(it) }
        val employees = employeeDirectoryRepository.observeDirectory().catch { emit(emptyList()) }.first()
        return Result.success(movements.toHistory(employees.namesById()))
    }
}

/** Decision 3A of 2026-12-11: the last 20 movements, and 20 more each time. */
const val STOCK_MOVEMENTS_PAGE = 20

// One more than shown tells whether there are older movements, without counting them.
private fun List<StockMovement>.toHistory(names: Map<String, String>) = StockHistory(
    entries = take(STOCK_MOVEMENTS_PAGE).map { StockMovementEntry(movement = it, employeeName = names[it.createdBy]) },
    hasMore = size > STOCK_MOVEMENTS_PAGE,
)
