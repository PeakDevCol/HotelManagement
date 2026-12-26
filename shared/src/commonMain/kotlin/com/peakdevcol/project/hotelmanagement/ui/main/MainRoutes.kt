package com.peakdevcol.project.hotelmanagement.ui.main

import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.peakdevcol.project.hotelmanagement.domain.model.AppSection
import com.peakdevcol.project.hotelmanagement.ui.reservations.StayOpening
import kotlinx.serialization.Serializable

/** RF-EMP-08: the panel of the administrators (decision 1A of 2026-12-10). */
@Serializable
data object HomeRoute

@Serializable
data object OrdersRoute

@Serializable
data class OrderDetailRoute(val orderId: String)

@Serializable
data object NewOrderRoute

@Serializable
data class AddProductsRoute(val orderId: String)

@Serializable
data object RoomsRoute

@Serializable
data object RoomTypesRoute

@Serializable
data object ReservationsRoute

/**
 * A reservation from nothing, or from a free night of the calendar: [roomId] and [checkIn]
 * (`2026-11-22`). With [walkIn], the guest arrives now, in [roomId] if given (decision 3A of M12).
 */
@Serializable
data class NewReservationRoute(val roomId: String? = null, val checkIn: String? = null, val walkIn: Boolean = false)

/** RF-EST-01: the check-in of a reservation that arrives today. */
@Serializable
data class CheckInRoute(val reservationId: String)

/** Decision 2A of M12: a stay in the hotel, with its payments and its check-out. */
@Serializable
data class StayRoute(val reservationId: String, val chargeArrival: Boolean = false, val checkOut: Boolean = false) {
    val opening: StayOpening
        get() = when {
            chargeArrival -> StayOpening.ARRIVAL_CHARGE
            checkOut -> StayOpening.CHECK_OUT
            else -> StayOpening.DETAIL
        }
}

/** RF-RES-05: the screen of a new reservation, changing this one. */
@Serializable
data class ChangeReservationRoute(val reservationId: String)

/** RF-TAR-01: the tasks of the rooms (decision 2A of M14). */
@Serializable
data object TasksRoute

/** RF-LIM-07: the forgotten objects (decision 2A of the third PR of M15). */
@Serializable
data object LostItemsRoute

@Serializable
data object AttendanceRoute

@Serializable
data object SchedulesRoute

@Serializable
data object AttendanceReviewRoute

/** RF-MAN-06, RF-TAR-08 and RF-TAR-09: plans, history and reports (decision 1A of the fifth PR of M14). */
@Serializable
data object MaintenanceRoute

/** RF-TAR-09 for cleaning (decision 1A of the fourth PR of M15). */
@Serializable
data object CleaningReportsRoute

/** RF-TAR-08: the history of one room, from the board or from "Mantenimiento". */
@Serializable
data class RoomHistoryRoute(val roomId: String)

/** The hours of one employee in the period that "Marcaciones" shows. */
@Serializable
data class EmployeeAttendanceRoute(val employeeId: String)

@Serializable
data object BalanceRoute

@Serializable
data object CashClosingRoute

/** [lowStockOnly] opens it on the products with low stock, from the warning of the panel Inicio (RF-INV-10). */
@Serializable
data class InventoryRoute(val lowStockOnly: Boolean = false)

/** A null id opens the form to create a product. */
@Serializable
data class ProductFormRoute(val productId: String? = null)

@Serializable
data object CategoriesRoute

@Serializable
data object TaxesRoute

@Serializable
data object EmployeesRoute

/** A null id opens the form to create an employee. */
@Serializable
data class EmployeeFormRoute(val employeeId: String? = null)

@Serializable
data object SettingsRoute

@Serializable
data object HotelZoneRoute

@Serializable
data object DevicesRoute

/** RF-LIM-04: the lists of the cleanings, from Configuración. */
@Serializable
data object ChecklistsRoute

/** "Más" of the phone: who is logged in, the sections that are not in the bar and logging out. */
@Serializable
data object MoreRoute

fun AppSection.route(): Any = when (this) {
    AppSection.HOME -> HomeRoute
    AppSection.ORDERS -> OrdersRoute
    AppSection.ROOMS -> RoomsRoute
    AppSection.RESERVATIONS -> ReservationsRoute
    AppSection.TASKS -> TasksRoute
    AppSection.LOST_ITEMS -> LostItemsRoute
    AppSection.ATTENDANCE -> AttendanceRoute
    AppSection.BALANCE -> BalanceRoute
    AppSection.SCHEDULES -> SchedulesRoute
    AppSection.ATTENDANCE_REVIEW -> AttendanceReviewRoute
    AppSection.MAINTENANCE -> MaintenanceRoute
    AppSection.CLEANING_REPORTS -> CleaningReportsRoute
    AppSection.INVENTORY -> InventoryRoute()
    AppSection.EMPLOYEES -> EmployeesRoute
    AppSection.SETTINGS -> SettingsRoute
}

/** The section a screen belongs to, so the navigation marks it. Null for "Más". */
fun NavDestination.section(): AppSection? = when {
    hasRoute(HomeRoute::class) -> AppSection.HOME
    hasRoute(OrdersRoute::class) || hasRoute(OrderDetailRoute::class) ||
        hasRoute(NewOrderRoute::class) || hasRoute(AddProductsRoute::class) -> AppSection.ORDERS
    hasRoute(RoomsRoute::class) || hasRoute(RoomTypesRoute::class) -> AppSection.ROOMS
    hasRoute(ReservationsRoute::class) || hasRoute(NewReservationRoute::class) || hasRoute(ChangeReservationRoute::class) ||
        hasRoute(CheckInRoute::class) || hasRoute(StayRoute::class) -> AppSection.RESERVATIONS
    hasRoute(TasksRoute::class) -> AppSection.TASKS
    hasRoute(LostItemsRoute::class) -> AppSection.LOST_ITEMS
    hasRoute(AttendanceRoute::class) -> AppSection.ATTENDANCE
    hasRoute(BalanceRoute::class) || hasRoute(CashClosingRoute::class) -> AppSection.BALANCE
    hasRoute(SchedulesRoute::class) -> AppSection.SCHEDULES
    hasRoute(AttendanceReviewRoute::class) || hasRoute(EmployeeAttendanceRoute::class) -> AppSection.ATTENDANCE_REVIEW
    hasRoute(MaintenanceRoute::class) || hasRoute(RoomHistoryRoute::class) -> AppSection.MAINTENANCE
    hasRoute(CleaningReportsRoute::class) -> AppSection.CLEANING_REPORTS
    hasRoute(InventoryRoute::class) || hasRoute(ProductFormRoute::class) ||
        hasRoute(CategoriesRoute::class) || hasRoute(TaxesRoute::class) -> AppSection.INVENTORY
    hasRoute(EmployeesRoute::class) || hasRoute(EmployeeFormRoute::class) -> AppSection.EMPLOYEES
    hasRoute(SettingsRoute::class) || hasRoute(HotelZoneRoute::class) || hasRoute(DevicesRoute::class) || hasRoute(ChecklistsRoute::class) -> AppSection.SETTINGS
    else -> null
}

/** The screens the navigation leads to. The rest open from them, without the bottom bar of the phone. */
fun NavDestination.isSectionStart(): Boolean =
    hasRoute(HomeRoute::class) || hasRoute(OrdersRoute::class) || hasRoute(RoomsRoute::class) || hasRoute(ReservationsRoute::class) ||
        hasRoute(TasksRoute::class) || hasRoute(LostItemsRoute::class) || hasRoute(AttendanceRoute::class) || hasRoute(BalanceRoute::class) ||
        hasRoute(SchedulesRoute::class) || hasRoute(AttendanceReviewRoute::class) || hasRoute(MaintenanceRoute::class) || hasRoute(CleaningReportsRoute::class) || hasRoute(InventoryRoute::class) ||
        hasRoute(EmployeesRoute::class) || hasRoute(SettingsRoute::class) || hasRoute(MoreRoute::class)
