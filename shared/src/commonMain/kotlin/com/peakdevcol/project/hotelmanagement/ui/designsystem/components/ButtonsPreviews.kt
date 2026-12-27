package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews

@OptIn(ExperimentalLayoutApi::class)
@ComponentPreviews
@Composable
private fun ButtonsPreview() = ComponentPreview {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3)) {
        ButtonStyle.entries.forEach { style -> MajesticButton(text = style.name, onClick = {}, style = style) }
        MajesticButton(text = "Agregar", onClick = {}, icon = MajesticIcons.add)
        MajesticButton(text = "Guardar", onClick = {}, enabled = false)
        MajesticButton(text = "Guardando", onClick = {}, loading = true)
    }
    MajesticButton(text = "Registrar pago", onClick = {}, size = ButtonSize.Large, modifier = Modifier.fillMaxWidth())
    FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3)) {
        MajesticFloatingActionButton(text = "Nuevo pedido", icon = MajesticIcons.add, onClick = {})
        MajesticFloatingActionButton(text = "Nuevo pedido", icon = MajesticIcons.add, onClick = {}, expanded = false)
        MajesticIconButton(icon = MajesticIcons.moreOptions, contentDescription = "Más opciones", onClick = {})
    }
}
