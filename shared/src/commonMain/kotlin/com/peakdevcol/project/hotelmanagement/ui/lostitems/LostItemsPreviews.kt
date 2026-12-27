package com.peakdevcol.project.hotelmanagement.ui.lostitems

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.LostItem
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemBoard
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemListing
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.SheetPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.previewNow
import com.peakdevcol.project.hotelmanagement.ui.preview.previewPhoto
import com.peakdevcol.project.hotelmanagement.ui.tasks.PhotoLoad
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

@PhonePreviews
@WidePreviews
@Composable
private fun LostItemsPreview() = ScreenPreview {
    LostItemsContent(state = lostItemsState, onIntent = {})
}

@ComponentPreviews
@Composable
private fun LostItemDetailPreview() = SheetPreview {
    LostItemDetailFields(
        listing = charger,
        state = lostItemsState.copy(openItemId = charger.item.id, photo = PhotoLoad.Loaded("photo", previewPhoto)),
        onIntent = {},
    )
}

@ComponentPreviews
@Composable
private fun ReturnLostItemPreview() = SheetPreview {
    val form = LostItemForm.Return(charger.item.id, receiver = PreviewPeople.guest.fullName)
    LostItemFormFields(form = form, state = lostItemsState.copy(form = form), onIntent = {})
}

@ComponentPreviews
@Composable
private fun RegisterLostItemPreview() = SheetPreview {
    RegisterLostItemFields(state = RegisterLostItemState(description = "Gafas de sol", place = "Recepción"), onIntent = {}, onCancel = {})
}

private val charger = LostItemListing(
    LostItem("charger", "Cargador de computador negro", "r-204", PreviewPeople.housekeeper.id, "Recepción, cajón de abajo", foundAt = previewNow - 100.days, photoId = "photo"),
    204,
    PreviewPeople.housekeeper.fullName,
)

private val lostItemsState = LostItemsState(
    isLoading = false,
    board = LostItemBoard(
        stored = listOf(
            charger,
            LostItemListing(LostItem("glasses", "Gafas de sol", "r-301", PreviewPeople.housekeeper.id, "Recepción", foundAt = previewNow - 3.hours), 301, PreviewPeople.housekeeper.fullName),
        ),
    ),
    now = previewNow,
)
