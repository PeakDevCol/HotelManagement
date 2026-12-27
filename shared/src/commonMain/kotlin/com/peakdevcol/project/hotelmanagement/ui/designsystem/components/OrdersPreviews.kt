package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDestination
import com.peakdevcol.project.hotelmanagement.domain.model.OrderState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.icon
import com.peakdevcol.project.hotelmanagement.ui.main.icon
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.tasks.icon

@OptIn(ExperimentalLayoutApi::class)
@ComponentPreviews
@Composable
private fun OrdersPreview() = ComponentPreview {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        OrderState.entries.forEach { StatusBadge(it) }
        PendingToSendBadge()
    }
    OrderCard(
        destination = "Habitación 204",
        destinationIcon = OrderDestination.Room(204).icon(),
        state = OrderState.IN_PROGRESS,
        meta = "Andrés Gómez · 3 productos",
        age = "Hace 45 min",
        totalAmount = 46_000,
        onClick = {},
    )
    OrderSummaryBar(detail = "3 productos", totalAmount = 46_000, actionText = "Confirmar", onAction = {})
}

@ComponentPreviews
@Composable
private fun ProductTilesPreview() = ComponentPreview {
    TileGrid(items = listOf(0, 2), minTileWidth = ProductTileMinWidth) { quantity ->
        ProductTile(
            name = "Cerveza Club Colombia",
            price = 7_000,
            quantity = quantity,
            onAdd = {},
            onIncrease = {},
            onDecrease = {},
            onRemove = {},
            stockNote = "Quedan 4",
            stockLevel = StockLevel.Low,
        )
    }
}
