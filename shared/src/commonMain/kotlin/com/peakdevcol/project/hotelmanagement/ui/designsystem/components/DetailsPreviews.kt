package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews

@ComponentPreviews
@Composable
private fun DetailsPreview() = ComponentPreview {
    SheetHeader(
        title = "Habitación 204",
        subtitle = "Doble · 2 personas · Piso 2",
        extras = SheetHeaderExtras(badge = { RoomStatusBadge(RoomStatus.OCCUPIED) }),
    )
    FactGroup {
        FactRow(icon = MajesticIcons.person, title = "Marta Lucía Peña", supporting = "2 adultos · Sale hoy, sáb 26 dic")
        FactRow(icon = MajesticIcons.error, title = "Daño urgente", supporting = "El aire acondicionado gotea", danger = true)
        FactRow(icon = MajesticIcons.cleaning, title = "Última limpieza: hoy, 9:10 a. m.", supporting = "Rosa Díaz") {
            MajesticButton(text = "Marcar por limpiar", onClick = {}, style = ButtonStyle.Text)
        }
    }
    AmountDueRow(label = "Por cobrar", supporting = "Saldo $160.000 + 1 pedido $46.000", amount = 206_000)
    ActionGrid(actions = listOf("Ver estadía", "Reportar daño", "Objeto olvidado").map { GridAction(it, MajesticIcons.search, onClick = {}) })
}
