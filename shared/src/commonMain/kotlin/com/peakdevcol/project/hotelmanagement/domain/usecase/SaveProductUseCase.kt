package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.newId
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ProductRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/** RF-INV-05: whether a product keeps a stock, as the form of the product asks for it. */
data class StockControl(
    val tracksStock: Boolean = false,
    /** The units there are now. Only asked when the control is turned on. */
    val countedQuantity: Int? = null,
    val lowStockThreshold: Int? = null,
)

/**
 * RF-INV-02, RF-INV-03 and RF-INV-05: creates or edits a product of the inventory, also to
 * deactivate it or to turn its stock control on or off. Orders keep the name and the price they
 * copied, so editing a product never changes them. The stock itself only changes with a count,
 * which needs connection; everything else is saved also without it (decision 2A of 2026-12-11).
 */
class SaveProductUseCase(
    private val productRepository: ProductRepository,
    private val authRepository: AuthRepository,
) {
    /** A null [productId] creates the product. */
    suspend operator fun invoke(
        productId: String?,
        name: String,
        unitPrice: Long?,
        categoryId: String?,
        taxId: String? = null,
        active: Boolean = true,
        stockControl: StockControl = StockControl(),
    ): Result<Unit> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return Result.failure(InventoryError.BlankName)
        if (unitPrice == null || unitPrice <= 0) return Result.failure(InventoryError.InvalidPrice)
        if (categoryId.isNullOrEmpty()) return Result.failure(InventoryError.MissingCategory)
        val threshold = stockControl.lowStockThreshold
        if (threshold != null && threshold < 0) return Result.failure(InventoryError.InvalidStockQuantity)

        val saved = productId?.let { id -> savedProduct(id) ?: return Result.failure(InventoryError.NotFound) }
        val product = InventoryProduct(
            id = productId ?: newId(),
            name = cleanName,
            unitPrice = unitPrice,
            categoryId = categoryId,
            taxId = taxId,
            active = active,
            tracksStock = stockControl.tracksStock,
            stockQuantity = saved?.stockQuantity ?: 0,
            lowStockThreshold = threshold,
        )
        if (!product.tracksStock || saved?.tracksStock == true) return productRepository.save(product)
        return startTracking(product, stockControl.countedQuantity)
    }

    private suspend fun savedProduct(productId: String): InventoryProduct? = try {
        productRepository.observeProducts().first().firstOrNull { it.id == productId }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    // RF-INV-05: the units there are now become the stock and the initial count of its history.
    private suspend fun startTracking(product: InventoryProduct, countedQuantity: Int?): Result<Unit> {
        if (countedQuantity == null) return Result.failure(InventoryError.MissingStockCount)
        if (countedQuantity < 0) return Result.failure(InventoryError.InvalidStockQuantity)
        val employeeId = authRepository.currentUserId() ?: return Result.failure(InventoryError.NotAllowed)
        return productRepository.startTrackingStock(product.copy(stockQuantity = countedQuantity), countedQuantity, employeeId)
    }
}
