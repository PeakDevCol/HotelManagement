package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews

@PhonePreviews
@Composable
private fun ConfirmDialogPreview() = ScreenPreview {
    ConfirmDialog(
        title = "¿Cancelar el pedido?",
        message = "Queda en el historial con el motivo.",
        confirmText = "Cancelar pedido",
        dismissText = "Volver",
        onConfirm = {},
        onDismiss = {},
        destructive = true,
    )
}

@WidePreviews
@Composable
private fun TaskDialogPreview() = ScreenPreview {
    TaskDialog(title = "Cambiar habitación", onDismiss = {}, footer = { MajesticButton(text = "Confirmar", onClick = {}) }) {
        ListRow(title = "Habitación 303", subtitle = "Doble")
    }
}
