package com.peakdevcol.project.hotelmanagement.ui.inventory

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovementEntry
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovementType
import com.peakdevcol.project.hotelmanagement.domain.model.formatBogotaDateTime
import com.peakdevcol.project.hotelmanagement.domain.model.formatThousands
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonSize
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListDivider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIcon
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StockBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StockLevel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskSheet
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.textColor
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.LocalAppMessages
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.inventory_error_entry_quantity
import com.peakdevcol.project.hotelmanagement.resources.inventory_movement_adjustment
import com.peakdevcol.project.hotelmanagement.resources.inventory_movement_entry
import com.peakdevcol.project.hotelmanagement.resources.inventory_movement_initial_count
import com.peakdevcol.project.hotelmanagement.resources.inventory_movement_open_order
import com.peakdevcol.project.hotelmanagement.resources.inventory_movement_sale
import com.peakdevcol.project.hotelmanagement.resources.inventory_movement_saving
import com.peakdevcol.project.hotelmanagement.resources.inventory_movement_unknown_employee
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_adjust
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_after
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_count_quantity
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_count_reason
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_count_reason_hint
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_count_saved
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_difference
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_entry_note
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_entry_note_hint
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_entry_quantity
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_entry_saved
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_minimum
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_more_movements
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_movements
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_movements_error
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_no_minimum
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_no_movements
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_now
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_offline
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_register_entry
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_save_count
import com.peakdevcol.project.hotelmanagement.resources.inventory_stock_title
import com.peakdevcol.project.hotelmanagement.resources.retry

/** RF-INV-09 with decision 3A of 2026-12-11: the stock block at the top of a product that keeps stock. */
@Composable
fun ProductStockPanel(
    productId: String,
    onOpenOrder: (orderId: String) -> Unit,
    viewModel: ProductStockViewModel = koinViewModel(key = "stock-$productId") { parametersOf(productId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val messages = LocalAppMessages.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ProductStockEffect.Saved -> messages.show(getString(effect.kind.savedMessage()))
                is ProductStockEffect.SaveFailed -> messages.show(getString(effect.error.message()))
                is ProductStockEffect.OpenOrder -> onOpenOrder(effect.orderId)
            }
        }
    }

    ProductStockContent(state = state, onIntent = viewModel::onIntent)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductStockContent(state: ProductStockState, onIntent: (ProductStockIntent) -> Unit) {
    val product = state.product?.takeIf { it.tracksStock } ?: return
    SectionCard(title = stringResource(Res.string.inventory_stock_title)) {
        StockFigure(product)
        if (!state.isUpToDate) {
            Banner(tone = BannerTone.Warning, message = stringResource(Res.string.inventory_stock_offline))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            MajesticButton(
                text = stringResource(Res.string.inventory_stock_register_entry),
                onClick = { onIntent(ProductStockIntent.OpenEntry) },
                style = ButtonStyle.Tonal,
                icon = MajesticIcons.add,
                enabled = state.canChangeStock,
            )
            MajesticButton(
                text = stringResource(Res.string.inventory_stock_adjust),
                onClick = { onIntent(ProductStockIntent.OpenAdjustment) },
                style = ButtonStyle.Outline,
                icon = MajesticIcons.editNote,
                enabled = state.canChangeStock,
            )
        }
        Movements(state = state, onIntent = onIntent)
    }
    state.sheet?.let { sheet -> StockSheetContent(state = state, sheet = sheet, product = product, onIntent = onIntent) }
}

// The minimum goes below the figure when both do not fit, so the figure is never shortened.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StockFigure(product: InventoryProduct) {
    val level = product.stockLevel()
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
        verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = product.stockText(),
            style = MajesticTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            color = if (level == StockLevel.Normal) MajesticTheme.colors.ink else level.textColor(),
            maxLines = 1,
        )
        val threshold = product.lowStockThreshold
        StockBadge(
            text = if (threshold == null) stringResource(Res.string.inventory_stock_no_minimum)
            else stringResource(Res.string.inventory_stock_minimum, formatThousands(threshold.toLong())),
            level = if (level == StockLevel.Low) StockLevel.Low else StockLevel.Normal,
        )
    }
}

@Composable
private fun Movements(state: ProductStockState, onIntent: (ProductStockIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        SectionLabel(text = stringResource(Res.string.inventory_stock_movements))
        val history = state.history
        when {
            history == null && state.historyFailed -> Banner(
                tone = BannerTone.Danger,
                message = stringResource(Res.string.inventory_stock_movements_error),
                actionText = stringResource(Res.string.retry),
                onAction = { onIntent(ProductStockIntent.RetryMovements) },
            )
            history == null -> MajesticLoading()
            history.entries.isEmpty() -> Text(
                text = stringResource(Res.string.inventory_stock_no_movements),
                style = MajesticTheme.typography.body,
                color = MajesticTheme.colors.inkMuted,
            )
            else -> {
                ListGroup {
                    history.entries.forEachIndexed { index, entry ->
                        if (index > 0) ListDivider()
                        MovementRow(entry = entry, onIntent = onIntent)
                    }
                }
                if (state.olderFailed) {
                    Banner(
                        tone = BannerTone.Danger,
                        message = stringResource(Res.string.inventory_stock_movements_error),
                        actionText = stringResource(Res.string.retry),
                        onAction = { onIntent(ProductStockIntent.ShowMoreMovements) },
                    )
                } else if (history.hasMore) {
                    MajesticButton(
                        text = stringResource(Res.string.inventory_stock_more_movements),
                        onClick = { onIntent(ProductStockIntent.ShowMoreMovements) },
                        style = ButtonStyle.Text,
                        loading = state.isLoadingOlder,
                        enabled = !state.isLoadingOlder,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** Date, type, units with their sign, who, and the order or the note (RF-INV-09). A sale opens its order. */
@Composable
private fun MovementRow(entry: StockMovementEntry, onIntent: (ProductStockIntent) -> Unit) {
    val movement = entry.movement
    val colors = MajesticTheme.colors
    val orderId = movement.orderId
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (orderId != null) Modifier.clickable { onIntent(ProductStockIntent.OpenOrder(orderId)) } else Modifier)
            .padding(horizontal = MajesticSpacing.space4, vertical = MajesticSpacing.space3),
        horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MajesticIcon(icon = movement.type.icon(), contentDescription = null, tint = colors.inkMuted)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(movement.type.label()),
                style = MajesticTheme.typography.bodyLarge.copy(fontWeight = MajesticTheme.typography.caption.fontWeight),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val moment = movement.createdAt?.let(::formatBogotaDateTime) ?: stringResource(Res.string.inventory_movement_saving)
            val employee = entry.employeeName ?: stringResource(Res.string.inventory_movement_unknown_employee)
            Text(text = "$moment · $employee", style = MajesticTheme.typography.body, color = colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val detail = if (orderId != null) stringResource(Res.string.inventory_movement_open_order) else movement.note
            if (detail != null) {
                Text(
                    text = detail,
                    style = MajesticTheme.typography.body,
                    color = if (orderId != null) colors.primary else colors.inkMuted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = formatSignedUnits(movement.quantity),
            style = MajesticTheme.typography.label.copy(fontSize = MajesticTheme.typography.bodyLarge.fontSize, fontFeatureSettings = "tnum"),
            color = if (movement.quantity < 0) colors.danger else colors.ink,
            maxLines = 1,
        )
    }
}

/** RF-INV-09: each sheet saves on its own, apart from the button "Guardar" of the form (decision 3A). */
@Composable
private fun StockSheetContent(state: ProductStockState, sheet: StockSheet, product: InventoryProduct, onIntent: (ProductStockIntent) -> Unit) {
    val entry = sheet.kind == StockSheetKind.Entry
    TaskSheet(
        title = stringResource(if (entry) Res.string.inventory_stock_register_entry else Res.string.inventory_stock_adjust),
        subtitle = product.name,
        onDismiss = { onIntent(ProductStockIntent.DismissSheet) },
        asDialog = LocalWideWindow.current,
    ) {
        StockSheetFields(state = state, onIntent = onIntent)
    }
}

/** What the open sheet asks, apart from the sheet itself, so the layout tests can draw it. */
@Composable
internal fun StockSheetFields(state: ProductStockState, onIntent: (ProductStockIntent) -> Unit) {
    val sheet = state.sheet ?: return
    val product = state.product ?: return
    val entry = sheet.kind == StockSheetKind.Entry
    Text(
        text = stringResource(Res.string.inventory_stock_now, formatThousands(product.stockQuantity.toLong())),
        style = MajesticTheme.typography.body,
        color = if (product.isOutOfStock) MajesticTheme.colors.danger else MajesticTheme.colors.inkMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    UnitsField(
        value = sheet.quantityText,
        onValueChange = { onIntent(ProductStockIntent.QuantityChange(it)) },
        label = stringResource(if (entry) Res.string.inventory_stock_entry_quantity else Res.string.inventory_stock_count_quantity),
        error = sheet.fieldError.takeIf { it == InventoryError.InvalidStockQuantity }?.let {
            stringResource(if (entry) Res.string.inventory_error_entry_quantity else it.message())
        },
    )
    MajesticTextField(
        value = sheet.noteText,
        onValueChange = { onIntent(ProductStockIntent.NoteChange(it)) },
        label = stringResource(if (entry) Res.string.inventory_stock_entry_note else Res.string.inventory_stock_count_reason),
        help = stringResource(if (entry) Res.string.inventory_stock_entry_note_hint else Res.string.inventory_stock_count_reason_hint),
        error = sheet.fieldError.takeIf { it == InventoryError.MissingStockReason }?.let { stringResource(it.message()) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        singleLine = false,
        modifier = Modifier.fillMaxWidth(),
    )
    StockPreview(sheet = sheet, stockBefore = product.stockQuantity)
    if (!state.isUpToDate) {
        Banner(tone = BannerTone.Warning, message = stringResource(Res.string.inventory_stock_offline))
    }
    MajesticButton(
        text = stringResource(if (entry) Res.string.inventory_stock_register_entry else Res.string.inventory_stock_save_count),
        onClick = { onIntent(ProductStockIntent.SaveSheet) },
        size = ButtonSize.Large,
        enabled = state.canSaveSheet,
        loading = sheet.isSaving,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** What the stock will be, or the difference the count records, before saving. */
@Composable
private fun StockPreview(sheet: StockSheet, stockBefore: Int) {
    val stockAfter = sheet.stockAfter(stockBefore) ?: return
    val text = when (sheet.kind) {
        StockSheetKind.Entry -> stringResource(Res.string.inventory_stock_after, formatThousands(stockAfter.toLong()))
        StockSheetKind.Adjustment -> stringResource(Res.string.inventory_stock_difference, formatSignedUnits(stockAfter - stockBefore))
    }
    Text(text = text, style = MajesticTheme.typography.bodyLarge, color = MajesticTheme.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

private fun StockMovementType.label(): StringResource = when (this) {
    StockMovementType.INITIAL_COUNT -> Res.string.inventory_movement_initial_count
    StockMovementType.SALE -> Res.string.inventory_movement_sale
    StockMovementType.ENTRY -> Res.string.inventory_movement_entry
    StockMovementType.ADJUSTMENT -> Res.string.inventory_movement_adjustment
}

private fun StockMovementType.icon(): DrawableResource = when (this) {
    StockMovementType.INITIAL_COUNT -> MajesticIcons.inventory
    StockMovementType.SALE -> MajesticIcons.receipt
    StockMovementType.ENTRY -> MajesticIcons.add
    StockMovementType.ADJUSTMENT -> MajesticIcons.editNote
}

private fun StockSheetKind.savedMessage(): StringResource = when (this) {
    StockSheetKind.Entry -> Res.string.inventory_stock_entry_saved
    StockSheetKind.Adjustment -> Res.string.inventory_stock_count_saved
}
