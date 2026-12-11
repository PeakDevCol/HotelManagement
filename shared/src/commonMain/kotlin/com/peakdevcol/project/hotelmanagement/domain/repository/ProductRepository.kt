package com.peakdevcol.project.hotelmanagement.domain.repository

import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    /** Emits every product of the inventory, active or not, and its changes, in no particular order. */
    fun observeProducts(): Flow<List<InventoryProduct>>

    /** RF-INV-10 with decision 8A of 2026-12-11: only the products that keep stock, and their changes. */
    fun observeTrackedProducts(): Flow<List<InventoryProduct>>

    /** Emits whether the products come from the server, rather than from what the device kept. */
    fun observeIsUpToDate(): Flow<Boolean>

    /**
     * Creates the product, or changes its data in the catalog and its minimum, also without
     * connection. It never changes the stock, so an old copy of the product cannot overwrite it,
     * and it can turn the stock control off but not on. Products are deactivated, never deleted.
     */
    suspend fun save(product: InventoryProduct): Result<Unit>

    /**
     * RF-INV-05: saves the product and turns its stock control on with [countedQuantity] units,
     * recording the initial count by [employeeId]. It needs connection.
     */
    suspend fun startTrackingStock(product: InventoryProduct, countedQuantity: Int, employeeId: String): Result<Unit>
}
