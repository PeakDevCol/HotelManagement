package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.repository.EmployeeDirectoryRepository
import com.peakdevcol.project.hotelmanagement.domain.model.StockHistory
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovementEntry
import com.peakdevcol.project.hotelmanagement.domain.repository.StockMovementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** RF-INV-09: the last [limit] movements of a product, the most recent first, with who made each one. */
class ObserveStockMovementsUseCase(
    private val stockMovementRepository: StockMovementRepository,
    private val employeeDirectoryRepository: EmployeeDirectoryRepository,
) {
    // One more than shown tells whether there are older movements, without counting them.
    operator fun invoke(productId: String, limit: Int): Flow<StockHistory> =
        combine(stockMovementRepository.observeMovements(productId, limit + 1), employeeDirectoryRepository.observeDirectory()) { movements, employees ->
            val names = employees.associate { it.id to it.fullName }
            StockHistory(
                entries = movements.take(limit).map { StockMovementEntry(movement = it, employeeName = names[it.createdBy]) },
                hasMore = movements.size > limit,
            )
        }
}
