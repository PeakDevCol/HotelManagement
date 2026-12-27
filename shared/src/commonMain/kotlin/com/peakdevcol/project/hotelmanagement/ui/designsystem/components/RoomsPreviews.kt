package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.status
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews

@OptIn(ExperimentalLayoutApi::class)
@ComponentPreviews
@Composable
private fun RoomStatusPreview() = ComponentPreview {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        RoomStatus.entries.forEach { RoomStatusBadge(it) }
        RoomStatus.entries.forEach { RoomStatusLine(it) }
    }
}

@ComponentPreviews
@Composable
private fun RoomTilesPreview() = ComponentPreview {
    TileGrid(items = RoomStatus.entries, minTileWidth = RoomTileMinWidth) { status ->
        val occupied = status == RoomStatus.OCCUPIED
        RoomTile(
            number = 201 + status.ordinal,
            typeName = "Doble",
            status = status,
            onClick = {},
            detail = "Sale hoy · $206.000".takeIf { occupied },
            guest = "Marta Lucía Peña".takeIf { occupied },
            showsGuests = true,
            detailTone = if (occupied) RoomDetailTone.Today else RoomDetailTone.Quiet,
            selected = occupied,
        )
    }
}
