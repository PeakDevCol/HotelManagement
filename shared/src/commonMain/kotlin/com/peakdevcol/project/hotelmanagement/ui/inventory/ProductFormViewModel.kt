package com.peakdevcol.project.hotelmanagement.ui.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.Category
import com.peakdevcol.project.hotelmanagement.domain.model.Inventory
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.Tax
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveInventoryIsUpToDateUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveInventoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveProductUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.StockControl
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductFormState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    val notFound: Boolean = false,
    val name: String = "",
    /** Pesos without decimals, as the administrator types them. */
    val priceText: String = "",
    val categoryId: String? = null,
    val active: Boolean = true,
    /** RF-INV-07: the tax the price includes, or null for none. */
    val taxId: String? = null,
    val categories: List<Category> = emptyList(),
    val taxes: List<Tax> = emptyList(),
    /** RF-INV-05: "Controlar existencias", as the switch is now and as the product was saved. */
    val tracksStock: Boolean = false,
    val savedTracksStock: Boolean = false,
    /** The stock registered for a product that already keeps one. */
    val stockQuantity: Int = 0,
    /** The units there are now, asked only when the control is turned on. */
    val countText: String = "",
    /** RF-INV-10: the optional minimum. */
    val thresholdText: String = "",
    /** Whether the inventory comes from the server: a count needs connection (decision 2A of 2026-12-11). */
    val isUpToDate: Boolean = true,
    /** The field the last attempt to save found wrong. */
    val fieldError: InventoryError? = null,
    val isSaving: Boolean = false,
) {
    /** Turning the control on asks for a count, which is saved with connection only. */
    val startsTrackingStock: Boolean get() = tracksStock && !savedTracksStock

    /** Without connection the control can be turned off, but not on. */
    val canChangeStockControl: Boolean get() = tracksStock || savedTracksStock || isUpToDate
    val showsNoConnectionForStock: Boolean get() = !isUpToDate && !savedTracksStock
    val canSave: Boolean get() = !isLoading && !notFound && !isSaving && (!startsTrackingStock || isUpToDate)
}

sealed interface ProductFormIntent {
    data class NameChange(val name: String) : ProductFormIntent
    data class PriceChange(val priceText: String) : ProductFormIntent
    data class CategorySelect(val categoryId: String) : ProductFormIntent

    /** A null id leaves the product without tax. */
    data class TaxSelect(val taxId: String?) : ProductFormIntent
    data class ActiveChange(val active: Boolean) : ProductFormIntent
    data class StockControlChange(val tracksStock: Boolean) : ProductFormIntent
    data class CountChange(val countText: String) : ProductFormIntent
    data class ThresholdChange(val thresholdText: String) : ProductFormIntent
    data object Save : ProductFormIntent
}

sealed interface ProductFormEffect {
    data object Saved : ProductFormEffect
    data class SaveFailed(val error: InventoryError) : ProductFormEffect
}

class ProductFormViewModel(
    private val productId: String?,
    private val observeInventory: ObserveInventoryUseCase,
    private val saveProduct: SaveProductUseCase,
    private val observeIsUpToDate: ObserveInventoryIsUpToDateUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ProductFormState(isNew = productId == null))
    val state: StateFlow<ProductFormState> = _state.asStateFlow()

    private val _effects = Channel<ProductFormEffect>(Channel.BUFFERED)
    val effects: Flow<ProductFormEffect> = _effects.receiveAsFlow()

    init {
        loadForm()
        viewModelScope.launch {
            observeIsUpToDate()
                .catch { emit(false) }
                .collect { upToDate -> _state.update { it.copy(isUpToDate = upToDate) } }
        }
    }

    fun onIntent(intent: ProductFormIntent) {
        when (intent) {
            is ProductFormIntent.NameChange -> edit { it.copy(name = intent.name.take(MAX_NAME_LENGTH)) }
            is ProductFormIntent.PriceChange ->
                edit { it.copy(priceText = intent.priceText.filter(Char::isDigit).take(MAX_PRICE_DIGITS)) }
            is ProductFormIntent.CategorySelect -> edit { it.copy(categoryId = intent.categoryId) }
            is ProductFormIntent.TaxSelect -> edit { it.copy(taxId = intent.taxId) }
            is ProductFormIntent.ActiveChange -> edit { it.copy(active = intent.active) }
            is ProductFormIntent.StockControlChange -> if (_state.value.canChangeStockControl) edit { it.copy(tracksStock = intent.tracksStock) }
            is ProductFormIntent.CountChange -> edit { it.copy(countText = intent.countText.wholeUnits()) }
            is ProductFormIntent.ThresholdChange -> edit { it.copy(thresholdText = intent.thresholdText.wholeUnits()) }
            ProductFormIntent.Save -> save()
        }
    }

    // The form is filled once: later changes from the server must not overwrite what is being typed.
    private fun loadForm() {
        viewModelScope.launch {
            val inventory = runCatching { observeInventory().first() }.getOrElse {
                _state.update { it.copy(isLoading = false, notFound = true) }
                return@launch
            }
            val product = inventory.products.firstOrNull { it.id == productId }
            _state.update { state ->
                when {
                    productId == null ->
                        state.copy(isLoading = false, categories = inventory.categories, taxes = inventory.selectableTaxes(null))
                    product == null -> state.copy(isLoading = false, notFound = true)
                    else -> state.copy(
                        isLoading = false,
                        name = product.name,
                        priceText = product.unitPrice.toString(),
                        categoryId = product.categoryId.takeIf { id -> inventory.categories.any { it.id == id } },
                        active = product.active,
                        taxId = product.taxId.takeIf { id -> inventory.taxes.any { it.id == id } },
                        categories = inventory.categories,
                        taxes = inventory.selectableTaxes(product.taxId),
                        tracksStock = product.tracksStock,
                        savedTracksStock = product.tracksStock,
                        stockQuantity = product.stockQuantity,
                        thresholdText = product.lowStockThreshold?.toString().orEmpty(),
                    )
                }
            }
        }
    }

    // An inactive tax is offered only to the product that already has it, so it can be seen and removed.
    private fun Inventory.selectableTaxes(currentTaxId: String?): List<Tax> =
        taxes.filter { it.active || it.id == currentTaxId }

    // RF-INV-05: whole units, never fractions (decision 7 of 2026-12-11).
    private fun String.wholeUnits(): String = filter(Char::isDigit).take(MAX_UNITS_DIGITS)

    private fun edit(change: (ProductFormState) -> ProductFormState) =
        _state.update { change(it).copy(fieldError = null) }

    private fun save() {
        val form = _state.value
        if (!form.canSave) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = saveProduct(
                productId = productId,
                name = form.name,
                unitPrice = form.priceText.toLongOrNull(),
                categoryId = form.categoryId,
                taxId = form.taxId,
                active = form.active,
                stockControl = StockControl(
                    tracksStock = form.tracksStock,
                    countedQuantity = form.countText.toIntOrNull(),
                    lowStockThreshold = form.thresholdText.toIntOrNull(),
                ),
            )
            val error = result.exceptionOrNull()?.let { it as? InventoryError ?: InventoryError.Unknown }
            _state.update { it.copy(isSaving = false, fieldError = error.takeIf { it in FIELD_ERRORS }) }
            when (error) {
                null -> _effects.send(ProductFormEffect.Saved)
                in FIELD_ERRORS -> Unit
                else -> _effects.send(ProductFormEffect.SaveFailed(error))
            }
        }
    }

    private companion object {
        const val MAX_NAME_LENGTH = 60
        const val MAX_PRICE_DIGITS = 9
        const val MAX_UNITS_DIGITS = 6
        val FIELD_ERRORS = setOf(
            InventoryError.BlankName,
            InventoryError.InvalidPrice,
            InventoryError.MissingCategory,
            InventoryError.MissingStockCount,
            InventoryError.InvalidStockQuantity,
        )
    }
}
