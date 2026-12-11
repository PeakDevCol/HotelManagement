package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.StockMovementRepository

/**
 * RF-INV-09: a physical count leaves the stock at what was counted. The difference is recorded with
 * its reason, also when it is zero, so the history shows that the product was counted (decision 4A).
 */
class AdjustStockByCountUseCase(
    private val authRepository: AuthRepository,
    private val stockMovementRepository: StockMovementRepository,
) {
    suspend operator fun invoke(productId: String, countedQuantity: Int?, reason: String): Result<Unit> {
        if (countedQuantity == null || countedQuantity < 0) return Result.failure(InventoryError.InvalidStockQuantity)
        val cleanReason = reason.trim()
        if (cleanReason.isEmpty()) return Result.failure(InventoryError.MissingStockReason)
        val employeeId = authRepository.currentUserId() ?: return Result.failure(InventoryError.NotAllowed)
        return stockMovementRepository.adjustByCount(productId, countedQuantity, cleanReason, employeeId)
    }
}
