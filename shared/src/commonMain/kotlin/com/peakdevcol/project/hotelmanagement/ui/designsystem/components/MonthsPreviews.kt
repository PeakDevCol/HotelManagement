package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews

@ComponentPreviews
@Composable
private fun MonthSwitcherPreview() = ComponentPreview {
    MonthSwitcher(month = ReportMonth(2026, 11), canGoForward = true, onPrevious = {}, onNext = {})
    MonthSwitcher(month = ReportMonth(2026, 12), canGoForward = false, onPrevious = {}, onNext = {}, note = "Actualizando el reporte")
}
