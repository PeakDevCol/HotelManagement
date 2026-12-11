package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.SectionAccess
import com.peakdevcol.project.hotelmanagement.domain.model.needingRestock
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ProductRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.UserRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * RF-INV-10: the active products at their minimum or below, the emptiest first, live. Only an
 * administrator sees them (decision 4); anyone else gets an empty list and listens to nothing (8A).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveLowStockUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val productRepository: ProductRepository,
) {
    operator fun invoke(): Flow<List<InventoryProduct>> {
        val userId = authRepository.currentUserId() ?: return flowOf(emptyList())
        return userRepository.observeUser(userId)
            .map { user -> user != null && user.active && SectionAccess.ADMINISTRATORS.allows(user) }
            .distinctUntilChanged()
            .flatMapLatest { isAdministrator ->
                if (isAdministrator) productRepository.observeTrackedProducts().map { it.needingRestock() } else flowOf(emptyList())
            }
            .distinctUntilChanged()
    }
}
