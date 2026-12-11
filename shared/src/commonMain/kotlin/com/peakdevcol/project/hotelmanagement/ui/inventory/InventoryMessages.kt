package com.peakdevcol.project.hotelmanagement.ui.inventory

import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.Tax
import com.peakdevcol.project.hotelmanagement.domain.model.formatTaxRate
import com.peakdevcol.project.hotelmanagement.domain.model.formatThousands
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.inventory_error_blank_name
import com.peakdevcol.project.hotelmanagement.resources.inventory_error_category_in_use
import com.peakdevcol.project.hotelmanagement.resources.inventory_error_duplicate_category
import com.peakdevcol.project.hotelmanagement.resources.inventory_error_missing_category
import com.peakdevcol.project.hotelmanagement.resources.inventory_error_missing_stock_count
import com.peakdevcol.project.hotelmanagement.resources.inventory_error_no_connection
import com.peakdevcol.project.hotelmanagement.resources.inventory_error_not_allowed
import com.peakdevcol.project.hotelmanagement.resources.inventory_error_not_found
import com.peakdevcol.project.hotelmanagement.resources.inventory_error_price
import com.peakdevcol.project.hotelmanagement.resources.inventory_error_stock_quantity
import com.peakdevcol.project.hotelmanagement.resources.inventory_error_tax_rate
import com.peakdevcol.project.hotelmanagement.resources.inventory_error_unknown
import com.peakdevcol.project.hotelmanagement.resources.inventory_tax_inactive_label
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_units
import com.peakdevcol.project.hotelmanagement.resources.inventory_tax_label
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StockLevel
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.peakdevcol.project.hotelmanagement.resources.inventory_error_missing_stock_reason
import com.peakdevcol.project.hotelmanagement.resources.inventory_error_not_tracking_stock

fun InventoryError.message(): StringResource = when (this) {
    InventoryError.BlankName -> Res.string.inventory_error_blank_name
    InventoryError.InvalidPrice -> Res.string.inventory_error_price
    InventoryError.MissingCategory -> Res.string.inventory_error_missing_category
    InventoryError.DuplicateCategory -> Res.string.inventory_error_duplicate_category
    InventoryError.InvalidTaxRate -> Res.string.inventory_error_tax_rate
    InventoryError.CategoryInUse -> Res.string.inventory_error_category_in_use
    InventoryError.NotFound -> Res.string.inventory_error_not_found
    InventoryError.NotAllowed -> Res.string.inventory_error_not_allowed
    InventoryError.MissingStockCount -> Res.string.inventory_error_missing_stock_count
    InventoryError.InvalidStockQuantity -> Res.string.inventory_error_stock_quantity
    InventoryError.MissingStockReason -> Res.string.inventory_error_missing_stock_reason
    InventoryError.NotTrackingStock -> Res.string.inventory_error_not_tracking_stock
    InventoryError.NoConnection -> Res.string.inventory_error_no_connection
    InventoryError.Unknown -> Res.string.inventory_error_unknown
}

/** RF-INV-05 and RF-INV-10: red at zero or less, and marked at the minimum while it can be sold (decision 6A). */
fun InventoryProduct.stockLevel(): StockLevel = when {
    isOutOfStock -> StockLevel.Out
    needsRestock -> StockLevel.Low
    else -> StockLevel.Normal
}

/** The stock as the inventory shows it: `47 und.`. */
@Composable
fun InventoryProduct.stockText(): String = stringResource(Res.string.inventory_stock_units, formatThousands(stockQuantity.toLong()))

/** A tax as the lists show it: `IVA (19 %)`. */
@Composable
fun Tax.label(): String {
    val format = if (active) Res.string.inventory_tax_label else Res.string.inventory_tax_inactive_label
    return stringResource(format, name, formatTaxRate(rate))
}

/** Units with their sign, as the history shows them: `+50`, `−3`, `0`. */
fun formatSignedUnits(quantity: Int): String = when {
    quantity > 0 -> "+${formatThousands(quantity.toLong())}"
    quantity < 0 -> "\u2212${formatThousands(-quantity.toLong())}"
    else -> "0"
}
