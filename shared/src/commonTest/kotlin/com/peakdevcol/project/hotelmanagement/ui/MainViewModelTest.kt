package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.fakes.FakeProductRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveLowStockUseCase
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.fakes.FakeCleaningRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.DepartureCleaningPlanner
import com.peakdevcol.project.hotelmanagement.domain.model.AppEnvironment
import com.peakdevcol.project.hotelmanagement.domain.model.AppSection
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDestination
import com.peakdevcol.project.hotelmanagement.domain.model.OrderState
import com.peakdevcol.project.hotelmanagement.domain.model.PendingAddition
import com.peakdevcol.project.hotelmanagement.domain.model.Product
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.DismissRejectedAdditionsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LogOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveAccessUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObservePendingOrderCountUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRejectedAdditionsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReconcilePendingAdditionsUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeOrderRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakePendingAdditionRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.order
import com.peakdevcol.project.hotelmanagement.ui.main.LogOutDialog
import com.peakdevcol.project.hotelmanagement.ui.main.MainIntent
import com.peakdevcol.project.hotelmanagement.ui.main.MainViewModel
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskAlertsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskBoardUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAlerts
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.technician
import com.peakdevcol.project.hotelmanagement.domain.model.UrgentTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MainViewModelTest : MainDispatcherTest() {
    private var auth = FakeAuthRepository(userId = "uid-1")
    private val orders = FakeOrderRepository()
    private val users = FakeUserRepository(employee("uid-1", "Ana Gómez"), employee("admin", "Juan Felipe", type = UserType.ADMIN))
    private val pendingAdditions = FakePendingAdditionRepository()
    private val rooms = FakeRoomRepository(room("r-305", 305))
    private val tasks = FakeRoomTaskRepository()
    private val products = FakeProductRepository(
        InventoryProduct(id = "beer", name = "Cerveza", unitPrice = 6_000, categoryId = "drinks", tracksStock = true, stockQuantity = 4, lowStockThreshold = 10),
    )

    private fun viewModel(environment: AppEnvironment = AppEnvironment.Production) =
        MainViewModel(
            environment = environment,
            observePendingOrderCount = ObservePendingOrderCountUseCase(auth, orders),
            observeAccess = ObserveAccessUseCase(auth, users),
            observeRejectedAdditions = ObserveRejectedAdditionsUseCase(pendingAdditions),
            reconcilePendingAdditions = ReconcilePendingAdditionsUseCase(orders, pendingAdditions),
            dismissRejectedAdditions = DismissRejectedAdditionsUseCase(pendingAdditions),
            logOut = LogOutUseCase(auth, orders, pendingAdditions),
            observeTaskAlerts = ObserveTaskAlertsUseCase(auth, users, ObserveTaskBoardUseCase(auth, users, users, rooms, tasks, FakeSettingsRepository(), tasks, FakeReservationRepository())),
            observeLowStock = ObserveLowStockUseCase(auth, users, products),
        ).also { it.state.shown() }

    // RNF-19: the version tells a tester they are on the development project.
    @Test
    fun showsTheEnvironmentItWasBuiltFor() {
        assertEquals(AppEnvironment.Development, viewModel(AppEnvironment.Development).state.value.environment)
        assertEquals(AppEnvironment.Production, viewModel(AppEnvironment.Production).state.value.environment)
    }

    @Test
    fun showsHowManyOrdersWaitToBeSent() {
        val viewModel = viewModel()
        assertEquals(0, viewModel.state.value.pendingOrderCount)

        orders.pendingOrders.value = mapOf("uid-1" to 3)

        assertEquals(3, viewModel.state.value.pendingOrderCount)
    }

    @Test
    fun loggingOutAsksForConfirmationFirst() {
        val viewModel = viewModel()

        viewModel.onIntent(MainIntent.LogOutClick)

        assertEquals(LogOutDialog.Confirmation, viewModel.state.value.logOutDialog)
        assertEquals("uid-1", auth.currentUserId())
    }

    @Test
    fun confirmingClosesTheSession() {
        val viewModel = viewModel()
        viewModel.onIntent(MainIntent.LogOutClick)

        viewModel.onIntent(MainIntent.LogOutConfirm)

        assertNull(auth.currentUserId())
        assertNull(viewModel.state.value.logOutDialog)
    }

    @Test
    fun dismissingKeepsTheSession() {
        val viewModel = viewModel()
        viewModel.onIntent(MainIntent.LogOutClick)

        viewModel.onIntent(MainIntent.LogOutDialogDismiss)

        assertNull(viewModel.state.value.logOutDialog)
        assertEquals("uid-1", auth.currentUserId())
    }

    @Test
    fun pendingOrdersBlockTheLogOutWithAWarning() {
        orders.pendingOrders.value = mapOf("uid-1" to 1)
        val viewModel = viewModel()

        viewModel.onIntent(MainIntent.LogOutClick)

        assertEquals(LogOutDialog.PendingOrders, viewModel.state.value.logOutDialog)
    }

    @Test
    fun anOrderThatBecomesPendingAfterTheConfirmationStillBlocks() {
        val viewModel = viewModel()
        viewModel.onIntent(MainIntent.LogOutClick)
        orders.pendingOrders.value = mapOf("uid-1" to 1)

        viewModel.onIntent(MainIntent.LogOutConfirm)

        assertEquals(LogOutDialog.PendingOrders, viewModel.state.value.logOutDialog)
        assertEquals("uid-1", auth.currentUserId())
    }

    @Test
    fun theAppWorksWhenThePendingOrdersCannotBeRead() {
        orders.pendingOrdersFailure = IllegalStateException("permission denied")

        assertEquals(0, viewModel().state.value.pendingOrderCount)
    }

    private val soda = Product(id = "3", name = "Coca-Cola", unitPrice = 3_000, quantity = 1, lineId = "added-offline")
    private val addedOffline = PendingAddition("addition-1", "order-1", OrderDestination.Table(3), listOf(soda))

    @Test
    fun warnsAboutTheProductsTheServerDidNotAdd() {
        pendingAdditions.additions.value = listOf(addedOffline)
        orders.openOrders.value = listOf(order("order-1", state = OrderState.CLOSED))

        val rejected = viewModel().state.value.rejectedAdditions.single()

        assertEquals(OrderDestination.Table(3), rejected.destination)
        assertEquals(listOf(soda), rejected.products)
    }

    @Test
    fun saysNothingWhenTheServerAddedTheProducts() {
        pendingAdditions.additions.value = listOf(addedOffline)
        orders.openOrders.value = listOf(order("order-1", products = listOf(soda)))

        assertTrue(viewModel().state.value.rejectedAdditions.isEmpty())
        assertTrue(pendingAdditions.additions.value.isEmpty())
    }

    @Test
    fun theWarningIsShownOnlyUntilTheEmployeeReadsIt() {
        pendingAdditions.additions.value = listOf(addedOffline.copy(rejected = true))
        val viewModel = viewModel()
        assertEquals(1, viewModel.state.value.rejectedAdditions.size)

        viewModel.onIntent(MainIntent.RejectedAdditionsRead)

        assertTrue(viewModel.state.value.rejectedAdditions.isEmpty())
        assertTrue(pendingAdditions.additions.value.isEmpty())
    }

    @Test
    fun productsWaitingToBeSentAlsoBlockTheLogOut() {
        pendingAdditions.additions.value = listOf(addedOffline)
        orders.openOrders.value = listOf(order("order-1", products = listOf(soda), isPendingToSend = true))
        val viewModel = viewModel()
        viewModel.onIntent(MainIntent.LogOutClick)

        viewModel.onIntent(MainIntent.LogOutConfirm)

        assertEquals(LogOutDialog.PendingOrders, viewModel.state.value.logOutDialog)
        assertEquals("uid-1", auth.currentUserId())
    }

    @Test
    fun theNavigationShowsWhatTheRoleAllows() {
        val employeeState = viewModel().state.value
        assertEquals("Ana Gómez", employeeState.employee?.fullName)
        assertEquals(listOf(AppSection.ORDERS, AppSection.ROOMS, AppSection.ATTENDANCE), employeeState.navigation?.sections)

        auth = FakeAuthRepository(userId = "admin")

        val sections = viewModel().state.value.navigation?.sections.orEmpty()
        assertTrue(AppSection.EMPLOYEES in sections)
        assertTrue(AppSection.INVENTORY in sections)
    }

    @Test
    fun maintenanceIsWarnedOfUrgentTasksAndCountsWhatWaitsForIt() {
        users.save(technician("uid-1", "Ana Gómez"))
        val viewModel = viewModel()
        assertEquals(TaskAlerts(), viewModel.state.value.taskAlerts)

        tasks.tasks.value = listOf(damageTask("urgent", priority = TaskPriority.URGENT), damageTask("normal", roomId = "r-305"))

        assertEquals(TaskAlerts(urgentNotStarted = 1, needingAttention = 2, onlyUrgent = UrgentTask("urgent", 305)), viewModel.state.value.taskAlerts)
        assertEquals(2, viewModel.state.value.badgeOf(AppSection.TASKS))
        assertEquals(0, viewModel.state.value.badgeOf(AppSection.ROOMS))
    }

    @Test
    fun theCounterOfTasksIsRedUntilTheUrgentOneIsStarted() {
        users.save(technician("uid-1", "Ana Gómez"))
        val viewModel = viewModel()
        val urgent = damageTask("urgent", priority = TaskPriority.URGENT)

        tasks.tasks.value = listOf(urgent, damageTask("normal"))
        assertTrue(viewModel.state.value.isBadgeUrgent(AppSection.TASKS))
        assertFalse(viewModel.state.value.isBadgeUrgent(AppSection.ORDERS))

        tasks.tasks.value = listOf(urgent.copy(state = TaskState.IN_PROGRESS, assignedTo = "uid-1"), damageTask("normal"))
        assertFalse(viewModel.state.value.isBadgeUrgent(AppSection.TASKS))
    }

    @Test
    fun severalUrgentTasksAreCountedAndNoneIsNamed() {
        users.save(technician("uid-1", "Ana Gómez"))
        tasks.tasks.value = listOf(damageTask("one", priority = TaskPriority.URGENT), damageTask("two", priority = TaskPriority.URGENT))

        val alerts = viewModel().state.value.taskAlerts

        assertEquals(2, alerts.urgentNotStarted)
        assertNull(alerts.onlyUrgent)
    }

    @Test
    fun aWaiterIsNotWarnedOfTasks() {
        tasks.tasks.value = listOf(damageTask("urgent", priority = TaskPriority.URGENT))

        assertEquals(TaskAlerts(), viewModel().state.value.taskAlerts)
    }

    // ---- RF-INV-10 with decisions 4 and 7A of 2026-12-11

    @Test
    fun anAdministratorSeesTheLowStockOnInventario() {
        auth = FakeAuthRepository(userId = "admin")

        assertEquals(1, viewModel().state.value.badgeOf(AppSection.INVENTORY))
    }

    @Test
    fun anEmployeeWhoIsNotAnAdministratorDoesNotSeeTheLowStock() {
        assertEquals(0, viewModel().state.value.badgeOf(AppSection.INVENTORY))
        assertEquals(0, products.trackedProductListens)
    }
}
