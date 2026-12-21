package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.domain.model.DocumentType
import com.peakdevcol.project.hotelmanagement.domain.model.GuestError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationSource
import com.peakdevcol.project.hotelmanagement.domain.model.RoomNight
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.Tax
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.CreateReservationUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FindFreeRoomsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.GetReservationContextUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveGuestUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.GetRecentGuestsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SearchGuestsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.StayPlanner
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeGuestRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTaxRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.day
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.guest
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.roomType
import com.peakdevcol.project.hotelmanagement.ui.reservations.GuestSearch
import com.peakdevcol.project.hotelmanagement.ui.reservations.NewReservationEffect
import com.peakdevcol.project.hotelmanagement.ui.reservations.NewReservationIntent
import com.peakdevcol.project.hotelmanagement.ui.reservations.NewReservationViewModel
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomSearch
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadReservationToChangeUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ModifyReservationUseCase
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationStart
import com.peakdevcol.project.hotelmanagement.ui.reservations.NewReservationArguments
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInPreparer
import com.peakdevcol.project.hotelmanagement.domain.usecase.WalkInUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeCheckInRepository
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.ui.reservations.CheckInFormIntent
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPicker
import com.peakdevcol.project.hotelmanagement.ui.reservations.toOption
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPickerIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** RF-RES-01 to RF-RES-03 in one screen, with decision 5A of M11. */
class NewReservationViewModelTest : MainDispatcherTest() {
    private val clock = clockAt("2026-11-22T15:00:00Z")
    private val settings = FakeSettingsRepository()
    private val taxes = FakeTaxRepository(Tax("vat", "IVA", rate = 1_900))
    private val types = FakeRoomTypeRepository(roomType("double", "Doble", capacity = 2, baseRate = 119_000, taxId = "vat"), roomType("suite", "Suite", capacity = 4, baseRate = 600_000))
    private val rooms = FakeRoomRepository(room("r-204", 204), room("r-101", 101, roomTypeId = "suite"))
    private val reservations = FakeReservationRepository()
    private val ana = guest("g-ana", "Ana María Rojas").copy(documentType = DocumentType.CC, documentNumber = "1020304")
    private val guests = FakeGuestRepository(ana)
    private val users = FakeUserRepository(employee("admin", "Laura Méndez", UserType.ADMIN), employee("reception", "Carlos Gómez", area = UserArea.RECEPTION))

    // 2026-11-22 and 2026-11-24, as the date picker gives them.
    private val nov22 = day("2026-11-22").epochDay
    private val nov24 = day("2026-11-24").epochDay

    private val checkIns = FakeCheckInRepository(reservations, rooms, guests)

    private fun viewModel(
        userId: String = "reception",
        reservationId: String? = null,
        start: ReservationStart? = null,
        walkIn: Boolean = false,
        walkInRoomId: String? = null,
        roomSearchDelay: Duration = Duration.ZERO,
    ): NewReservationViewModel {
        val auth = FakeAuthRepository(userId)
        val planner = StayPlanner(rooms, types, taxes, reservations, settings, clock)
        return NewReservationViewModel(
            arguments = NewReservationArguments(reservationId, start, walkIn, walkInRoomId),
            getReservationContext = GetReservationContextUseCase(auth, users, settings, clock),
            findFreeRooms = FindFreeRoomsUseCase(rooms, types, taxes, reservations, settings, clock),
            searchGuests = SearchGuestsUseCase(guests),
            getRecentGuests = GetRecentGuestsUseCase(guests),
            saveGuest = SaveGuestUseCase(auth, guests),
            createReservation = CreateReservationUseCase(auth, users, planner, reservations),
            loadReservationToChange = LoadReservationToChangeUseCase(reservations, guests),
            modifyReservation = ModifyReservationUseCase(auth, users, planner, reservations),
            walkInGuest = WalkInUseCase(CheckInPreparer(auth, users, guests), planner, settings, checkIns, clock),
            guestSearchDelay = Duration.ZERO,
            roomSearchDelay = roomSearchDelay,
        )
    }

    private fun NewReservationViewModel.chooseStayRoomAndGuest() {
        onIntent(NewReservationIntent.DatesChosen(nov22, nov24))
        onIntent(NewReservationIntent.SelectRoom("r-204"))
        onIntent(NewReservationIntent.GuestQueryChange("ana"))
        onIntent(NewReservationIntent.SelectGuest("g-ana"))
    }

    @Test
    fun itStartsOnTheOperationalDayWithoutDaysChosen() {
        val state = viewModel().state.value

        assertFalse(state.isStarting)
        assertEquals(day("2026-11-22"), state.today)
        assertNull(state.stay)
        assertEquals(RoomSearch.NotAsked, state.roomSearch)
    }

    @Test
    fun choosingTheDaysFindsTheFreeRoomsAndMorePeopleNarrowThem() {
        val viewModel = viewModel()

        viewModel.onIntent(NewReservationIntent.DatesChosen(nov22, nov24))
        assertEquals(Stay(day("2026-11-22"), day("2026-11-24")), viewModel.state.value.stay)
        assertEquals(listOf(101, 204), viewModel.state.value.availableRooms.map { it.room.number })

        viewModel.onIntent(NewReservationIntent.SelectRoom("r-204"))
        viewModel.onIntent(NewReservationIntent.AdultsChange(3))

        assertEquals(listOf(101), viewModel.state.value.availableRooms.map { it.room.number })
        assertNull(viewModel.state.value.roomId, "the double no longer takes everyone")
    }

    @Test
    fun thePeopleNarrowTheFreeRoomsWithoutReadingAgain() {
        val viewModel = viewModel()
        viewModel.onIntent(NewReservationIntent.DatesChosen(nov22, nov24))
        assertEquals(1, reservations.nightReads)

        viewModel.onIntent(NewReservationIntent.AdultsChange(3))
        assertEquals(listOf(101), viewModel.state.value.availableRooms.map { it.room.number })
        viewModel.onIntent(NewReservationIntent.AdultsChange(2))
        viewModel.onIntent(NewReservationIntent.ChildrenChange(1))
        viewModel.onIntent(NewReservationIntent.ChildrenChange(0))

        assertEquals(listOf(101, 204), viewModel.state.value.availableRooms.map { it.room.number })
        assertEquals(1, reservations.nightReads, "the days did not change")
    }

    @Test
    fun theRoomSelectorOpensOnTheFreeRoomsAndChoosingOneClosesIt() {
        val viewModel = viewModel()
        viewModel.onIntent(NewReservationIntent.RoomPickerChange(RoomPickerIntent.Open))
        assertNull(viewModel.state.value.roomPicker, "without days there is nothing to choose")

        viewModel.onIntent(NewReservationIntent.DatesChosen(nov22, nov24))
        viewModel.onIntent(NewReservationIntent.RoomPickerChange(RoomPickerIntent.Open))
        viewModel.onIntent(NewReservationIntent.RoomPickerChange(RoomPickerIntent.TypeSelect("double")))
        viewModel.onIntent(NewReservationIntent.RoomPickerChange(RoomPickerIntent.QueryChange("2")))

        val open = viewModel.state.value
        assertEquals(RoomPicker(query = "2", typeId = "double"), open.roomPicker)
        assertEquals(listOf(204), open.roomPicker!!.narrow(open.availableRooms.map { it.toOption() }).map { it.number })

        viewModel.onIntent(NewReservationIntent.SelectRoom("r-204"))

        assertEquals("r-204", viewModel.state.value.roomId)
        assertNull(viewModel.state.value.roomPicker)
    }

    @Test
    fun closingTheRoomSelectorKeepsTheChosenRoom() {
        val viewModel = viewModel()
        viewModel.chooseStayRoomAndGuest()
        viewModel.onIntent(NewReservationIntent.RoomPickerChange(RoomPickerIntent.Open))

        viewModel.onIntent(NewReservationIntent.RoomPickerChange(RoomPickerIntent.Dismiss))

        assertNull(viewModel.state.value.roomPicker)
        assertEquals("r-204", viewModel.state.value.roomId)
    }

    @Test
    fun theSummaryHasTheNightsTheTaxAndTheTotal() {
        val viewModel = viewModel()

        viewModel.chooseStayRoomAndGuest()

        val price = viewModel.state.value.price!!
        assertEquals(238_000, price.total)
        assertEquals(38_000, price.taxAmount)
        assertTrue(viewModel.state.value.canReserve)
    }

    @Test
    fun receptionReservesAtTheBaseRateAndTheScreenSaysSo() = runTest {
        val viewModel = viewModel()
        viewModel.chooseStayRoomAndGuest()
        viewModel.onIntent(NewReservationIntent.SourceSelect(ReservationSource.WHATSAPP))
        viewModel.onIntent(NewReservationIntent.RateChange("100000"))

        viewModel.onIntent(NewReservationIntent.Reserve)

        assertEquals(NewReservationEffect.Reserved("Ana María Rojas", 204), viewModel.effects.first())
        val made = reservations.reservations.value.single()
        assertEquals(listOf(119_000L, 119_000L), made.nightlyRates, "the rate typed is only taken from an administrator")
        assertEquals(ReservationSource.WHATSAPP, made.source)
    }

    @Test
    fun anAdministratorReservesAtTheRateTyped() = runTest {
        val viewModel = viewModel("admin")
        viewModel.chooseStayRoomAndGuest()
        assertEquals("119000", viewModel.state.value.rateText)

        viewModel.onIntent(NewReservationIntent.RateChange("$ 100.000"))
        viewModel.onIntent(NewReservationIntent.Reserve)

        assertIs<NewReservationEffect.Reserved>(viewModel.effects.first())
        assertEquals(listOf(100_000L, 100_000L), reservations.reservations.value.single().nightlyRates)
    }

    @Test
    fun aNightTakenMeanwhileIsNamedAndTheRoomsAreSearchedAgain() {
        val viewModel = viewModel()
        viewModel.chooseStayRoomAndGuest()
        reservations.nightTakenMeanwhile = RoomNight("r-204", day("2026-11-23"), reservationId = "other", arrival = true)

        viewModel.onIntent(NewReservationIntent.Reserve)

        val state = viewModel.state.value
        assertEquals(ReservationError.NightsTaken(listOf(day("2026-11-23"))), state.error)
        assertEquals(listOf(101), state.availableRooms.map { it.room.number })
        assertNull(state.roomId)
        assertFalse(state.canReserve)
    }

    @Test
    fun aGuestIsFoundByNameOrDocument() {
        val viewModel = viewModel()

        viewModel.onIntent(NewReservationIntent.GuestQueryChange("1.020.304"))
        assertEquals(listOf("g-ana"), (viewModel.state.value.guestSearch as GuestSearch.Found).guests.map { it.id })

        viewModel.onIntent(NewReservationIntent.GuestQueryChange(""))
        assertEquals(GuestSearch.Idle, viewModel.state.value.guestSearch)
    }

    @Test
    fun beforeTypingTheLastGuestsAreShownAndOneIsChosenWithATap() {
        val viewModel = viewModel()
        assertEquals(listOf("g-ana"), viewModel.state.value.recentGuests.map { it.id })

        viewModel.onIntent(NewReservationIntent.SelectGuest("g-ana"))

        assertEquals("g-ana", viewModel.state.value.guest?.id)
    }

    @Test
    fun aNewGuestStartsFromWhatWasTypedAndIsChosenOnceSaved() {
        val viewModel = viewModel()
        viewModel.onIntent(NewReservationIntent.GuestQueryChange("Pedro Pérez"))

        viewModel.onIntent(NewReservationIntent.NewGuest)
        assertEquals("Pedro Pérez", viewModel.state.value.guestForm?.fullName)

        viewModel.onIntent(NewReservationIntent.SaveGuest)
        assertEquals(GuestError.InvalidPhone, viewModel.state.value.guestForm?.error)

        viewModel.onIntent(NewReservationIntent.GuestPhoneChange("310 555 1234"))
        viewModel.onIntent(NewReservationIntent.SaveGuest)

        val state = viewModel.state.value
        assertNull(state.guestForm)
        assertEquals("Pedro Pérez", state.guest?.fullName)
        assertEquals("", state.guestQuery)
    }

    @Test
    fun aDocumentTypedToSearchStartsTheNewGuestWithIt() {
        val viewModel = viewModel()
        viewModel.onIntent(NewReservationIntent.GuestQueryChange("80123456"))

        viewModel.onIntent(NewReservationIntent.NewGuest)

        assertEquals("80123456", viewModel.state.value.guestForm?.documentNumber)
        assertEquals("", viewModel.state.value.guestForm?.fullName)
    }

    @Test
    fun theDataOfTheChosenGuestIsCompletedAndARepeatedDocumentIsSaid() {
        guests.guests.value += guest("g-luis", "Luis Pérez").copy(documentType = DocumentType.CC, documentNumber = "7654321")
        val viewModel = viewModel()
        viewModel.chooseStayRoomAndGuest()

        viewModel.onIntent(NewReservationIntent.EditGuest)
        viewModel.onIntent(NewReservationIntent.DocumentNumberChange("7654321"))
        viewModel.onIntent(NewReservationIntent.SaveGuest)
        assertEquals(GuestError.DuplicateDocument, viewModel.state.value.guestForm?.error)

        viewModel.onIntent(NewReservationIntent.DocumentNumberChange("1020304"))
        viewModel.onIntent(NewReservationIntent.EmailChange("ana@correo.com"))
        viewModel.onIntent(NewReservationIntent.SaveGuest)

        assertNull(viewModel.state.value.guestForm)
        assertEquals("ana@correo.com", viewModel.state.value.guest?.email)
    }

    // ---- RF-RES-05: the same screen changes a reservation

    private fun anaReserved() = reservation("ana-res", roomId = "r-204", checkIn = "2026-11-22", checkOut = "2026-11-24", roomNumber = 204, rate = 100_000)
        .copy(guestId = "g-ana", guestName = ana.fullName)

    @Test
    fun aChangeStartsFromTheReservationWithItsGuestFixedAndItsRoomFree() {
        reservations.reservations.value += anaReserved()
        reservations.nights.value += anaReserved().roomNights

        val viewModel = viewModel(reservationId = "ana-res")

        val state = viewModel.state.value
        assertTrue(state.isChange)
        assertEquals(Stay(day("2026-11-22"), day("2026-11-24")), state.stay)
        assertEquals("r-204", state.roomId, "its own nights count as free")
        assertEquals(100_000, state.nightlyRate, "the same type keeps the rate of the reservation")
        assertEquals("Ana María Rojas", state.guest?.fullName)

        viewModel.onIntent(NewReservationIntent.ChangeGuest)
        assertEquals("Ana María Rojas", viewModel.state.value.guest?.fullName, "the guest does not change")
    }

    @Test
    fun savingTheChangeMovesTheNightsAndSaysSo() = runTest {
        reservations.reservations.value += anaReserved()
        reservations.nights.value += anaReserved().roomNights
        val viewModel = viewModel(reservationId = "ana-res")

        viewModel.onIntent(NewReservationIntent.DatesChosen(day("2026-11-23").epochDay, day("2026-11-26").epochDay))
        viewModel.onIntent(NewReservationIntent.SelectRoom("r-204"))
        viewModel.onIntent(NewReservationIntent.Reserve)

        assertEquals(NewReservationEffect.Changed("Ana María Rojas", 204), viewModel.effects.first())
        val changed = reservations.reservations.value.single { it.id == "ana-res" }
        assertEquals(listOf(100_000L, 100_000L, 100_000L), changed.nightlyRates)
        assertEquals(listOf("2026-11-23", "2026-11-24", "2026-11-25"), reservations.nights.value.filter { it.reservationId == "ana-res" }.map { it.date.isoText })
    }

    @Test
    fun aReservationThatIsNoLongerConfirmedIsNotOpenedForAChange() {
        reservations.reservations.value += anaReserved().copy(state = ReservationState.CANCELLED)

        val state = viewModel(reservationId = "ana-res").state.value

        assertEquals(ReservationError.Changed, state.loadError)
        assertFalse(state.isChange)
    }

    // ---- Decision 1A of the third PR of M11: from a free night of the calendar

    @Test
    fun aFreeNightOfTheCalendarStartsWithThatRoomAndThatNight() {
        val viewModel = viewModel("admin", start = ReservationStart("r-101", day("2026-11-23")))

        val state = viewModel.state.value
        assertEquals(Stay(day("2026-11-23"), day("2026-11-24")), state.stay)
        assertEquals("r-101", state.roomId)
        assertEquals("600000", state.rateText, "an administrator sees the rate of the room chosen for them")
        assertEquals(600_000, state.price?.total)
    }

    @Test
    fun aNightThatIsOverStartsFromNothing() {
        val state = viewModel(start = ReservationStart("r-101", day("2026-11-20"))).state.value

        assertNull(state.stay)
        assertNull(state.roomId)
    }

    @Test
    fun choosingTheSameDocumentTypeAgainLeavesItEmpty() {
        val viewModel = viewModel()
        viewModel.onIntent(NewReservationIntent.NewGuest)

        viewModel.onIntent(NewReservationIntent.DocumentTypeSelect(DocumentType.CC))
        viewModel.onIntent(NewReservationIntent.DocumentTypeSelect(DocumentType.CC))

        assertNull(viewModel.state.value.guestForm?.documentType)
    }

    // ---- RF-EST-02 with decision 3A of M12: "Llega ahora"

    @Test
    fun fromABoardRoomTheStayStartsTodayInThatRoomForOneNight() {
        val state = viewModel(walkIn = true, walkInRoomId = "r-204").state.value

        assertTrue(state.walkIn)
        assertEquals(Stay(day("2026-11-22"), day("2026-11-23")), state.stay)
        assertEquals("r-204", state.roomId)
    }

    @Test
    fun theNightsAreCountedFromToday() {
        val viewModel = viewModel()
        viewModel.onIntent(NewReservationIntent.WalkInChange(true))

        viewModel.onIntent(NewReservationIntent.NightsChange(3))

        assertEquals(Stay(day("2026-11-22"), day("2026-11-25")), viewModel.state.value.stay)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun aRunOfTapsOnTheNightsSearchesOnceAfterThePauseWithTheLastRoomsInSight() {
        val scheduler = TestCoroutineScheduler()
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
        val viewModel = viewModel(walkIn = true, walkInRoomId = "r-204", roomSearchDelay = 400.milliseconds)
        assertEquals(1, reservations.nightReads)

        viewModel.onIntent(NewReservationIntent.NightsChange(2))
        viewModel.onIntent(NewReservationIntent.NightsChange(3))
        viewModel.onIntent(NewReservationIntent.NightsChange(4))
        scheduler.advanceTimeBy(399.milliseconds)

        val searching = viewModel.state.value
        assertEquals(1, reservations.nightReads, "no read before the pause")
        assertEquals(RoomSearch.Searching, searching.roomSearch)
        assertEquals(listOf(101, 204), searching.listedRooms.map { it.room.number })
        assertEquals(emptyList(), searching.availableRooms, "nothing is chosen until the new days are read")
        assertEquals("r-204", searching.roomId)

        scheduler.advanceUntilIdle()

        val found = viewModel.state.value
        assertEquals(2, reservations.nightReads)
        assertEquals(Stay(day("2026-11-22"), day("2026-11-26")), found.stay)
        assertTrue(found.roomSearch is RoomSearch.Found)
        assertEquals(listOf(101, 204), found.availableRooms.map { it.room.number })
        assertEquals("r-204", found.roomId)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun morePeopleDuringASearchLeaveTheChosenRoomToItsResult() {
        val scheduler = TestCoroutineScheduler()
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
        val viewModel = viewModel(walkIn = true, walkInRoomId = "r-204", roomSearchDelay = 400.milliseconds)

        viewModel.onIntent(NewReservationIntent.NightsChange(2))
        viewModel.onIntent(NewReservationIntent.AdultsChange(3))
        assertEquals("r-204", viewModel.state.value.roomId)
        assertEquals(listOf(101), viewModel.state.value.listedRooms.map { it.room.number })

        scheduler.advanceUntilIdle()

        assertNull(viewModel.state.value.roomId, "the double does not take three")
        assertEquals(listOf(101), viewModel.state.value.availableRooms.map { it.room.number })
    }

    @Test
    fun onlyAnAdministratorSeesTheRoomsStillToBeCleanedAndGivesAReason() {
        rooms.rooms.value = rooms.rooms.value.map { if (it.id == "r-101") it.copy(housekeeping = Housekeeping.DIRTY) else it }

        assertEquals(listOf(204), viewModel(walkIn = true).state.value.availableRooms.map { it.room.number })

        val admin = viewModel("admin", walkIn = true)
        assertEquals(listOf(101, 204), admin.state.value.availableRooms.map { it.room.number })
        admin.onIntent(NewReservationIntent.SelectRoom("r-101"))
        assertTrue(admin.state.value.needsHandoverReason)
    }

    @Test
    fun theGuestOfAWalkInBringsTheFormOfTheCheckInWithOneCompanionPerPerson() {
        val viewModel = viewModel(walkIn = true, walkInRoomId = "r-204")
        viewModel.onIntent(NewReservationIntent.AdultsChange(2))
        viewModel.onIntent(NewReservationIntent.GuestQueryChange("ana"))
        viewModel.onIntent(NewReservationIntent.SelectGuest("g-ana"))

        val form = viewModel.state.value.checkInForm
        assertEquals("1020304", form.documentNumber, "what the guest already gave comes filled")
        assertEquals(listOf(true), form.companions.map { it.adult })

        viewModel.onIntent(NewReservationIntent.ChildrenChange(1))
        assertEquals(listOf(true, false), viewModel.state.value.checkInForm.companions.map { it.adult })
    }

    @Test
    fun aWalkInIsCheckedInAndTheScreenSaysSo() = runTest {
        val viewModel = viewModel(walkIn = true, walkInRoomId = "r-204")
        viewModel.onIntent(NewReservationIntent.GuestQueryChange("ana"))
        viewModel.onIntent(NewReservationIntent.SelectGuest("g-ana"))

        viewModel.onIntent(NewReservationIntent.Reserve)
        assertEquals(ReservationError.NoDataConsent, viewModel.state.value.error, "the authorization of the data is required")

        viewModel.onIntent(NewReservationIntent.CheckInFormChange(CheckInFormIntent.DataConsentChange(true)))
        viewModel.onIntent(NewReservationIntent.Reserve)

        val checkedIn = reservations.reservations.value.single()
        assertEquals(NewReservationEffect.CheckedIn(checkedIn.id, "Ana María Rojas", 204), viewModel.effects.first(), "the stay opens next with its payment (decision 5A of 2026-12-12)")
        assertEquals(ReservationState.CHECKED_IN, checkedIn.state)
    }
}
