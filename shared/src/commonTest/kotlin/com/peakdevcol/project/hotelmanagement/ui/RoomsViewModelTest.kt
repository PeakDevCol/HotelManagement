package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.fakes.day
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.cleaning
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomsState
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomOtherAction
import com.peakdevcol.project.hotelmanagement.domain.model.mainActionOf
import com.peakdevcol.project.hotelmanagement.domain.model.RoomMainAction
import com.peakdevcol.project.hotelmanagement.fakes.roomActivity
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.RoomError
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.MarkHousekeepingUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRoomBoardUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveRoomUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.roomType
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomForm
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomsEffect
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomsIntent
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomsViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.model.cleaningTask
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomBlockRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** RF-HAB-02 to RF-HAB-04, with decisions 1A, 4A and 5A. */
class RoomsViewModelTest : MainDispatcherTest() {
    private val double = roomType("double", "Doble")
    private val types = FakeRoomTypeRepository(double, roomType("old", "Sencilla", active = false))
    private val rooms = FakeRoomRepository(
        room("r-101", 101),
        room("r-204", 204).copy(housekeeping = Housekeeping.DIRTY),
        room("r-205", 205),
        room("r-305", 305).copy(active = false),
    )
    private val users = FakeUserRepository(employee("admin", "Laura Méndez", UserType.ADMIN), employee("ana", "Ana Rojas"))

    private val reservations = FakeReservationRepository()
    private val blocks = FakeRoomBlockRepository()
    private val tasks = FakeRoomTaskRepository()
    private val clock = clockAt("2026-12-03T15:00:00Z")

    private fun viewModel(userId: String = "ana"): RoomsViewModel {
        val auth = FakeAuthRepository(userId = userId)
        return RoomsViewModel(
            observeRoomBoard = ObserveRoomBoardUseCase(auth, users, users, rooms, types, roomActivity(reservations, tasks), blocks, FakeSettingsRepository(), clock),
            markHousekeeping = MarkHousekeepingUseCase(auth, users, rooms, FakeChecklistTemplateRepository()),
            saveRoom = SaveRoomUseCase(rooms, types),
            clock = clock,
        ).also { it.state.shown() }
    }

    @Test
    fun theBoardShowsTheActiveRoomsByFloorLive() {
        val viewModel = viewModel()

        assertEquals(listOf(1, 2), viewModel.state.value.floors.map { it.floor })

        rooms.rooms.value += room("r-401", 401)

        assertEquals(listOf(1, 2, 4), viewModel.state.value.floors.map { it.floor })
    }

    @Test
    fun aFilterShowsTheRoomsInOneStateAndEachChipCountsItsOwn() {
        val viewModel = viewModel()

        viewModel.onIntent(RoomsIntent.SelectFilter(RoomStatus.DIRTY))

        val state = viewModel.state.value
        assertEquals(listOf(204), state.floors.flatMap { it.rooms }.map { it.room.number })
        assertEquals(3, state.countOf(null))
        assertEquals(2, state.countOf(RoomStatus.AVAILABLE))

        viewModel.onIntent(RoomsIntent.SelectFilter(RoomStatus.DIRTY))
        assertNull(viewModel.state.value.filter)
    }

    @Test
    fun anAdministratorMarksARoomCleanAndTheDetailCloses() = runTest {
        val viewModel = viewModel("admin")
        viewModel.onIntent(RoomsIntent.OpenRoom("r-204"))

        viewModel.onIntent(RoomsIntent.MarkHousekeeping("r-204", Housekeeping.CLEAN))

        assertEquals(RoomsEffect.Marked(204, Housekeeping.CLEAN), viewModel.effects.first())
        assertNull(viewModel.state.value.openRoomId)
        assertEquals(RoomStatus.AVAILABLE, viewModel.state.value.board.roomOf("r-204")?.status)
        assertEquals("Laura Méndez", viewModel.state.value.board.roomOf("r-204")?.housekeepingChangedByName)
    }

    @Test
    fun aMarkTheServerRejectsKeepsTheDetailOpenAndSaysWhy() = runTest {
        rooms.markFailure = RoomError.Changed
        val viewModel = viewModel("admin")
        viewModel.onIntent(RoomsIntent.OpenRoom("r-204"))

        viewModel.onIntent(RoomsIntent.MarkHousekeeping("r-204", Housekeeping.CLEAN))

        assertEquals(RoomsEffect.Failed(RoomError.Changed), viewModel.effects.first())
        assertEquals("r-204", viewModel.state.value.openRoomId)
        assertNull(viewModel.state.value.markingRoomId)
    }

    @Test
    fun onlyAnAdministratorSetsUpRoomsAndSeesTheInactiveOnes() {
        val employee = viewModel("ana")
        employee.onIntent(RoomsIntent.AddRoom)
        employee.onIntent(RoomsIntent.EditRoom("r-101"))

        assertFalse(employee.state.value.canAddRooms)
        assertNull(employee.state.value.form)
        assertTrue(employee.state.value.board.inactiveRooms.isEmpty())

        val admin = viewModel("admin")
        assertTrue(admin.state.value.canAddRooms)
        assertEquals(listOf(305), admin.state.value.board.inactiveRooms.map { it.room.number })
    }

    @Test
    fun anAdministratorAddsARoomWithTheOnlyActiveTypeChosen() {
        val viewModel = viewModel("admin")

        viewModel.onIntent(RoomsIntent.AddRoom)
        assertEquals(RoomForm(roomTypeId = "double"), viewModel.state.value.form)
        viewModel.onIntent(RoomsIntent.NumberChange("2a06"))
        viewModel.onIntent(RoomsIntent.FloorChange("2"))
        viewModel.onIntent(RoomsIntent.SaveRoom)

        assertNull(viewModel.state.value.form)
        assertEquals(206, rooms.created.single().number)
        assertEquals(listOf(204, 205, 206), viewModel.state.value.floors.last().rooms.map { it.room.number })
    }

    @Test
    fun aRepeatedNumberKeepsTheFormOpenWithItsError() {
        val viewModel = viewModel("admin")
        viewModel.onIntent(RoomsIntent.AddRoom)
        viewModel.onIntent(RoomsIntent.NumberChange("204"))
        viewModel.onIntent(RoomsIntent.FloorChange("2"))

        viewModel.onIntent(RoomsIntent.SaveRoom)

        assertEquals(RoomError.DuplicateNumber, viewModel.state.value.form?.error)
        viewModel.onIntent(RoomsIntent.NumberChange("207"))
        assertNull(viewModel.state.value.form?.error)
    }

    @Test
    fun editingARoomOpensItsDataInTheForm() {
        val viewModel = viewModel("admin")
        viewModel.onIntent(RoomsIntent.OpenRoom("r-305"))

        viewModel.onIntent(RoomsIntent.EditRoom("r-305"))

        val state = viewModel.state.value
        assertNull(state.openRoomId)
        assertEquals(RoomForm(roomId = "r-305", numberText = "305", floorText = "3", roomTypeId = "double", active = false), state.form)
        assertEquals(listOf("double"), state.selectableTypes.map { it.id })
    }

    @Test
    fun withoutActiveTypesTheAdministratorIsSentToCreateOne() = runTest {
        types.types.value = listOf(roomType("old", "Sencilla", active = false))
        val viewModel = viewModel("admin")

        viewModel.onIntent(RoomsIntent.AddRoom)
        viewModel.onIntent(RoomsIntent.ManageTypes)

        assertTrue(viewModel.state.value.needsTypes)
        assertNull(viewModel.state.value.form)
        assertEquals(RoomsEffect.NavigateToRoomTypes, viewModel.effects.first())
    }

    @Test
    fun aBoardThatCannotBeReadSaysSoAndRetries() {
        rooms.readFailure = IllegalStateException("PERMISSION_DENIED")
        val viewModel = viewModel()
        assertTrue(viewModel.state.value.loadFailed)

        rooms.readFailure = null
        viewModel.onIntent(RoomsIntent.Retry)

        assertFalse(viewModel.state.value.loadFailed)
        assertEquals(3, viewModel.state.value.board.rooms.size)
    }

    // ---- M12: the guest on the board (RF-HAB-04) and the check-in without a reservation (decision 3A)

    @Test
    fun receptionSeesTheGuestAndOpensTheStayFromTheBoard() = runTest {
        users.save(employee("reception", "Carlos Gómez", area = UserArea.RECEPTION))
        rooms.rooms.value = rooms.rooms.value.map { if (it.id == "r-101") it.copy(occupancy = Occupancy.OCCUPIED, stayReservationId = "pedro") else it }
        reservations.reservations.value += reservation("pedro", roomId = "r-101", checkIn = "2026-11-21", checkOut = "2026-11-23", roomNumber = 101, guestName = "Pedro Ruiz")
            .copy(state = ReservationState.CHECKED_IN)
        val viewModel = viewModel("reception")

        assertEquals("Pedro Ruiz", viewModel.state.value.board.roomOf("r-101")?.stay?.guestName)
        viewModel.onIntent(RoomsIntent.OpenStay("pedro"))

        assertEquals(RoomsEffect.NavigateToStay("pedro"), viewModel.effects.first())
    }

    @Test
    fun onlyReceptionAndTheAdministratorsStartACheckInInADisponibleRoom() = runTest {
        val employee = viewModel("ana")
        employee.onIntent(RoomsIntent.Proceed("r-205", RoomMainAction.WalkIn))
        assertNull(employee.state.value.actionOf("r-205"))

        val admin = viewModel("admin")
        assertEquals(RoomMainAction.MarkClean, admin.state.value.actionOf("r-204"), "the 204 is still to be cleaned")
        admin.onIntent(RoomsIntent.OpenRoom("r-205"))
        admin.onIntent(RoomsIntent.Proceed("r-205", RoomMainAction.WalkIn))

        assertEquals(RoomsEffect.NavigateToWalkIn("r-205"), admin.effects.first())
        assertNull(admin.state.value.openRoomId)
    }

    // ---- Redesign of 2026-12-26: the main button leads to what comes next

    private fun RoomsState.actionOf(roomId: String): RoomMainAction? = board.mainActionOf(board.roomOf(roomId)!!)

    private fun hostPedro(checkOut: String) {
        rooms.rooms.value = rooms.rooms.value.map {
            if (it.id == "r-101") it.copy(occupancy = Occupancy.OCCUPIED, stayReservationId = "pedro", expectedCheckOutDate = day(checkOut)) else it
        }
        reservations.reservations.value += reservation("pedro", roomId = "r-101", checkIn = "2026-12-01", checkOut = checkOut, roomNumber = 101, guestName = "Pedro Ruiz")
            .copy(state = ReservationState.CHECKED_IN)
    }

    @Test
    fun aGuestWhoLeavesTodayIsChargedAndCheckedOutFromTheBoard() = runTest {
        hostPedro(checkOut = "2026-12-03")
        val viewModel = viewModel("admin")

        viewModel.onIntent(RoomsIntent.Proceed("r-101", viewModel.state.value.actionOf("r-101")!!))

        assertEquals(RoomsEffect.NavigateToCheckOut("pedro"), viewModel.effects.first())
        assertEquals(RoomOtherAction.entries, viewModel.state.value.otherActionsOf(viewModel.state.value.board.roomOf("r-101")!!))
    }

    @Test
    fun aGuestWhoStaysOnlyOpensTheStayAndItIsNotRepeatedBelow() = runTest {
        hostPedro(checkOut = "2026-12-05")
        val viewModel = viewModel("admin")

        viewModel.onIntent(RoomsIntent.Proceed("r-101", RoomMainAction.OpenStay("pedro")))

        assertEquals(RoomsEffect.NavigateToStay("pedro"), viewModel.effects.first())
        assertFalse(RoomOtherAction.STAY in viewModel.state.value.otherActionsOf(viewModel.state.value.board.roomOf("r-101")!!))
    }

    @Test
    fun aButtonOfARoomThatChangedMeanwhileDoesNothing() {
        hostPedro(checkOut = "2026-12-05")
        val viewModel = viewModel("admin")
        viewModel.onIntent(RoomsIntent.OpenRoom("r-101"))

        viewModel.onIntent(RoomsIntent.Proceed("r-101", RoomMainAction.CheckOut("pedro", owes = true)))

        assertEquals("r-101", viewModel.state.value.openRoomId, "it did not leave the room")
    }

    @Test
    fun housekeepingOpensTheirCleaningAndNothingOfTheOthers() = runTest {
        users.save(employee("rosa", "Rosa Díaz", area = UserArea.HOUSEKEEPING))
        tasks.tasks.value = listOf(cleaning("t-1", roomId = "r-204"), damageTask("t-2", roomId = "r-205"))
        val viewModel = viewModel("rosa")

        assertNull(viewModel.state.value.actionOf("r-205"), "the damages are of maintenance")
        viewModel.onIntent(RoomsIntent.Proceed("r-204", RoomMainAction.OpenCleaning("t-1")))

        assertEquals(RoomsEffect.NavigateToTask("t-1"), viewModel.effects.first())
    }

    @Test
    fun theCorrectionOfTheCleaningIsOnlyOfTheAdministratorsAndNeverRepeatsTheMainButton() {
        val admin = viewModel("admin").state.value
        assertNull(admin.housekeepingCorrectionOf(admin.board.roomOf("r-204")!!), "marking clean is its main button")
        assertEquals(Housekeeping.DIRTY, admin.housekeepingCorrectionOf(admin.board.roomOf("r-205")!!))

        tasks.tasks.value = listOf(cleaning("t-1", roomId = "r-204"))
        val withTask = viewModel("admin").state.value
        assertEquals(RoomMainAction.OpenCleaning("t-1"), withTask.actionOf("r-204"))
        assertEquals(Housekeeping.CLEAN, withTask.housekeepingCorrectionOf(withTask.board.roomOf("r-204")!!))

        val employee = viewModel("ana").state.value
        assertNull(employee.housekeepingCorrectionOf(employee.board.roomOf("r-205")!!))
    }

    @Test
    fun besideTheBoardTheDetailStaysOpenWhileSomethingIsDoneWithTheRoom() = runTest {
        val viewModel = viewModel("admin")
        viewModel.onIntent(RoomsIntent.PlaceDetail(beside = true))
        viewModel.onIntent(RoomsIntent.OpenRoom("r-204"))

        viewModel.onIntent(RoomsIntent.ReportDamage("r-204"))
        assertEquals("r-204", viewModel.state.value.openRoomId)

        viewModel.onIntent(RoomsIntent.Proceed("r-204", RoomMainAction.MarkClean))
        assertEquals(RoomsEffect.Marked(204, Housekeeping.CLEAN), viewModel.effects.first())
        assertEquals("r-204", viewModel.state.value.openRoomId)
    }

    @Test
    fun anyEmployeeReportsADamageOfAnActiveRoomFromItsDetail() {
        val viewModel = viewModel()
        viewModel.onIntent(RoomsIntent.OpenRoom("r-204"))

        viewModel.onIntent(RoomsIntent.ReportDamage("r-204"))

        assertEquals(204, viewModel.state.value.reportRoomNumber)
        assertNull(viewModel.state.value.openRoomId)
        viewModel.onIntent(RoomsIntent.CloseReport)
        assertNull(viewModel.state.value.reportRoomNumber)
    }

    @Test
    fun anInactiveRoomHasNoDamagesToReport() {
        val viewModel = viewModel(userId = "admin")

        viewModel.onIntent(RoomsIntent.ReportDamage("r-305"))

        assertNull(viewModel.state.value.reportRoomNumber)
    }

    @Test
    fun onlyAnAdministratorOpensTheHistoryOfARoom() = runTest {
        val employee = viewModel()
        employee.onIntent(RoomsIntent.OpenRoom("r-101"))
        employee.onIntent(RoomsIntent.OpenHistory("r-101"))
        assertEquals("r-101", employee.state.value.openRoomId)

        val admin = viewModel("admin")
        admin.onIntent(RoomsIntent.OpenRoom("r-101"))
        admin.onIntent(RoomsIntent.OpenHistory("r-101"))

        assertEquals(RoomsEffect.NavigateToHistory("r-101"), admin.effects.first())
        assertNull(admin.state.value.openRoomId)
    }

    @Test
    fun anyEmployeeRegistersAnObjectFoundInAnActiveRoom() {
        val viewModel = viewModel()
        viewModel.onIntent(RoomsIntent.RegisterLostItem("r-305"))
        assertNull(viewModel.state.value.lostItemRoomNumber)

        viewModel.onIntent(RoomsIntent.OpenRoom("r-101"))
        viewModel.onIntent(RoomsIntent.RegisterLostItem("r-101"))

        assertEquals(101, viewModel.state.value.lostItemRoomNumber)
        assertNull(viewModel.state.value.openRoomId)
    }

    @Test
    fun markingCleanARoomWithAPendingCleaningConfirmsBeforeCancellingIt() = runTest {
        rooms.cleanings.value = listOf(cleaningTask("t-1", "r-204", TaskType.DEPARTURE, "reception"))
        val viewModel = viewModel(userId = "admin")
        viewModel.onIntent(RoomsIntent.OpenRoom("r-204"))

        viewModel.onIntent(RoomsIntent.MarkHousekeeping("r-204", Housekeeping.CLEAN))

        assertEquals("r-204", viewModel.state.value.confirmingCleanRoomId)
        assertEquals("r-204", viewModel.state.value.openRoomId, "the detail stays open while asking")

        viewModel.onIntent(RoomsIntent.ConfirmClean)

        assertNull(viewModel.state.value.confirmingCleanRoomId)
        assertEquals(Housekeeping.CLEAN, rooms.rooms.value.single { it.id == "r-204" }.housekeeping)
        assertEquals(TaskState.CANCELLED, rooms.cleanings.value.single().state)
        assertEquals(RoomsEffect.Marked(204, Housekeeping.CLEAN), viewModel.effects.first())
    }

    @Test
    fun aCleaningThatIsNotConfirmedLeavesTheRoomAsItWas() {
        rooms.cleanings.value = listOf(cleaningTask("t-1", "r-204", TaskType.DEPARTURE, "reception"))
        val viewModel = viewModel(userId = "admin")

        viewModel.onIntent(RoomsIntent.MarkHousekeeping("r-204", Housekeeping.CLEAN))
        viewModel.onIntent(RoomsIntent.DismissClean)

        assertNull(viewModel.state.value.confirmingCleanRoomId)
        assertEquals(Housekeeping.DIRTY, rooms.rooms.value.single { it.id == "r-204" }.housekeeping)
        assertEquals(TaskState.PENDING, rooms.cleanings.value.single().state)
    }
}
