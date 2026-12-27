package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.rooms.tone

@ComponentPreviews
@Composable
private fun OccupancyGridPreview() = ComponentPreview {
    OccupancyGrid(
        days = listOf("sáb", "dom", "lun", "mar", "mié", "jue", "vie").mapIndexed { index, weekday ->
            OccupancyDay(weekday = weekday, day = (20 + index).toString(), isToday = index == 1, isPast = index < 1)
        },
        rows = OccupancyTone.entries.mapIndexed { index, tone ->
            val number = "${201 + index}"
            OccupancyRow(number, number, "Doble", listOf(OccupancyBar("bar-$number", "Marta Peña", "Marta Peña", index % 3, index % 3 + 2, tone)))
        },
        onBarClick = {},
        onFreeNightClick = { _, _ -> },
        freeNightDescription = { row, column -> "Reservar la habitación ${row.title} la noche $column" },
        modifier = Modifier.height(300.dp),
        footer = OccupancyFooter("Libres", listOf("4", "3", "2", "2", "3", "5", "5")),
    )
    OccupancyLegend()
}
