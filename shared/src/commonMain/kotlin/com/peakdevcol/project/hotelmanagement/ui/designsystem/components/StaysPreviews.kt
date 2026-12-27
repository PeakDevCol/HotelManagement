package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews

@ComponentPreviews
@Composable
private fun StayAccountPreview() = ComponentPreview {
    DepartureTiming.entries.forEach { DepartureBadge(text = "Sale el sáb 26 dic", timing = it) }
    AccountTable(
        lines = listOf(
            AccountLine("Alojamiento, 2 noches", total = 360_000, quantity = 2, unitPrice = 180_000),
            AccountLine("Pago por transferencia, 24 dic", total = -200_000),
        ),
    )
    AccountRow(label = "Impuestos incluidos", amount = 57_479, muted = true)
    AccountCheckRow(label = "Pedido del 25 dic", amount = 46_000, supporting = "1 Hamburguesa de la casa, 2 Cerveza", checked = true, onCheckedChange = {})
    ActionTiles(actions = listOf("Cambiar salida", "Pago parcial", "Historial").map { GridAction(it, MajesticIcons.schedule, onClick = {}) })
    BottomActionBar { MajesticButton(text = "Cobrar $206.000 y hacer check-out", onClick = {}, modifier = Modifier.fillMaxWidth()) }
}
