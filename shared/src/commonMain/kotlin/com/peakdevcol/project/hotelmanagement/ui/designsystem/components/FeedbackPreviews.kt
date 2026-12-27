package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews

@ComponentPreviews
@Composable
private fun NoticesPreview() = ComponentPreview {
    UrgentStrip(text = "Urgente · Habitación 304", onClick = {})
    Banner(tone = BannerTone.Info, message = "Cada día va de las 6:00 a. m. a las 5:59 a. m.")
    Banner(tone = BannerTone.Warning, title = "1 pedido pendiente de enviar", message = "Se enviará solo cuando vuelva la conexión.", icon = MajesticIcons.cloudUpload)
    Banner(tone = BannerTone.Danger, title = "No se pudo cargar el balance", message = "Revisa la conexión.", actionText = "Reintentar", onAction = {})
}

@ComponentPreviews
@Composable
private fun EmptyAndLoadingPreview() = ComponentPreview {
    EmptyState(
        icon = MajesticIcons.receipt,
        title = "No hay pedidos en curso",
        message = "Los pedidos que tomes aparecen aquí.",
        actionText = "Nuevo pedido",
        actionIcon = MajesticIcons.add,
        onAction = {},
    )
    Box(modifier = Modifier.height(MajesticSizes.topBar)) { MajesticLoading() }
    MajesticProgressBar()
}
