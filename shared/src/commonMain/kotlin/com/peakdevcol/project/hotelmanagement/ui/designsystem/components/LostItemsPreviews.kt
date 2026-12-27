package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemState
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews

@ComponentPreviews
@Composable
private fun LostItemStateBadgePreview() = ComponentPreview {
    LostItemState.entries.forEach { LostItemStateBadge(it) }
    LostItemStateBadge(LostItemState.STORED, dueToDiscard = true)
}
