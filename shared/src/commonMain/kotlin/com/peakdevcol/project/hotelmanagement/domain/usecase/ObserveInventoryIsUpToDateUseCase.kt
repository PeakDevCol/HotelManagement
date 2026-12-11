package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Whether the inventory comes from the server. Without it, what needs connection, like counting
 * the stock (RF-INV-05), is turned off with a notice instead of failing after a wait.
 */
class ObserveInventoryIsUpToDateUseCase(
    private val productRepository: ProductRepository,
) {
    operator fun invoke(): Flow<Boolean> = productRepository.observeIsUpToDate().distinctUntilChanged()
}
