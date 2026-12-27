package com.peakdevcol.project.hotelmanagement.ui.inventory

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.Inventory
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.StockHistory
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovement
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovementEntry
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovementType
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewOrders
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.SheetPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.previewNow
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@PhonePreviews
@WidePreviews
@Composable
private fun InventoryPreview() = ScreenPreview {
    InventoryContent(
        state = InventoryState(isLoading = false, inventory = inventory, openProduct = OpenProduct("beer").takeIf { LocalWideWindow.current }),
        onIntent = {},
        productForm = { _, _ -> ProductFormContent(state = productFormState, onIntent = {}, onBack = {}) },
    )
}

@PhonePreviews
@Composable
private fun ProductFormPreview() = ScreenPreview {
    ProductFormContent(
        state = productFormState,
        onIntent = {},
        onBack = {},
        stockPanel = { ProductStockContent(state = stockState, onIntent = {}) },
    )
}

@ComponentPreviews
@Composable
private fun ProductStockPreview() = SheetPreview {
    ProductStockContent(state = stockState, onIntent = {})
}

@ComponentPreviews
@Composable
private fun StockEntryPreview() = SheetPreview {
    StockSheetFields(state = stockState.copy(sheet = StockSheet(StockSheetKind.Entry, quantityText = "24")), onIntent = {})
}

@ComponentPreviews
@Composable
private fun StockAdjustmentPreview() = SheetPreview {
    StockSheetFields(
        state = stockState.copy(sheet = StockSheet(StockSheetKind.Adjustment, quantityText = "20", fieldError = InventoryError.MissingStockReason)),
        onIntent = {},
    )
}

@PhonePreviews
@Composable
private fun CategoriesPreview() = ScreenPreview {
    CategoriesContent(state = CategoriesState(isLoading = false, categories = PreviewOrders.categories), onIntent = {}, onBack = {})
}

@PhonePreviews
@Composable
private fun TaxesPreview() = ScreenPreview {
    TaxesContent(state = TaxesState(isLoading = false, taxes = PreviewOrders.taxes), onIntent = {}, onBack = {})
}

private val beer = InventoryProduct("beer", PreviewOrders.beer.name, 7_000, "drinks", tracksStock = true, stockQuantity = 24, lowStockThreshold = 10)

private val inventory = Inventory(
    categories = PreviewOrders.categories,
    products = listOf(
        beer,
        InventoryProduct("lemonade", "Limonada de coco", 9_500, "drinks", tracksStock = true, stockQuantity = 3, lowStockThreshold = 10),
        InventoryProduct("burger", PreviewOrders.burger.name, 32_000, "kitchen", taxId = "consumption"),
        InventoryProduct("soup", "Sopa del día", 18_000, "kitchen", active = false),
    ),
    taxes = PreviewOrders.taxes,
)

private val productFormState = ProductFormState(
    isLoading = false,
    isNew = false,
    name = beer.name,
    priceText = "7000",
    categoryId = "drinks",
    taxId = "consumption",
    categories = PreviewOrders.categories,
    taxes = PreviewOrders.taxes,
    tracksStock = true,
    savedTracksStock = true,
    thresholdText = "10",
)

private val stockState = ProductStockState(
    product = beer,
    history = StockHistory(
        entries = listOf(
            StockMovementEntry(
                StockMovement("sale", beer.id, StockMovementType.SALE, -2, orderId = PreviewOrders.dinner.id, createdBy = PreviewPeople.waiter.id, createdAt = previewNow - 45.minutes),
                PreviewPeople.waiter.fullName,
            ),
            StockMovementEntry(StockMovement("entry", beer.id, StockMovementType.ENTRY, 24, createdBy = PreviewPeople.admin.id, createdAt = previewNow - 3.hours), PreviewPeople.admin.fullName),
        ),
        hasMore = false,
    ),
    isUpToDate = true,
)
