package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.fakes.roomActivity
import com.peakdevcol.project.hotelmanagement.fakes.FakeProductRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveLowStockUseCase
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.AppSection
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentReadError
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadDayMoneyUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveHotelDayUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObservePendingCollectionUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRoomBoardUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskBoardUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTodayReservationsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveWhoIsWorkingUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAttendanceRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCashClosingRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeOrderRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakePaymentRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakePaymentTotalsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomBlockRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTeamAttendanceRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.bogotaInstant
import com.peakdevcol.project.hotelmanagement.fakes.bogotaRecord
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.order
import com.peakdevcol.project.hotelmanagement.fakes.payment
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.ui.home.HomeEffect
import com.peakdevcol.project.hotelmanagement.ui.home.HomeIntent
import com.peakdevcol.project.hotelmanagement.ui.home.HomeViewModel
import com.peakdevcol.project.hotelmanagement.ui.home.MoneyLoad
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.ui.home.PendingMatter
import com.peakdevcol.project.hotelmanagement.ui.tasks.TasksRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** RF-EMP-08 with decisions 1A and 2A of 2026-12-10. */
class HomeViewModelTest : MainDispatcherTest() {
    private val now = Instant.parse(bogotaInstant("2026-12-10 10:00"))
    private val clock = object : Clock {
        override fun now() = now
    }
    private val users = FakeUserRepository(
        employee("admin", "Laura Méndez", UserType.ADMIN, area = UserArea.MANAGEMENT),
        employee("ana", "Ana Rojas"),
    )
    private val rooms = FakeRoomRepository(room("r-101", 101), room("r-204", 204).copy(occupancy = Occupancy.OCCUPIED))
    private val reservations = FakeReservationRepository()
    private val tasks = FakeRoomTaskRepository(nights = reservations.nights)
    private val settings = FakeSettingsRepository()
    private val team = FakeTeamAttendanceRepository(FakeAttendanceRepository(bogotaRecord("e1", "ana", "2026-12-10 06:00")))
    private val orders = FakeOrderRepository().apply { openOrders.value = listOf(order("o1")) }
    private val payments = FakePaymentRepository(payment("p1", bogotaInstant("2026-12-10 07:00"), tipAmount = 500))
    private val totals = FakePaymentTotalsRepository(payments)
    private val products = FakeProductRepository(
        InventoryProduct(id = "beer", name = "Cerveza", unitPrice = 6_000, categoryId = "drinks", tracksStock = true, stockQuantity = 50, lowStockThreshold = 10),
    )

    private fun viewModel(): HomeViewModel {
        val auth = FakeAuthRepository(userId = "admin")
        return HomeViewModel(
            observeHotelDay = ObserveHotelDayUseCase(
                observeRoomBoard = ObserveRoomBoardUseCase(auth, users, users, rooms, FakeRoomTypeRepository(), roomActivity(reservations, tasks, orders), FakeRoomBlockRepository(), settings, clock),
                observeTodayReservations = ObserveTodayReservationsUseCase(reservations, rooms, settings, clock),
                observeTaskBoard = ObserveTaskBoardUseCase(auth, users, users, rooms, tasks, settings, tasks, reservations, clock),
                observeWhoIsWorking = ObserveWhoIsWorkingUseCase(auth, users, users, team, settings),
                observePendingCollection = ObservePendingCollectionUseCase(orders),
            ),
            loadDayMoney = LoadDayMoneyUseCase(settings, totals, FakeCashClosingRepository(), clock),
            observeLowStock = ObserveLowStockUseCase(auth, users, products),
            clock = clock,
            minuteTicks = MutableStateFlow(now),
        ).also { it.state.shown() }
    }

    @Test
    fun showsTheHotelTodayLive() {
        val viewModel = viewModel()

        val day = viewModel.state.value.today!!
        assertEquals(mapOf(RoomStatus.AVAILABLE to 1, RoomStatus.OCCUPIED to 1), day.roomsByStatus)
        assertEquals(1, day.workingNow)
        assertEquals(1, day.pendingCollection.inProgressCount)

        rooms.rooms.value = rooms.rooms.value.map { it.copy(occupancy = Occupancy.OCCUPIED) }

        assertEquals(mapOf(RoomStatus.OCCUPIED to 2), viewModel.state.value.today!!.roomsByStatus)
    }

    @Test
    fun theMoneyIsReadWhenThePanelComesIntoView() {
        val viewModel = viewModel()
        assertEquals(MoneyLoad.Loading, viewModel.state.value.money)

        viewModel.onIntent(HomeIntent.Shown)

        val money = assertIs<MoneyLoad.Loaded>(viewModel.state.value.money).money
        assertEquals(3_500 + 500L, money.today.received)
        assertEquals(1, money.cash.unclosedPayments)
    }

    @Test
    fun withoutConnectionTheMoneySaysSoAndCanBeReadAgain() {
        val viewModel = viewModel()
        totals.failure = PaymentReadError.NoConnection

        viewModel.onIntent(HomeIntent.Shown)
        assertEquals(MoneyLoad.Failed, viewModel.state.value.money)

        totals.failure = null
        viewModel.onIntent(HomeIntent.RetryMoney)
        assertIs<MoneyLoad.Loaded>(viewModel.state.value.money)
    }

    @Test
    fun aFailedReadingAfterAGoodOneKeepsTheFigures() {
        val viewModel = viewModel()
        viewModel.onIntent(HomeIntent.Shown)
        totals.failure = PaymentReadError.NoConnection

        viewModel.onIntent(HomeIntent.Shown)

        assertIs<MoneyLoad.Loaded>(viewModel.state.value.money)
    }

    @Test
    fun aFailedListenerShowsTheErrorAndCanBeRetried() {
        orders.openOrdersFailure = IllegalStateException("offline")
        val viewModel = viewModel()
        assertTrue(viewModel.state.value.loadFailed)

        orders.openOrdersFailure = null
        viewModel.onIntent(HomeIntent.RetryLoad)

        assertEquals(false, viewModel.state.value.loadFailed)
        assertEquals(1, viewModel.state.value.today!!.pendingCollection.inProgressCount)
    }

    @Test
    fun touchingAFigureOpensItsSection() = runTest {
        val viewModel = viewModel()

        viewModel.onIntent(HomeIntent.OpenSection(AppSection.ROOMS))

        assertEquals(HomeEffect.OpenSection(AppSection.ROOMS), viewModel.effects.first())
    }

    // ---- "Por atender"

    private val urgent = damageTask("urgent", roomId = "r-101", priority = TaskPriority.URGENT)

    @Test
    fun withNothingWaitingThereIsNothingToAttend() {
        assertEquals(emptyList(), viewModel().state.value.pendingMatters)
    }

    @Test
    fun gathersWhatWaitsWithTheUrgentFirst() {
        payments.payments += payment("p0", bogotaInstant("2026-12-09 07:00"))
        products.products.value = products.products.value.map { it.copy(stockQuantity = 10) }
        tasks.tasks.value = listOf(urgent)
        val viewModel = viewModel()
        viewModel.onIntent(HomeIntent.Shown)

        val matters = viewModel.state.value.pendingMatters

        assertEquals(101, assertIs<PendingMatter.UrgentTask>(matters.first()).listing.roomNumber)
        assertEquals(listOf(PendingMatter.UnclosedCash(lastClosingAt = null), PendingMatter.LowStock(1)), matters.drop(1))
    }

    @Test
    fun severalUrgentTasksAreOneMatterThatOpensOnlyThem() = runTest {
        tasks.tasks.value = listOf(urgent, urgent.copy(id = "other"))
        val viewModel = viewModel()
        assertEquals(listOf<PendingMatter>(PendingMatter.UrgentTasks(2)), viewModel.state.value.pendingMatters)

        viewModel.onIntent(HomeIntent.Attend(PendingMatter.UrgentTasks(2)))

        assertEquals(HomeEffect.OpenTasks(TasksRequest.Urgent), viewModel.effects.first())
    }

    @Test
    fun aFreeUrgentTaskIsAssignedAndOneWithSomeoneIsOpened() = runTest {
        val viewModel = viewModel()

        viewModel.onIntent(HomeIntent.Attend(PendingMatter.UrgentTask(TaskListing(urgent, 101, assignedToName = null))))
        assertEquals(HomeEffect.OpenTasks(TasksRequest.Assign("urgent")), viewModel.effects.first())

        viewModel.onIntent(HomeIntent.Attend(PendingMatter.UrgentTask(TaskListing(urgent.copy(assignedTo = "carlos"), 101, "Carlos Pérez"))))
        assertEquals(HomeEffect.OpenTasks(TasksRequest.Detail("urgent")), viewModel.effects.first())
    }

    @Test
    fun theUnclosedCashOpensTheClosingAndTheExitsTheirReview() = runTest {
        val viewModel = viewModel()

        viewModel.onIntent(HomeIntent.Attend(PendingMatter.UnclosedCash(lastClosingAt = null)))
        assertEquals(HomeEffect.OpenCashClosing, viewModel.effects.first())

        viewModel.onIntent(HomeIntent.Attend(PendingMatter.ForgottenExits(2)))
        assertEquals(HomeEffect.OpenSection(AppSection.ATTENDANCE_REVIEW), viewModel.effects.first())
    }

    // ---- RF-INV-10

    @Test
    fun warnsOfTheProductsWithLowStockUntilAnEntryArrives() {
        val viewModel = viewModel()
        assertEquals(0, viewModel.state.value.lowStockCount)

        products.products.value = products.products.value.map { it.copy(stockQuantity = 10) }
        assertEquals(1, viewModel.state.value.lowStockCount)

        products.products.value = products.products.value.map { it.copy(stockQuantity = 34) }
        assertEquals(0, viewModel.state.value.lowStockCount)
    }

    @Test
    fun theWarningOpensTheInventoryFiltered() = runTest {
        val viewModel = viewModel()

        viewModel.onIntent(HomeIntent.Attend(PendingMatter.LowStock(3)))

        assertEquals(HomeEffect.OpenLowStock, viewModel.effects.first())
    }
}
