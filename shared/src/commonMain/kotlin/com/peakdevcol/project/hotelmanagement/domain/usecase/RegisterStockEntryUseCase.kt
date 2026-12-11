package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.StockMovementRepository

/** RF-INV-09: goods that came in raise the stock. Only an administrator registers them. */
class RegisterStockEntryUseCase(
    private val authRepository: AuthRepository,
    private val stockMovementRepository: StockMovementRepository,
) {
    suspend operator fun invoke(productId: String, quantity: Int?, note: String = ""): Result<Unit> {
        if (quantity == null || quantity <= 0) return Result.failure(InventoryError.InvalidStockQuantity)
        val employeeId = authRepository.currentUserId() ?: return Result.failure(InventoryError.NotAllowed)
        return stockMovementRepository.registerEntry(productId, quantity, note.trim().ifEmpty { null }, employeeId)
    }
}
