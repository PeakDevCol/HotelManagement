package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemError
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemState
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoOwner
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.isDueToDiscard
import com.peakdevcol.project.hotelmanagement.domain.usecase.DiscardLostItemUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadClosedLostItemsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LostItemDraft
import com.peakdevcol.project.hotelmanagement.domain.usecase.LostItemEmployee
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveLostItemsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterLostItemUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReturnLostItemUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SuggestLostItemPlaceUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeLostItemRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.housekeeper
import com.peakdevcol.project.hotelmanagement.fakes.lostItem
import com.peakdevcol.project.hotelmanagement.fakes.room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** RF-LIM-07 with decisions 1A to 5A of the third PR of M15. */
class LostItemUseCasesTest {
    private val users = FakeUserRepository(
        housekeeper("lina", "Lina Torres"),
        employee("rita", "Rita Gómez", UserType.RECEPTION).copy(area = UserArea.RECEPTION),
        employee("admin", "Laura Méndez", UserType.ADMIN).copy(area = UserArea.MANAGEMENT),
    )
    private val rooms = FakeRoomRepository(room("r-305", 305), room("r-401", 401).copy(active = false))
    private val photos = FakeRoomTaskRepository()
    private val items = FakeLostItemRepository(photos = photos)
    private val settings = FakeSettingsRepository()

    private fun employee(userId: String) = LostItemEmployee(FakeAuthRepository(userId = userId), users)

    private fun item(id: String) = items.items.value.first { it.id == id }

    @Test
    fun anyEmployeeRegistersWhatWasFoundWithItsPhoto() = runTest {
        val register = RegisterLostItemUseCase(employee("lina"), rooms, items)

        assertEquals(LostItemError.MissingRoom, register(LostItemDraft(401, "Cargador", "Recepción")).exceptionOrNull())
        assertEquals(LostItemError.BlankDescription, register(LostItemDraft(305, " ", "Recepción")).exceptionOrNull())
        assertEquals(LostItemError.BlankPlace, register(LostItemDraft(305, "Cargador", " ")).exceptionOrNull())
        val registered = register(LostItemDraft(305, " Cargador negro ", " Recepción, cajón 2 ", photo = byteArrayOf(1, 2))).getOrThrow()

        assertEquals("Cargador negro" to "Recepción, cajón 2", registered.description to registered.storedAt)
        assertEquals("lina" to LostItemState.STORED, registered.foundBy to registered.state)
        val photo = photos.photos.value.getValue(assertNotNull(registered.photoId))
        assertEquals(PhotoOwner.LOST_ITEM to registered.id, photo.owner to photo.ownerId)
        assertContentEquals(byteArrayOf(1, 2), photo.jpeg)
    }

    @Test
    fun theStoredOnesShowTheirRoomAndWhoFoundThemAndSuggestThePlaceUsedLast() = runTest {
        items.items.value = listOf(
            lostItem("old", storedAt = "Bodega", foundAt = Instant.parse("2026-11-01T15:00:00Z")),
            lostItem("new", storedAt = "Recepción, cajón 2", foundAt = Instant.parse("2026-12-05T15:00:00Z")),
            lostItem("gone", state = LostItemState.RETURNED),
        )

        val board = ObserveLostItemsUseCase(items, rooms, users, settings).invoke().first()

        assertEquals(listOf("new", "old"), board.stored.map { it.item.id })
        assertEquals(305 to "Lina Torres", board.stored.first().let { it.roomNumber to it.foundByName })
        assertEquals("Recepción, cajón 2", board.lastPlace)
        assertEquals("Recepción, cajón 2", SuggestLostItemPlaceUseCase(items).invoke())
        items.readFailure = IllegalStateException("denied")
        assertNull(SuggestLostItemPlaceUseCase(items).invoke())
    }

    @Test
    fun onlyReceptionAndTheAdministratorsReturnAnObjectToWhoReceivesIt() = runTest {
        items.items.value = listOf(lostItem("i1"))

        assertEquals(LostItemError.NotAllowed, ReturnLostItemUseCase(employee("lina"), items).invoke(item("i1"), "Pedro Pérez", "").exceptionOrNull())
        assertEquals(LostItemError.BlankReceiver, ReturnLostItemUseCase(employee("rita"), items).invoke(item("i1"), " ", "").exceptionOrNull())
        ReturnLostItemUseCase(employee("rita"), items).invoke(item("i1"), " Pedro Pérez ", " 3001234567 ").getOrThrow()

        val returned = item("i1")
        assertEquals(LostItemState.RETURNED, returned.state)
        assertEquals(listOf("Pedro Pérez", "3001234567", "rita"), listOf(returned.returnedTo, returned.returnedContact, returned.closedBy))
        assertEquals(LostItemError.Changed, ReturnLostItemUseCase(employee("admin"), items).invoke(lostItem("i1"), "Otra persona", "").exceptionOrNull())
    }

    @Test
    fun anObjectIsDiscardedWithOneTouchOnceItsDaysPassAndWithAReasonBefore() = runTest {
        items.items.value = listOf(lostItem("due", foundAt = Instant.parse("2026-09-01T15:00:00Z")), lostItem("recent"))
        val discard = DiscardLostItemUseCase(employee("rita"), items, settings, clockAt("2026-12-06T15:00:00Z"))

        assertTrue(item("due").isDueToDiscard(Instant.parse("2026-12-06T15:00:00Z"), HotelSettings()))
        assertFalse(item("recent").isDueToDiscard(Instant.parse("2026-12-06T15:00:00Z"), HotelSettings()))
        discard(item("due")).getOrThrow()
        assertEquals(LostItemError.BlankReason, discard(item("recent")).exceptionOrNull())
        discard(item("recent"), "El huésped pidió botarlo").getOrThrow()

        assertNull(item("due").discardReason)
        assertEquals(LostItemState.DISCARDED to "El huésped pidió botarlo", item("recent").let { it.state to it.discardReason })
    }

    @Test
    fun closingStartsTheDaysOfItsPhoto() = runTest {
        val registered = RegisterLostItemUseCase(employee("lina"), rooms, items).invoke(LostItemDraft(305, "Gafas", "Recepción", photo = byteArrayOf(3))).getOrThrow()

        ReturnLostItemUseCase(employee("admin"), items).invoke(item(registered.id), "Ana", "").getOrThrow()

        assertNotNull(photos.photos.value.getValue(registered.photoId!!).ownerClosedAt)
    }

    @Test
    fun theClosedOnesAreReadByTheMonthTheyLeft() = runTest {
        items.items.value = listOf(
            lostItem("dec", state = LostItemState.RETURNED).copy(closedAt = Instant.parse("2026-12-03T15:00:00Z"), closedBy = "rita"),
            lostItem("nov", state = LostItemState.DISCARDED).copy(closedAt = Instant.parse("2026-11-20T15:00:00Z")),
        )

        val closed = LoadClosedLostItemsUseCase(items, rooms, users, settings).invoke(ReportMonth(2026, 12)).getOrThrow()

        assertEquals(listOf("dec"), closed.map { it.item.id })
        assertEquals("Rita Gómez", closed.single().closedByName)
    }
}
