package com.peakdevcol.project.hotelmanagement.domain.repository

import com.peakdevcol.project.hotelmanagement.domain.model.Inventory
import kotlinx.coroutines.flow.Flow

/**
 * RNF-12 with decisions 1A and 2A of the reads plan: the products, categories and taxes for taking
 * orders and pricing rooms. They are read again from the server only after an administrator
 * changes one of them; otherwise they come from what the device already kept.
 */
interface CatalogRepository {
    /**
     * Emits every product, active or not, every category and every tax, and again after each change
     * of an administrator. The stock of the products may be old: a sale does not change the catalog,
     * so the live stock comes from [ProductRepository.observeTrackedProducts].
     */
    fun observeCatalog(): Flow<Inventory>
}
