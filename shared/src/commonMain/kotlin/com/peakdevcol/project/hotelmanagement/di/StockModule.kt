package com.peakdevcol.project.hotelmanagement.di

import com.peakdevcol.project.hotelmanagement.data.firebase.FirestoreStockMovementRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.StockMovementRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.AdjustStockByCountUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadOlderStockMovementsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveLowStockUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveStockMovementsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterStockEntryUseCase
import com.peakdevcol.project.hotelmanagement.ui.inventory.ProductStockViewModel
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** RF-INV-09 and RF-INV-10: the entries, the adjustments, the history and the low stock. */
internal val stockModule = module {
    single<StockMovementRepository> { FirestoreStockMovementRepository(firestore = lazy { Firebase.firestore }) }
    factoryOf(::RegisterStockEntryUseCase)
    factoryOf(::AdjustStockByCountUseCase)
    factoryOf(::ObserveStockMovementsUseCase)
    factoryOf(::LoadOlderStockMovementsUseCase)
    factoryOf(::ObserveLowStockUseCase)
    viewModel { parameters ->
        ProductStockViewModel(
            productId = parameters.get(),
            observeInventory = get(),
            observeMovements = get(),
            loadOlderMovements = get(),
            observeIsUpToDate = get(),
            registerEntry = get(),
            adjustByCount = get(),
        )
    }
}
