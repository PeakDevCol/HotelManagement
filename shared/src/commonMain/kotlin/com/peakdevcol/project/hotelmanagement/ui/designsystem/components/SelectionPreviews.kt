package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews

@ComponentPreviews
@Composable
private fun ChoicesPreview() = ComponentPreview {
    SegmentedControl(options = listOf("Efectivo", "Transferencia"), selected = "Efectivo", onSelect = {}, label = { it }, modifier = Modifier.fillMaxWidth())
    FilterSegments(options = listOf("Todas", "Limpieza", "Mantenimiento"), selected = "Todas", onSelect = {}, label = { it })
    ScrollingChipRow {
        MajesticChip(text = "Todos", selected = true, onClick = {}, count = 7)
        MajesticChip(text = "Míos", selected = false, onClick = {}, count = 3)
        ChipGroupDivider()
        MajesticChip(text = "En curso", selected = false, onClick = {}, icon = MajesticIcons.receipt)
    }
}

@ComponentPreviews
@Composable
private fun SteppersAndSwitchesPreview() = ComponentPreview {
    QuantityStepper(quantity = 1, onIncrease = {}, onDecrease = {}, onRemove = {})
    QuantityStepper(quantity = 12, onIncrease = {}, onDecrease = {}, onRemove = {}, modifier = Modifier.fillMaxWidth())
    CountStepper(label = "Adultos", count = 2, onCountChange = {}, minimum = 1)
    MajesticSwitchRow(title = "Activo", help = "Un producto inactivo no aparece al crear pedidos.", checked = true, onCheckedChange = {})
    MajesticCheckRow(title = "Limpiar el baño", help = "Obligatorio", checked = true, onCheckedChange = {})
    MajesticCheckRow(title = "Revisar el minibar", checked = false, onCheckedChange = {}, enabled = false)
}
