package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews

@ComponentPreviews
@Composable
private fun StockBadgePreview() = ComponentPreview {
    StockBadge(text = "24 und.", level = StockLevel.Normal)
    StockBadge(text = "3 und.", level = StockLevel.Low)
    StockBadge(text = "0 und.", level = StockLevel.Out)
}
