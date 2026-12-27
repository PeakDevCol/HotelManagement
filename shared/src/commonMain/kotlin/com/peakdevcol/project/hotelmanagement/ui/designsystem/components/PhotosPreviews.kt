package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.previewPhoto

@ComponentPreviews
@Composable
private fun PhotoThumbnailPreview() = ComponentPreview {
    PhotoThumbnail(jpeg = previewPhoto, contentDescription = "Foto del daño", onClick = {})
}
