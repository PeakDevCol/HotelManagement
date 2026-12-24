package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemError
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemState
import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.usecase.CurrentReportMonthUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.DiscardLostItemUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadClosedLostItemsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadPhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LostItemEmployee
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveLostItemsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.PreparePhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterLostItemUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReturnLostItemUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SuggestLostItemPlaceUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeLostItemRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakePhotoCompressor
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.housekeeper
import com.peakdevcol.project.hotelmanagement.fakes.lostItem
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.ui.lostitems.LostItemForm
import com.peakdevcol.project.hotelmanagement.ui.lostitems.LostItemsEffect
import com.peakdevcol.project.hotelmanagement.ui.lostitems.LostItemsIntent
import com.peakdevcol.project.hotelmanagement.ui.lostitems.LostItemsTab
import com.peakdevcol.project.hotelmanagement.ui.lostitems.LostItemsViewModel
import com.peakdevcol.project.hotelmanagement.ui.lostitems.RegisterLostItemEffect
import com.peakdevcol.project.hotelmanagement.ui.lostitems.RegisterLostItemIntent
import com.peakdevcol.project.hotelmanagement.ui.lostitems.RegisterLostItemViewModel
import com.peakdevcol.project.hotelmanagement.ui.tasks.PhotoLoad
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** RF-LIM-07 with decisions 1A to 5A of the third PR of M15. */
class LostItemViewModelsTest : MainDispatcherTest() {
    private val users = FakeUserRepository(
        housekeeper("lina", "Lina Torres"),
        employee("rita", "Rita Gómez", area = UserArea.RECEPTION),
    )
    private val rooms = FakeRoomRepository(room("r-305", 305))
    private val photos = FakeRoomTaskRepository()
    private val items = FakeLostItemRepository(lostItem("i1", storedAt = "Bodega"), photos = photos)
    private val settings = FakeSettingsRepository()
    private val now = Instant.parse("2026-12-06T15:00:00Z")

    private fun employee(userId: String) = LostItemEmployee(FakeAuthRepository(userId = userId), users)

    private fun register(userId: String = "lina") = RegisterLostItemViewModel(
        RegisterLostItemUseCase(employee(userId), rooms, items),
        SuggestLostItemPlaceUseCase(items),
        PreparePhotoUseCase(FakePhotoCompressor(), FakeSettingsRepository(HotelSettings(maxPhotoKilobytes = 100))),
    )

    private fun lostItems() = LostItemsViewModel(
        ObserveLostItemsUseCase(items, rooms, users, settings),
        LoadClosedLostItemsUseCase(items, rooms, users, settings),
        CurrentReportMonthUseCase(settings, clockAt("2026-12-06T15:00:00Z")),
        LoadPhotoUseCase(photos),
        ReturnLostItemUseCase(employee("rita"), items),
        DiscardLostItemUseCase(employee("rita"), items, settings, clockAt("2026-12-06T15:00:00Z")),
        minuteTicks = flowOf(now),
    ).also { it.state.shown() }

    @Test
    fun fromACleaningTheRoomComesChosenAndThePlaceUsedLastIsSuggested() = runTest {
        val viewModel = register()

        viewModel.onIntent(RegisterLostItemIntent.Begin(305))
        viewModel.onIntent(RegisterLostItemIntent.RoomNumberChange("204"))

        assertEquals("305", viewModel.state.value.roomNumberText)
        assertEquals("Bodega", viewModel.state.value.place)
        viewModel.onIntent(RegisterLostItemIntent.Submit)
        assertEquals(LostItemError.BlankDescription, viewModel.state.value.error)
        viewModel.onIntent(RegisterLostItemIntent.DescriptionChange("Gafas de sol"))
        viewModel.onIntent(RegisterLostItemIntent.PhotoPicked(ByteArray(300_000) { 1 }))
        viewModel.onIntent(RegisterLostItemIntent.Submit)

        assertEquals(RegisterLostItemEffect.Registered(305), viewModel.effects.first())
        assertEquals(100 * 1_024, photos.photos.value.values.single().sizeBytes)
    }

    @Test
    fun theStoredOnesAreSearchedAndTheClosedOnesReadByMonthWhenTheirTabOpens() {
        items.items.value += lostItem("i2", description = "Reloj dorado").copy(closedAt = null)
        items.items.value += lostItem("i3", description = "Libro", state = LostItemState.RETURNED).copy(closedAt = Instant.parse("2026-12-02T15:00:00Z"))
        val viewModel = lostItems()

        viewModel.onIntent(LostItemsIntent.SearchChange("reloj"))
        assertEquals(listOf("i2"), viewModel.state.value.shown.map { it.item.id })
        viewModel.onIntent(LostItemsIntent.SearchChange("305"))
        assertEquals(2, viewModel.state.value.shown.size)

        viewModel.onIntent(LostItemsIntent.SearchChange(""))
        viewModel.onIntent(LostItemsIntent.SelectTab(LostItemsTab.CLOSED))
        assertEquals(ReportMonth(2026, 12), viewModel.state.value.month)
        assertEquals(listOf("i3"), viewModel.state.value.shown.map { it.item.id })
        assertFalse(viewModel.state.value.canGoForward)
        viewModel.onIntent(LostItemsIntent.PreviousMonth)
        assertTrue(viewModel.state.value.shown.isEmpty())
    }

    @Test
    fun theClosedOnesShownAreReadAgainAfterReturningOneAndWhenTheScreenComesBack() {
        val viewModel = lostItems()
        viewModel.onIntent(LostItemsIntent.SelectTab(LostItemsTab.CLOSED))
        assertTrue(viewModel.state.value.shown.isEmpty())

        viewModel.onIntent(LostItemsIntent.SelectTab(LostItemsTab.STORED))
        viewModel.onIntent(LostItemsIntent.OpenReturn("i1"))
        viewModel.onIntent(LostItemsIntent.ReceiverChange("Pedro Pérez"))
        viewModel.onIntent(LostItemsIntent.SubmitForm)
        viewModel.onIntent(LostItemsIntent.SelectTab(LostItemsTab.CLOSED))
        assertEquals(listOf("i1"), viewModel.state.value.shown.map { it.item.id })

        items.items.value += lostItem("i2", state = LostItemState.RETURNED).copy(closedAt = Instant.parse("2026-12-05T15:00:00Z"))
        viewModel.state.leftAndShownAgain()
        assertEquals(listOf("i1", "i2"), viewModel.state.value.shown.map { it.item.id }.sorted())
    }

    @Test
    fun theDetailReadsItsPhotoAndReturnsTheObjectToWhoReceivesIt() = runTest {
        photos.photos.value = mapOf("p1" to Photo("p1", "i1", byteArrayOf(5), "lina"))
        items.items.value = listOf(items.items.value.single().copy(photoId = "p1"))
        val viewModel = lostItems()

        viewModel.onIntent(LostItemsIntent.OpenItem("i1"))
        assertIs<PhotoLoad.Loaded>(viewModel.state.value.photo)
        viewModel.onIntent(LostItemsIntent.OpenReturn("i1"))
        viewModel.onIntent(LostItemsIntent.SubmitForm)
        assertEquals(LostItemError.BlankReceiver, viewModel.state.value.form?.error)
        viewModel.onIntent(LostItemsIntent.ReceiverChange("Pedro Pérez"))
        viewModel.onIntent(LostItemsIntent.SubmitForm)

        assertEquals(LostItemsEffect.Returned("Cargador negro"), viewModel.effects.first())
        assertNull(viewModel.state.value.openItemId)
        assertEquals(LostItemState.RETURNED, items.items.value.single().state)
    }

    @Test
    fun aDueObjectIsDiscardedWithoutReasonAndARecentOneAsksForIt() = runTest {
        items.items.value = listOf(lostItem("due", foundAt = Instant.parse("2026-08-01T15:00:00Z")), lostItem("recent"))
        val viewModel = lostItems()
        assertTrue(viewModel.state.value.isDueToDiscard(viewModel.state.value.board.stored.first { it.item.id == "due" }))

        viewModel.onIntent(LostItemsIntent.OpenDiscard("recent"))
        assertTrue((viewModel.state.value.form as LostItemForm.Discard).needsReason)
        viewModel.onIntent(LostItemsIntent.DismissForm)
        viewModel.onIntent(LostItemsIntent.OpenDiscard("due"))
        assertFalse((viewModel.state.value.form as LostItemForm.Discard).needsReason)
        viewModel.onIntent(LostItemsIntent.SubmitForm)

        assertEquals(LostItemsEffect.Discarded("Cargador negro"), viewModel.effects.first())
        assertEquals(LostItemState.DISCARDED, items.items.value.first { it.id == "due" }.state)
    }
}
