package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews

@ComponentPreviews
@Composable
private fun BasicsPreview() = ComponentPreview {
    HotelBrandHeader()
    SectionLabel(text = "Por método de pago")
    AmountRow(label = "Propina", amount = 4_600)
    ListDivider()
    AmountRow(label = "Total a recibir", amount = 96_600, emphasized = true)
    AmountText(amount = 1_284_000)
}
