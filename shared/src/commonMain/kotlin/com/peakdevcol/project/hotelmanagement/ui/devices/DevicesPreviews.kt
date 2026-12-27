package com.peakdevcol.project.hotelmanagement.ui.devices

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.AuthorizedDevice
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.previewNow
import kotlin.time.Duration.Companion.hours

@PhonePreviews
@Composable
private fun DevicesPreview() = ScreenPreview {
    DevicesContent(
        state = DevicesState(
            isLoading = false,
            devices = listOf(AuthorizedDevice("reception", "Recepción", PreviewPeople.admin.id, authorizedAt = previewNow - 48.hours)),
            thisDeviceId = "bar",
            canAuthorizeThisDevice = true,
            nameText = "Bar de la piscina",
        ),
        onIntent = {},
        onBack = {},
    )
}
