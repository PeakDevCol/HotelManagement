package com.peakdevcol.project.hotelmanagement.ui.tasks

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewRooms
import com.peakdevcol.project.hotelmanagement.ui.preview.SheetPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.previewPhoto
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPicker
import com.peakdevcol.project.hotelmanagement.ui.reservations.toOption

@ComponentPreviews
@Composable
private fun ReportDamagePreview() = SheetPreview {
    ReportDamageFields(
        state = ReportDamageState(
            roomNumber = 304,
            roomFixed = true,
            category = DamageCategory.AIR_CONDITIONING,
            priority = TaskPriority.URGENT,
            description = "El aire acondicionado gotea sobre la cama",
            photo = previewPhoto,
        ),
        onIntent = {},
        onCancel = {},
    )
}

@ComponentPreviews
@Composable
private fun ReportRoomPickerPreview() = SheetPreview {
    val rooms = PreviewRooms.available.map { it.toOption().copy(nightlyRate = null, status = null) }
    ReportRoomPicker(picker = RoomPicker(), rooms = rooms, selectedRoomId = null, onIntent = {})
}
