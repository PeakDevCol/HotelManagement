package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.number
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews

@ComponentPreviews
@Composable
private fun SectionCardPreview() = ComponentPreview {
    SectionCard(title = "Inicio del día operativo", help = "Las ventas de la madrugada cuentan para el día anterior.") {
        MajesticSwitchRow(title = "Activo", checked = true, onCheckedChange = {})
    }
    TileGrid(items = listOf(202, 203, 204, 205), minTileWidth = RoomChoiceTileMinWidth) { number ->
        RoomChoiceTile(number = number, typeName = "Doble", nightlyRate = 180_000, selected = number == 203, onClick = {})
    }
}

@WidePreviews
@Composable
private fun ListDetailLayoutPreview() = ScreenPreview {
    ListDetailLayout(
        list = { ListRow(title = "Habitación 204", subtitle = "Lista") },
        detail = { SheetHeader(title = "Habitación 204", subtitle = "Detalle") },
    )
}
