package com.peakdevcol.project.hotelmanagement.ui.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.StockHistory
import com.peakdevcol.project.hotelmanagement.domain.usecase.AdjustStockByCountUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadOlderStockMovementsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveInventoryIsUpToDateUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveInventoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveStockMovementsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterStockEntryUseCase
import com.peakdevcol.project.hotelmanagement.ui.ScreenListeners
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StockSheetKind {
    /** "Registrar entrada": the units that came in, with an optional note. */
    Entry,

    /** "Ajustar por conteo": the units counted, with the reason of the difference. */
    Adjustment,
}

/** RF-INV-09: the entry or the adjustment being typed. It is saved on its own, apart from the form. */
data class StockSheet(
    val kind: StockSheetKind,
    val quantityText: String = "",
    val noteText: String = "",
    val fieldError: InventoryError? = null,
    val isSaving: Boolean = false,
) {
    val quantity: Int? get() = quantityText.toIntOrNull()

    /** What the stock would be after saving, to check it before saving. */
    fun stockAfter(stockBefore: Int): Int? {
        val typed = quantity ?: return null
        return when (kind) {
            StockSheetKind.Entry -> stockBefore + typed
            StockSheetKind.Adjustment -> typed
        }
    }
}

data class ProductStockState(
    /** Null until the inventory is read, or when the product no longer exists. */
    val product: InventoryProduct? = null,
    /** Null while the movements are read. */
    val history: StockHistory? = null,
    val historyFailed: Boolean = false,
    /** Decision 6A of the reads plan: an older page of the history being read once. */
    val isLoadingOlder: Boolean = false,
    val olderFailed: Boolean = false,
    /** RF-INV-09: entries and adjustments read the stock of the server, so they need connection. */
    val isUpToDate: Boolean = true,
    val sheet: StockSheet? = null,
) {
    val canChangeStock: Boolean get() = isUpToDate && product?.tracksStock == true

    val stockAfterSheet: Int?
        get() {
            val stock = product?.stockQuantity ?: return null
            return sheet?.stockAfter(stock)
        }

    val canSaveSheet: Boolean get() = sheet != null && !sheet.isSaving && canChangeStock
}

sealed interface ProductStockIntent {
    data object OpenEntry : ProductStockIntent
    data object OpenAdjustment : ProductStockIntent
    data class QuantityChange(val text: String) : ProductStockIntent
    data class NoteChange(val text: String) : ProductStockIntent
    data object DismissSheet : ProductStockIntent
    data object SaveSheet : ProductStockIntent
    data object ShowMoreMovements : ProductStockIntent
    data object RetryMovements : ProductStockIntent

    /** A sale opens the order it came from. */
    data class OpenOrder(val orderId: String) : ProductStockIntent
}

sealed interface ProductStockEffect {
    data class Saved(val kind: StockSheetKind) : ProductStockEffect
    data class SaveFailed(val error: InventoryError) : ProductStockEffect
    data class OpenOrder(val orderId: String) : ProductStockEffect
}

/** RF-INV-09: the stock of one product, its entries, its adjustments and its history. Only administrators. */
class ProductStockViewModel(
    private val productId: String,
    private val observeInventory: ObserveInventoryUseCase,
    private val observeMovements: ObserveStockMovementsUseCase,
    private val loadOlderMovements: LoadOlderStockMovementsUseCase,
    private val observeIsUpToDate: ObserveInventoryIsUpToDateUseCase,
    private val registerEntry: RegisterStockEntryUseCase,
    private val adjustByCount: AdjustStockByCountUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ProductStockState())
    val state: StateFlow<ProductStockState> = _state.asStateFlow()
    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)

    private val _effects = Channel<ProductStockEffect>(Channel.BUFFERED)
    val effects: Flow<ProductStockEffect> = _effects.receiveAsFlow()

    /** Once an older page is read, it says whether there are more, not the live page. */
    private var hasReadOlderPages = false

    init {
        listeners.listen("inventory") {
            observeInventory()
                .catch { }
                .collect { inventory -> _state.update { it.copy(product = inventory.products.firstOrNull { product -> product.id == productId }) } }
        }
        listeners.listen("isUpToDate") {
            observeIsUpToDate()
                .catch { emit(false) }
                .collect { upToDate -> _state.update { it.copy(isUpToDate = upToDate) } }
        }
        listenToMovements()
    }

    fun onIntent(intent: ProductStockIntent) {
        when (intent) {
            ProductStockIntent.OpenEntry -> openSheet(StockSheetKind.Entry)
            ProductStockIntent.OpenAdjustment -> openSheet(StockSheetKind.Adjustment)
            is ProductStockIntent.QuantityChange -> editSheet { it.copy(quantityText = intent.text.wholeUnits()) }
            is ProductStockIntent.NoteChange -> editSheet { it.copy(noteText = intent.text.take(MAX_NOTE_LENGTH)) }
            ProductStockIntent.DismissSheet -> _state.update { if (it.sheet?.isSaving == true) it else it.copy(sheet = null) }
            ProductStockIntent.SaveSheet -> saveSheet()
            ProductStockIntent.ShowMoreMovements -> showOlderMovements()
            ProductStockIntent.RetryMovements -> listenToMovements()
            is ProductStockIntent.OpenOrder -> _effects.trySend(ProductStockEffect.OpenOrder(intent.orderId))
        }
    }

    private fun openSheet(kind: StockSheetKind) {
        if (_state.value.canChangeStock) _state.update { it.copy(sheet = StockSheet(kind)) }
    }

    private fun editSheet(change: (StockSheet) -> StockSheet) =
        _state.update { state -> state.copy(sheet = state.sheet?.let { change(it).copy(fieldError = null) }) }

    // Decision 6A of the reads plan: only the first page is live; the movements already shown stay.
    private fun listenToMovements() {
        _state.update { it.copy(historyFailed = false) }
        listeners.listen("movements") {
            observeMovements(productId)
                .catch { _state.update { it.copy(historyFailed = true) } }
                .collect { live ->
                    _state.update { state ->
                        val shown = state.history
                        val history = shown?.including(live.entries, hasMore = if (hasReadOlderPages) shown.hasMore else live.hasMore) ?: live
                        state.copy(history = history, historyFailed = false)
                    }
                }
        }
    }

    private fun showOlderMovements() {
        val state = _state.value
        val history = state.history ?: return
        val oldest = history.entries.lastOrNull()?.movement ?: return
        if (state.isLoadingOlder || !history.hasMore) return
        _state.update { it.copy(isLoadingOlder = true, olderFailed = false) }
        viewModelScope.launch {
            loadOlderMovements(productId, before = oldest).fold(
                onSuccess = { page ->
                    hasReadOlderPages = true
                    _state.update { it.copy(history = it.history?.including(page.entries, page.hasMore) ?: page, isLoadingOlder = false) }
                },
                onFailure = { _state.update { it.copy(isLoadingOlder = false, olderFailed = true) } },
            )
        }
    }

    private fun saveSheet() {
        val state = _state.value
        val sheet = state.sheet ?: return
        if (!state.canSaveSheet) return
        _state.update { it.copy(sheet = sheet.copy(isSaving = true, fieldError = null)) }
        viewModelScope.launch {
            val result = when (sheet.kind) {
                StockSheetKind.Entry -> registerEntry(productId, sheet.quantity, sheet.noteText)
                StockSheetKind.Adjustment -> adjustByCount(productId, sheet.quantity, sheet.noteText)
            }
            val error = result.exceptionOrNull()?.let { it as? InventoryError ?: InventoryError.Unknown }
            when {
                error == null -> {
                    _state.update { it.copy(sheet = null) }
                    _effects.send(ProductStockEffect.Saved(sheet.kind))
                }
                error in SHEET_ERRORS -> _state.update { it.copy(sheet = it.sheet?.copy(isSaving = false, fieldError = error)) }
                else -> {
                    _state.update { it.copy(sheet = it.sheet?.copy(isSaving = false)) }
                    _effects.send(ProductStockEffect.SaveFailed(error))
                }
            }
        }
    }

    private companion object {
        const val MAX_NOTE_LENGTH = 200
        val SHEET_ERRORS = setOf(InventoryError.InvalidStockQuantity, InventoryError.MissingStockReason)
    }
}
