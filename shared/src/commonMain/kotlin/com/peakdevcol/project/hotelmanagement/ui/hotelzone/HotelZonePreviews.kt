package com.peakdevcol.project.hotelmanagement.ui.hotelzone

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview

@PhonePreviews
@Composable
private fun HotelZonePreview() = ScreenPreview {
    HotelZoneContent(
        state = HotelZoneState(
            isLoading = false,
            latitudeText = "4.60000",
            longitudeText = "-74.08000",
            radiusText = "150",
            accuracyText = "100",
            canUseMyLocation = true,
        ),
        onIntent = {},
        onBack = {},
    )
}
