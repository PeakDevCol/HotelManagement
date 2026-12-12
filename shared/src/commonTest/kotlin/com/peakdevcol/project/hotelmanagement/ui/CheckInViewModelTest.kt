package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.domain.model.DocumentType
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInPreparer
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FindAvailableRoomsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FindFreeRoomsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadCheckInUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.StayPlanner
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCheckInRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeGuestRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTaxRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.guest
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.roomType
import com.peakdevcol.project.hotelmanagement.ui.reservations.CheckInEffect
import com.peakdevcol.project.hotelmanagement.ui.reservations.CheckInForm
import com.peakdevcol.project.hotelmanagement.ui.reservations.CheckInFormIntent
import com.peakdevcol.project.hotelmanagement.ui.reservations.CheckInIntent
import com.peakdevcol.project.hotelmanagement.ui.reservations.CheckInViewModel
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPicker
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPickerIntent
import com.peakdevcol.project.hotelmanagement.ui.reservations.reduce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** RF-EST-01 and RF-EST-03: the check-in of a reservation, with decisions 4A to 6A of M12. */
class CheckInViewModelTest : MainDispatcherTest() {
    private val clock = clockAt("2026-11-22T15:00:00Z")
    private val settings = FakeSettingsRepository()
    private val types = FakeRoomTypeRepository(roomType("double", "Doble", capacity = 2, baseRate = 250_000))
    private val rooms = FakeRoomRepository(room("r-204", 204), room("r-205", 205).copy(housekeeping = Housekeeping.DIRTY), room("r-206", 206))
    private val reservations = FakeReservationRepository(
        reservation("ana", roomId = "r-204", checkIn = "2026-11-22", checkOut = "2026-11-24", roomNumber = 204).copy(adults = 1),
        reservation("luis", roomId = "r-205", checkIn = "2026-11-22", checkOut = "2026-11-23", roomNumber = 205, guestName = "Luis Pérez").copy(adults = 1),
    )
    private val guests = FakeGuestRepository(
        guest("guest-ana", "Ana Rojas").copy(documentType = DocumentType.CC, documentNumber = "52111222"),
        guest("guest-luis", "Luis Pérez").copy(documentType = DocumentType.CC, documentNumber = "79111222"),
    )
    private val users = FakeUserRepository(employee("admin", "Laura Méndez", UserType.ADMIN), employee("reception", "Carlos Gómez", area = UserArea.RECEPTION))

    private fun viewModel(reservationId: String, userId: String = "reception"): CheckInViewModel {
        val preparer = CheckInPreparer(FakeAuthRepository(userId), users, guests)
        val planner = StayPlanner(rooms, types, FakeTaxRepository(), reservations, settings, clock)
        return CheckInViewModel(
            reservationId = reservationId,
            loadCheckIn = LoadCheckInUseCase(preparer, reservations, guests, rooms, settings, clock),
            findAvailableRooms = FindAvailableRoomsUseCase(FindFreeRoomsUseCase(rooms, types, FakeTaxRepository(), reservations, settings, clock)),
            checkIn = CheckInUseCase(preparer, guests, rooms, planner, settings, FakeCheckInRepository(reservations, rooms, guests), clock),
        )
    }

    private fun CheckInViewModel.consent() = onIntent(CheckInIntent.Form(CheckInFormIntent.DataConsentChange(true)))

    @Test
    fun aReadyRoomIsCheckedInWithTheDocumentTheGuestAlreadyGave() = runTest {
        val viewModel = viewModel("ana")
        assertEquals("52111222", viewModel.state.value.form.documentNumber)
        assertTrue(viewModel.state.value.roomIsReady)

        viewModel.onIntent(CheckInIntent.CheckIn)
        assertEquals(ReservationError.NoDataConsent, viewModel.state.value.error)

        viewModel.consent()
        assertNull(viewModel.state.value.error, "typing clears the error")
        viewModel.onIntent(CheckInIntent.CheckIn)

        assertEquals(CheckInEffect.CheckedIn("ana", "Ana Rojas", 204), viewModel.effects.first())
        assertEquals(ReservationState.CHECKED_IN, reservations.reservations.value.first { it.id == "ana" }.state)
    }

    @Test
    fun aRoomToBeCleanedOffersTheDisponibleOnesForTheSameNights() = runTest {
        val viewModel = viewModel("luis")

        val state = viewModel.state.value
        assertFalse(state.roomIsReady)
        assertFalse(state.canCheckIn)
        assertEquals(listOf(206), state.readyAlternatives.map { it.room.number }, "the 204 is held by Ana and the 205 is the room itself")

        viewModel.onIntent(CheckInIntent.SelectOtherRoom("r-206"))
        viewModel.consent()
        viewModel.onIntent(CheckInIntent.CheckIn)

        assertEquals(CheckInEffect.CheckedIn("luis", "Luis Pérez", 206), viewModel.effects.first())
    }

    @Test
    fun theOtherRoomIsChosenFromTheSelectorWhichClosesThen() {
        assertNull(viewModel("ana").also { it.onIntent(CheckInIntent.RoomPickerChange(RoomPickerIntent.Open)) }.state.value.roomPicker, "a ready room needs no other")

        val viewModel = viewModel("luis")
        viewModel.onIntent(CheckInIntent.RoomPickerChange(RoomPickerIntent.Open))
        assertEquals(RoomPicker(), viewModel.state.value.roomPicker)

        viewModel.onIntent(CheckInIntent.SelectOtherRoom("r-204"))
        assertNull(viewModel.state.value.otherRoomId, "the 204 is not among the ready ones")

        viewModel.onIntent(CheckInIntent.SelectOtherRoom("r-206"))

        assertEquals(206, viewModel.state.value.otherRoom?.room?.number)
        assertNull(viewModel.state.value.roomPicker)
    }

    @Test
    fun onlyAnAdministratorHandsTheRoomOverAnywayAndGivesTheReason() = runTest {
        assertFalse(viewModel("luis").state.value.canHandOverAnyway)

        val viewModel = viewModel("luis", userId = "admin")
        viewModel.onIntent(CheckInIntent.HandOverAnywayChange(true))
        viewModel.consent()
        viewModel.onIntent(CheckInIntent.CheckIn)
        assertEquals(ReservationError.BlankReason, viewModel.state.value.error)

        viewModel.onIntent(CheckInIntent.Form(CheckInFormIntent.HandoverReasonChange("Solo falta tender la cama")))
        viewModel.onIntent(CheckInIntent.CheckIn)

        assertEquals(CheckInEffect.CheckedIn("luis", "Luis Pérez", 205), viewModel.effects.first())
        assertEquals("Solo falta tender la cama", reservations.events.getValue("luis").single().reason)
    }

    @Test
    fun aReservationOfAnotherDayDoesNotOpen() {
        reservations.reservations.value += reservation("later", roomId = "r-206", checkIn = "2026-11-25", checkOut = "2026-11-26", roomNumber = 206)

        assertEquals(ReservationError.NotArrivalDay, viewModel("later").state.value.loadError)
    }

    @Test
    fun theFormKeepsTheCompanionsAlreadyTypedWhenThePeopleChange() {
        val form = CheckInForm.of(guest = null, adults = 2, children = 1)
            .reduce(CheckInFormIntent.CompanionNameChange(0, "Juan Rojas"))
            .reduce(CheckInFormIntent.CompanionNameChange(1, "Sofía Rojas"))

        val resized = form.resizedFor(adults = 3, children = 1)

        assertEquals(listOf(true, true, false), resized.companions.map { it.adult })
        assertEquals(listOf("Juan Rojas", "", "Sofía Rojas"), resized.companions.map { it.fullName })
        assertEquals(listOf("Juan Rojas"), form.resizedFor(adults = 2, children = 0).companions.map { it.fullName })
    }
}
