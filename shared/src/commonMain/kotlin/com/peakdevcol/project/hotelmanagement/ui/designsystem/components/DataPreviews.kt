package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews

@ComponentPreviews
@Composable
private fun FiguresPreview() = ComponentPreview {
    StatTileRow(
        tiles = listOf(
            StatTileData("Total recibido", "$1.284.000", "14 pagos", StatEmphasis.Brand),
            StatTileData("Propinas", "$46.000", "Aparte de las ventas"),
        ),
    )
    BrandFigureCard(
        figure = StatTileData("Cobrado hoy", "$1.284.000", "14 pagos, propinas incluidas", StatEmphasis.Brand),
        secondaryLabel = "Por cobrar ahora · 4 pedidos",
        secondaryAmount = 284_000,
        onClick = {},
    )
}

@ComponentPreviews
@Composable
private fun ListsPreview() = ComponentPreview {
    ListGroup {
        ListRow(title = "Laura Méndez", subtitle = "Administración", leading = { Avatar(initials = "LM") }, onClick = {})
        ListDivider()
        ListRow(title = "Cerveza Club Colombia", subtitle = "Bebidas", leading = { Avatar(icon = MajesticIcons.category) }, trailing = { AmountText(amount = 7_000) })
    }
    ListGroup {
        AttentionRow(
            tone = AttentionTone.Urgent,
            icon = MajesticIcons.error,
            title = "Habitación 304 · Aire acondicionado",
            subtitle = "Urgente · Hace 12 min",
            actionText = "Asignar",
            onAction = {},
        )
        ListDivider()
        AttentionRow(tone = AttentionTone.Pending, icon = MajesticIcons.inventory, title = "3 productos con stock bajo", actionText = "Ver productos", onAction = {})
    }
}
