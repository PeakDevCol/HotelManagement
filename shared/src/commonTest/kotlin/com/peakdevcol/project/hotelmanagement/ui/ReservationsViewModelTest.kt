package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.ArrivalStep
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyPeriod
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancySpan
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDestination
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationStart
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.usecase.CancelReservationUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.GetReservationContextUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.IsDayPanelHiddenUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadLaterReservationsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadReservationHistoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.MarkNoShowUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveFrontDeskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveOccupancyUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTodayReservationsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveUpcomingReservationsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.PrioritizeTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveDayPanelHiddenUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TaskStepRunner
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeDayPanelPreference
import com.peakdevcol.project.hotelmanagement.fakes.FakeOrderRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.cleaning
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.day
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.order
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.roomType
import com.peakdevcol.project.hotelmanagement.ui.reservations.HistoryLoad
import com.peakdevcol.project.hotelmanagement.ui.reservations.LaterLoad
import com.peakdevcol.project.hotelmanagement.ui.reservations.ReservationsEffect
import com.peakdevcol.project.hotelmanagement.ui.reservations.ReservationsIntent
import com.peakdevcol.project.hotelmanagement.ui.reservations.ReservationsTab
import com.peakdevcol.project.hotelmanagement.ui.reservations.ReservationsViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Decision 2A of M11: "Próximas". */
class ReservationsViewModelTest : MainDispatcherTest() {
    private val reservations = FakeReservationRepository(
        reservation("ana", roomId = "r-204", checkIn = "2026-11-22", checkOut = "2026-11-24", roomNumber = 204, guestName = "Ana María Rojas"),
        reservation("luis", roomId = "r-101", checkIn = "2026-11-25", checkOut = "2026-11-26", roomNumber = 101, guestName = "Luis Pérez"),
        reservation("marta", roomId = "r-305", checkIn = "2026-11-22", checkOut = "2026-11-23", roomNumber = 305, guestName = "Marta Gómez"),
    )

    private val clock = clockAt("2026-11-22T15:00:00Z")
    private val settings = FakeSettingsRepository()
    private val types = FakeRoomTypeRepository(roomType("double", "Doble"))
    private val rooms = FakeRoomRepository(room("r-204", 204), room("r-305", 305).copy(housekeeping = Housekeeping.DIRTY), room("r-101", 101))
    private val users = FakeUserRepository(employee("reception", "Carlos Gómez", area = UserArea.RECEPTION))
    private val auth = FakeAuthRepository("reception")
    private val orders = FakeOrderRepository()
    private val tasks = FakeRoomTaskRepository()
    private val dayPanel = FakeDayPanelPreference()

    private fun viewModel() = ReservationsViewModel(
        observeUpcomingReservations = ObserveUpcomingReservationsUseCase(reservations, settings, clock),
        loadLaterReservations = LoadLaterReservationsUseCase(reservations, settings, clock),
        observeFrontDesk = ObserveFrontDeskUseCase(ObserveTodayReservationsUseCase(reservations, rooms, settings, clock), orders, tasks, tasks),
        loadReservationHistory = LoadReservationHistoryUseCase(reservations, users),
        cancelReservation = CancelReservationUseCase(auth, users, reservations),
        markNoShow = MarkNoShowUseCase(auth, users, reservations, settings, clock),
        observeOccupancy = ObserveOccupancyUseCase(reservations, rooms, types, tasks),
        getReservationContext = GetReservationContextUseCase(auth, users, settings, clock),
        prioritizeTask = PrioritizeTaskUseCase(TaskStepRunner(auth, users, tasks)),
        isDayPanelHidden = IsDayPanelHiddenUseCase(dayPanel),
        saveDayPanelHidden = SaveDayPanelHiddenUseCase(dayPanel),
    ).also { it.state.shown() }

    @Test
    fun theReservationsAreGroupedByArrivalDayAndRoomLive() {
        val viewModel = viewModel()

        val days = viewModel.state.value.arrivalDays
        assertEquals(listOf(day("2026-11-22"), day("2026-11-25")), days.map { it.date })
        assertEquals(listOf("ana", "marta"), days.first().reservations.map { it.id })

        reservations.reservations.value += reservation("new", roomId = "r-102", checkIn = "2026-11-25", checkOut = "2026-11-27", roomNumber = 102)

        assertEquals(listOf("luis", "new"), viewModel.state.value.arrivalDays.last().reservations.map { it.id })
    }

    @Test
    fun theListNarrowsByGuestOrRoom() {
        val viewModel = viewModel()

        viewModel.onIntent(ReservationsIntent.QueryChange("roj"))
        assertEquals(listOf("ana"), viewModel.state.value.arrivalDays.flatMap { it.reservations }.map { it.id })

        viewModel.onIntent(ReservationsIntent.QueryChange("30"))
        assertEquals(listOf("marta"), viewModel.state.value.arrivalDays.flatMap { it.reservations }.map { it.id })

        viewModel.onIntent(ReservationsIntent.QueryChange("nadie"))
        assertTrue(viewModel.state.value.arrivalDays.isEmpty())
    }

    @Test
    fun aReservationOpensAndCloses() {
        val viewModel = viewModel()

        viewModel.onIntent(ReservationsIntent.OpenReservation("luis"))
        assertEquals("Luis Pérez", viewModel.state.value.openReservation?.guestName)

        viewModel.onIntent(ReservationsIntent.CloseReservation)
        assertNull(viewModel.state.value.openReservation)
    }

    @Test
    fun aNewReservationOpensItsScreen() = runTest {
        val viewModel = viewModel()

        viewModel.onIntent(ReservationsIntent.NewReservation)

        assertEquals(ReservationsEffect.NavigateToNewReservation(), viewModel.effects.first())
    }

    @Test
    fun itOpensOnTodayWithTheArrivalsAndTheirRoomAndTheReservationsThatDidNotArrive() {
        reservations.reservations.value += reservation("late", roomId = "r-101", checkIn = "2026-11-20", checkOut = "2026-11-23", roomNumber = 101, guestName = "Pedro Ruiz")
        val viewModel = viewModel()

        val state = viewModel.state.value
        assertEquals(ReservationsTab.TODAY, state.tab)
        assertEquals(listOf("ana", "marta"), state.today?.arrivals?.map { it.reservation.id })
        assertEquals(RoomStatus.DIRTY, state.today?.arrivals?.last()?.roomStatus)
        assertEquals(listOf("late"), state.today?.overdue?.map { it.id })

        viewModel.onIntent(ReservationsIntent.SelectTab(ReservationsTab.UPCOMING))
        assertEquals(ReservationsTab.UPCOMING, viewModel.state.value.tab)
    }

    @Test
    fun theOpenReservationReadsItsHistoryAgainWhenTheScreenComesBack() {
        val viewModel = viewModel()
        viewModel.onIntent(ReservationsIntent.OpenReservation("ana"))

        reservations.events["ana"] = listOf(ReservationEvent(id = "p1", type = ReservationEventType.PAYMENT, by = "reception", amount = 100_000, method = PaymentMethod.CASH))
        viewModel.state.leftAndShownAgain()

        assertEquals(listOf("p1"), assertIs<HistoryLoad.Loaded>(viewModel.state.value.history).history.entries.map { it.event.id })
    }

    @Test
    fun theDetailReadsItsHistoryAndOnlyAnOverdueReservationIsMarkedAsNotArrived() {
        reservations.reservations.value += reservation("late", roomId = "r-101", checkIn = "2026-11-20", checkOut = "2026-11-23", roomNumber = 101, guestName = "Pedro Ruiz")
        val viewModel = viewModel()

        viewModel.onIntent(ReservationsIntent.OpenReservation("ana"))
        assertIs<HistoryLoad.Loaded>(viewModel.state.value.history)
        assertTrue(viewModel.state.value.canChangeOpenReservation)
        assertFalse(viewModel.state.value.canMarkOpenAsNoShow)

        viewModel.onIntent(ReservationsIntent.OpenReservation("late"))
        assertTrue(viewModel.state.value.canMarkOpenAsNoShow)
    }

    @Test
    fun markingAsNotArrivedReleasesTheNightsAndClosesTheDetail() = runTest {
        reservations.reservations.value += reservation("late", roomId = "r-101", checkIn = "2026-11-20", checkOut = "2026-11-23", roomNumber = 101, guestName = "Pedro Ruiz")
        val viewModel = viewModel()
        viewModel.onIntent(ReservationsIntent.OpenReservation("late"))

        viewModel.onIntent(ReservationsIntent.MarkNoShow)

        assertEquals(ReservationsEffect.MarkedNoShow("Pedro Ruiz"), viewModel.effects.first())
        assertNull(viewModel.state.value.openReservation)
        assertEquals(emptyList(), viewModel.state.value.today?.overdue)
    }

    @Test
    fun aCancellationNeedsItsReason() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(ReservationsIntent.OpenReservation("luis"))
        viewModel.onIntent(ReservationsIntent.StartCancel)

        viewModel.onIntent(ReservationsIntent.ConfirmCancel)
        assertEquals(ReservationError.BlankReason, viewModel.state.value.closeError)

        viewModel.onIntent(ReservationsIntent.CancelReasonChange("Cambió de planes"))
        viewModel.onIntent(ReservationsIntent.ConfirmCancel)

        assertEquals(ReservationsEffect.Cancelled("Luis Pérez"), viewModel.effects.first())
        assertEquals(listOf("ana", "marta"), viewModel.state.value.reservations.map { it.id })
    }

    @Test
    fun changingAReservationOpensItsScreen() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(ReservationsIntent.OpenReservation("luis"))

        viewModel.onIntent(ReservationsIntent.ChangeReservation)

        assertEquals(ReservationsEffect.NavigateToChange("luis"), viewModel.effects.first())
        assertNull(viewModel.state.value.openReservationId)
    }

    // ---- RF-RES-04, with decisions 1A and 2A of the third PR of M11

    @Test
    fun theCalendarIsReadOnlyWhenItsTabOpensFromTwoWeeksFromToday() {
        val viewModel = viewModel()
        assertNull(viewModel.state.value.occupancy)

        viewModel.onIntent(ReservationsIntent.SelectTab(ReservationsTab.CALENDAR))

        val state = viewModel.state.value
        assertEquals(OccupancyPeriod(OccupancySpan.TWO_WEEKS, day("2026-11-22")), state.calendarPeriod)
        assertEquals(listOf(101, 204, 305), state.occupancy?.rooms?.map { it.room.number })
        assertEquals(listOf("ana"), state.occupancy?.rooms?.first { it.room.number == 204 }?.reservations?.map { it.id })
    }

    @Test
    fun theArrowsTheSpanAndTodayMoveThePeriod() {
        val viewModel = viewModel()
        viewModel.onIntent(ReservationsIntent.SelectTab(ReservationsTab.CALENDAR))

        viewModel.onIntent(ReservationsIntent.NextPeriod)
        assertEquals(day("2026-12-06"), viewModel.state.value.calendarPeriod?.firstDay)

        viewModel.onIntent(ReservationsIntent.SelectSpan(OccupancySpan.MONTH))
        assertEquals(OccupancyPeriod(OccupancySpan.MONTH, day("2026-12-01")), viewModel.state.value.calendarPeriod)

        viewModel.onIntent(ReservationsIntent.PreviousPeriod)
        assertEquals(day("2026-11-01"), viewModel.state.value.calendarPeriod?.firstDay)

        viewModel.onIntent(ReservationsIntent.CalendarToday)
        assertEquals(OccupancyPeriod(OccupancySpan.MONTH, day("2026-11-01")), viewModel.state.value.calendarPeriod)
    }

    @Test
    fun aBarOfTheCalendarOpensItsReservation() {
        val viewModel = viewModel()
        viewModel.onIntent(ReservationsIntent.SelectTab(ReservationsTab.CALENDAR))

        viewModel.onIntent(ReservationsIntent.OpenReservation("luis"))

        assertEquals("Luis Pérez", viewModel.state.value.openReservation?.guestName)
    }

    @Test
    fun aFreeNightStartsAReservationThereButNotANightThatIsOver() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(ReservationsIntent.SelectTab(ReservationsTab.CALENDAR))

        viewModel.onIntent(ReservationsIntent.ReserveNight("r-101", day("2026-11-21")))
        viewModel.onIntent(ReservationsIntent.ReserveNight("r-101", day("2026-11-23")))

        assertEquals(ReservationsEffect.NavigateToNewReservation(ReservationStart("r-101", day("2026-11-23"))), viewModel.effects.first())
    }

    @Test
    fun aListThatCouldNotBeReadIsRetried() {
        reservations.readFailure = ReservationError.NoConnection
        val viewModel = viewModel()
        assertTrue(viewModel.state.value.loadFailed)

        reservations.readFailure = null
        viewModel.onIntent(ReservationsIntent.Retry)

        assertEquals(3, viewModel.state.value.reservations.size)
    }

    // ---- Decision 4A of the reads plan: only the next 14 days are live

    private fun later(id: String, checkIn: String) =
        reservation(id, roomId = "r-101", checkIn = checkIn, checkOut = day(checkIn).plusDays(1).isoText, roomNumber = 101, guestName = "Huésped $id")

    @Test
    fun aReservationAfterTheLiveDaysIsReadOnlyWhenAskedFor() {
        reservations.reservations.value += later("december", "2026-12-06")
        val viewModel = viewModel()
        assertEquals(listOf("ana", "marta", "luis"), viewModel.state.value.arrivalDays.flatMap { it.reservations }.map { it.id })
        assertTrue(viewModel.state.value.hasMoreLater)
        assertTrue(reservations.confirmedPageReads.isEmpty())

        viewModel.onIntent(ReservationsIntent.LoadLater)

        assertEquals(day("2026-12-06"), viewModel.state.value.arrivalDays.last().date)
        assertFalse(viewModel.state.value.hasMoreLater)
        assertEquals(listOf<Pair<CalendarDate, String?>>(day("2026-12-06") to null), reservations.confirmedPageReads)
    }

    @Test
    fun theLaterReservationsComeTwentyAtATimeAfterTheLastOneRead() {
        reservations.reservations.value += (1..21).map { later("later-" + "$it".padStart(2, '0'), "2026-12-" + "${it + 6}".padStart(2, '0')) }
        val viewModel = viewModel()

        viewModel.onIntent(ReservationsIntent.LoadLater)
        assertEquals(20, viewModel.state.value.later.size)
        assertTrue(viewModel.state.value.hasMoreLater)

        viewModel.onIntent(ReservationsIntent.LoadLater)
        assertEquals("later-21", viewModel.state.value.later.last().id)
        assertFalse(viewModel.state.value.hasMoreLater)
        assertEquals("later-20", reservations.confirmedPageReads.last().second)

        viewModel.onIntent(ReservationsIntent.LoadLater)
        assertEquals(2, reservations.confirmedPageReads.size, "nothing more to read")
    }

    @Test
    fun laterReservationsThatCouldNotBeReadAreAskedForAgain() {
        reservations.reservations.value += later("december", "2026-12-10")
        val viewModel = viewModel()
        reservations.readFailure = ReservationError.NoConnection

        viewModel.onIntent(ReservationsIntent.LoadLater)
        assertEquals(LaterLoad.FAILED, viewModel.state.value.laterLoad)

        reservations.readFailure = null
        viewModel.onIntent(ReservationsIntent.LoadLater)
        assertEquals(listOf("december"), viewModel.state.value.later.map { it.id })
        assertEquals(LaterLoad.IDLE, viewModel.state.value.laterLoad)
    }

    @Test
    fun theUpcomingTabIsEmptyOnlyWhenNothingComesNowNorLater() {
        reservations.reservations.value = listOf(later("december", "2026-12-10"))
        val viewModel = viewModel()
        assertFalse(viewModel.state.value.hasNoUpcoming, "it does not know yet about the later ones")

        viewModel.onIntent(ReservationsIntent.LoadLater)
        assertFalse(viewModel.state.value.hasNoUpcoming)

        reservations.reservations.value = emptyList()
        val empty = viewModel()
        empty.onIntent(ReservationsIntent.LoadLater)
        assertTrue(empty.state.value.hasNoUpcoming)
    }

    @Test
    fun aCancelledLaterReservationLeavesTheList() = runTest {
        reservations.reservations.value += later("december", "2026-12-10")
        val viewModel = viewModel()
        viewModel.onIntent(ReservationsIntent.LoadLater)

        viewModel.onIntent(ReservationsIntent.OpenReservation("december"))
        viewModel.onIntent(ReservationsIntent.StartCancel)
        viewModel.onIntent(ReservationsIntent.CancelReasonChange("El huésped canceló"))
        viewModel.onIntent(ReservationsIntent.ConfirmCancel)

        assertEquals(ReservationsEffect.Cancelled("Huésped december"), viewModel.effects.first())
        assertTrue(viewModel.state.value.later.isEmpty())
    }

    // ---- M12: the check-in (RF-EST-01) and the guests in the hotel (RF-EST-04)

    @Test
    fun aReservationThatArrivesTodayGoesToItsCheckIn() = runTest {
        val viewModel = viewModel()

        viewModel.onIntent(ReservationsIntent.OpenReservation("luis"))
        assertFalse(viewModel.state.value.canCheckInOpen, "Luis arrives on the 25th")

        viewModel.onIntent(ReservationsIntent.OpenReservation("ana"))
        assertTrue(viewModel.state.value.canCheckInOpen)
        viewModel.onIntent(ReservationsIntent.CheckIn)

        assertEquals(ReservationsEffect.NavigateToCheckIn("ana"), viewModel.effects.first())
        assertNull(viewModel.state.value.openReservation)
    }

    @Test
    fun anArrivalOfTodayGoesStraightToItsCheckIn() = runTest {
        val viewModel = viewModel()

        viewModel.onIntent(ReservationsIntent.CheckInArrival("luis"))
        viewModel.onIntent(ReservationsIntent.CheckInArrival("ana"))

        assertEquals(ReservationsEffect.NavigateToCheckIn("ana"), viewModel.effects.first(), "Luis does not arrive today")
        assertNull(viewModel.state.value.openReservation, "the reservation does not open on the way")
    }

    @Test
    fun aGuestInTheHotelOpensTheScreenOfTheStay() = runTest {
        reservations.reservations.value += reservation("pedro", roomId = "r-101", checkIn = "2026-11-21", checkOut = "2026-11-23", roomNumber = 101, guestName = "Pedro Ruiz")
            .copy(state = ReservationState.CHECKED_IN)
        val viewModel = viewModel()
        assertEquals(listOf("pedro"), viewModel.state.value.today?.inHouse?.map { it.id })

        viewModel.onIntent(ReservationsIntent.OpenReservation("pedro"))

        assertEquals(ReservationsEffect.NavigateToStay("pedro"), viewModel.effects.first())
        assertNull(viewModel.state.value.openReservation, "the stay has its own screen")
    }

    // ---- Redesign of 2026-12-26: the panel of the day beside the calendar

    private fun ReservationsViewModel.arrivalStep(id: String) = state.value.today?.arrivals?.first { it.reservation.id == id }?.step

    @Test
    fun anArrivalToARoomToCleanPutsItsCleaningFirst() = runTest {
        tasks.tasks.value = listOf(cleaning("c1", roomId = "r-305"))
        val viewModel = viewModel()
        assertEquals(ArrivalStep.CheckIn, viewModel.arrivalStep("ana"))

        viewModel.onIntent(ReservationsIntent.PrioritizeArrival("ana"))
        viewModel.onIntent(ReservationsIntent.PrioritizeArrival("marta"))

        assertEquals(ReservationsEffect.CleaningPrioritized(305), viewModel.effects.first(), "the room of Ana is ready")
        assertEquals(TaskPriority.URGENT, tasks.tasks.value.single().priority)
        assertEquals(ArrivalStep.Prioritized, viewModel.arrivalStep("marta"))
        assertTrue(viewModel.state.value.prioritizingIds.isEmpty())

        rooms.rooms.value = rooms.rooms.value.map { it.copy(housekeeping = Housekeeping.CLEAN) }
        assertEquals(ArrivalStep.CheckIn, viewModel.arrivalStep("marta"), "the check-in is back once the room is ready")
    }

    @Test
    fun aCleaningThatCouldNotBePutFirstSaysWhy() = runTest {
        tasks.tasks.value = listOf(cleaning("c1", roomId = "r-305"))
        tasks.stepFailure = TaskError.NoConnection
        val viewModel = viewModel()

        viewModel.onIntent(ReservationsIntent.PrioritizeArrival("marta"))

        assertEquals(ReservationsEffect.PrioritizeFailed(TaskError.NoConnection), viewModel.effects.first())
        assertTrue(viewModel.state.value.prioritizingIds.isEmpty())
    }

    @Test
    fun anArrivalToARoomInMaintenanceGoesToChangeItsRoom() = runTest {
        val viewModel = viewModel()

        viewModel.onIntent(ReservationsIntent.ChangeRoomOfArrival("ana"))

        assertEquals(ReservationsEffect.NavigateToChange("ana"), viewModel.effects.first())
    }

    @Test
    fun aDepartureGoesToItsCheckOutWithTheOrdersToTheRoom() = runTest {
        reservations.reservations.value += reservation("pedro", roomId = "r-101", checkIn = "2026-11-21", checkOut = "2026-11-22", roomNumber = 101, rate = 80_000)
            .copy(state = ReservationState.CHECKED_IN)
        orders.openOrders.value = listOf(order("o1", destination = OrderDestination.Room(101)))
        val viewModel = viewModel()
        val today = viewModel.state.value.today!!
        assertEquals(87_000, today.accountOf(today.departures.single()).due)

        viewModel.onIntent(ReservationsIntent.CheckOutDeparture("ana"))
        viewModel.onIntent(ReservationsIntent.CheckOutDeparture("pedro"))

        assertEquals(ReservationsEffect.NavigateToCheckOut("pedro"), viewModel.effects.first(), "Ana has not arrived")
    }

    @Test
    fun theCalendarBesideThePanelShowsAWeekAndTwoWithItHiddenWithoutReadingAgain() {
        val viewModel = viewModel()

        viewModel.onIntent(ReservationsIntent.PlaceCalendar(beside = true))
        assertEquals(OccupancyPeriod(OccupancySpan.WEEK, day("2026-11-22")), viewModel.state.value.calendarPeriod)
        assertEquals(listOf(101, 204, 305), viewModel.state.value.periodOccupancy?.rooms?.map { it.room.number })

        viewModel.onIntent(ReservationsIntent.NextPeriod)
        assertEquals(day("2026-11-29"), viewModel.state.value.periodOccupancy?.period?.firstDay)

        viewModel.onIntent(ReservationsIntent.HideDayPanel(hidden = true))
        assertEquals(OccupancyPeriod(OccupancySpan.TWO_WEEKS, day("2026-11-22")), viewModel.state.value.calendarPeriod)
        assertTrue(dayPanel.isHidden())
        assertTrue(reservations.arrivingReads.isEmpty(), "the weeks from today are the ones the lists already listen to")

        viewModel.onIntent(ReservationsIntent.NextPeriod)
        assertEquals(1, reservations.arrivingReads.size)
    }

    @Test
    fun thePanelStaysAsItWasLeftOnTheDevice() {
        dayPanel.setHidden(true)
        val viewModel = viewModel()

        viewModel.onIntent(ReservationsIntent.PlaceCalendar(beside = true))

        assertTrue(viewModel.state.value.isDayPanelHidden)
        assertEquals(OccupancySpan.TWO_WEEKS, viewModel.state.value.calendarPeriod?.span)
    }

    @Test
    fun theSearchNarrowsTheDayAndTheCalendarAndClosingItClearsIt() {
        val viewModel = viewModel()
        viewModel.onIntent(ReservationsIntent.OpenSearch)

        viewModel.onIntent(ReservationsIntent.QueryChange("marta"))
        assertEquals(listOf("marta"), viewModel.state.value.shownToday?.arrivals?.map { it.reservation.id })

        viewModel.onIntent(ReservationsIntent.CloseSearch)
        assertFalse(viewModel.state.value.isSearching)
        assertEquals(2, viewModel.state.value.shownToday?.arrivals?.size)
    }
}
