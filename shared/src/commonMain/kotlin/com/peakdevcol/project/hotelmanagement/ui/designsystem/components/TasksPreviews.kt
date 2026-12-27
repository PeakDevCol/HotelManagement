package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.rooms.tone

@OptIn(ExperimentalLayoutApi::class)
@ComponentPreviews
@Composable
private fun TaskBadgesPreview() = ComponentPreview {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        TaskPriority.entries.forEach { TaskPriorityBadge(it) }
        TaskState.entries.forEach { TaskStateBadge(it) }
        TaskLateBadge()
        TaskArrivalBadge()
    }
}

@ComponentPreviews
@Composable
private fun TaskRowsPreview() = ComponentPreview {
    ListGroup {
        TaskRowTone.entries.forEachIndexed { index, tone ->
            if (index > 0) ListDivider()
            TaskRow(
                title = "${304 + index} · Aire acondicionado",
                supporting = "Hace 12 min",
                icon = MajesticIcons.maintenance,
                state = TaskState.PENDING,
                tone = tone,
                action = TaskRowAction(text = "Asignar", onClick = {}),
                onClick = {},
            )
        }
    }
}
