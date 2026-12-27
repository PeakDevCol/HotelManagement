package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews

@ComponentPreviews
@Composable
private fun TextFieldsPreview() = ComponentPreview {
    MajesticTextField(value = "Limonada de coco", onValueChange = {}, label = "Nombre del producto", help = "Así aparece en el catálogo.")
    MajesticTextField(value = "", onValueChange = {}, label = "Nota", placeholder = "Opcional", enabled = false)
    MoneyField(digits = "1250000", onDigitsChange = {}, label = "Efectivo contado", error = "Explica la diferencia en la nota.")
    SearchField(query = "", onQueryChange = {}, placeholder = "Buscar producto")
}
