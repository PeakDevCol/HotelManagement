package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews

@ComponentPreviews
@Composable
private fun TopBarsPreview() = ComponentPreview {
    MajesticTopBar(title = "Pedidos", actions = { MajesticIconButton(icon = MajesticIcons.search, contentDescription = "Buscar", onClick = {}) })
    MajesticTopBar(title = "Habitación 204", subtitle = "Doble", onBack = {}) {
        MajesticOverflowMenu(actions = listOf(MenuAction(text = "Cancelar pedido", icon = MajesticIcons.block, onClick = {}, destructive = true)))
    }
    SearchTopBar(query = "204", onQueryChange = {}, placeholder = "Mesa, habitación o mesero", closeDescription = "Cerrar la búsqueda", onClose = {})
    MajesticTabs(tabs = listOf("Por día", "Por método", "Por empleado"), selectedIndex = 0, onSelect = {})
    CountBadge(count = 3)
    CountBadge(count = 12, urgent = true)
}

@ComponentPreviews
@Composable
private fun NavigationBarPreview() = ComponentPreview {
    MajesticNavigationBar(destinations = sections.flatMap { it.destinations }.take(4), selected = "rooms", onSelect = {})
}

@WidePreviews
@Composable
private fun SideNavigationPreview() = ScreenPreview {
    Row(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space6)) {
        listOf(false, true).forEach { compact ->
            SideNavigation(
                sections = sections,
                selected = "rooms",
                onSelect = {},
                employeeName = "Laura Méndez",
                employeeArea = "Administración",
                onLogOut = {},
                compact = compact,
                version = "1.0.0",
            )
        }
    }
}

private val sections = listOf(
    NavigationSection(
        "Operación",
        listOf(
            NavigationDestination("rooms", "Habitaciones", MajesticIcons.room, MajesticIcons.roomFilled),
            NavigationDestination("orders", "Pedidos", MajesticIcons.receipt, MajesticIcons.receiptFilled, badgeCount = 3),
        ),
    ),
    NavigationSection(
        "Administración",
        listOf(
            NavigationDestination("cash", "Caja", MajesticIcons.payments, MajesticIcons.paymentsFilled),
            NavigationDestination("inventory", "Inventario", MajesticIcons.inventory, MajesticIcons.inventoryFilled),
        ),
    ),
)
