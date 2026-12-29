package com.peakdevcol.project.hotelmanagement.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomDetailCard
import com.peakdevcol.project.hotelmanagement.domain.model.RoomAccount
import com.peakdevcol.project.hotelmanagement.domain.model.CleaningOutcome
import com.peakdevcol.project.hotelmanagement.domain.model.EndedCleaning
import com.peakdevcol.project.hotelmanagement.ui.reservations.LaterLoad
import com.peakdevcol.project.hotelmanagement.domain.model.toEmployee
import com.peakdevcol.project.hotelmanagement.ui.inventory.StockSheetKind
import com.peakdevcol.project.hotelmanagement.ui.inventory.StockSheetFields
import com.peakdevcol.project.hotelmanagement.ui.inventory.StockSheet
import com.peakdevcol.project.hotelmanagement.ui.inventory.ProductStockState
import com.peakdevcol.project.hotelmanagement.ui.inventory.ProductStockContent
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAlerts
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovementType
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovementEntry
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovement
import com.peakdevcol.project.hotelmanagement.domain.model.StockHistory
import androidx.compose.foundation.background
import com.peakdevcol.project.hotelmanagement.domain.model.CashStatus
import com.peakdevcol.project.hotelmanagement.domain.model.DayMoney
import com.peakdevcol.project.hotelmanagement.domain.model.HotelDaySources
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentTotals
import com.peakdevcol.project.hotelmanagement.ui.home.HomeContent
import com.peakdevcol.project.hotelmanagement.ui.home.HomeState
import com.peakdevcol.project.hotelmanagement.ui.home.MoneyLoad
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.peakdevcol.project.hotelmanagement.domain.model.AppEnvironment
import com.peakdevcol.project.hotelmanagement.domain.model.AttendanceData
import com.peakdevcol.project.hotelmanagement.domain.model.AttendanceError
import com.peakdevcol.project.hotelmanagement.domain.model.AttendancePeriod
import com.peakdevcol.project.hotelmanagement.domain.model.AttendanceRecord
import com.peakdevcol.project.hotelmanagement.domain.model.AuthorizedDevice
import com.peakdevcol.project.hotelmanagement.domain.model.BackupSummary
import com.peakdevcol.project.hotelmanagement.domain.model.BalanceFilter
import com.peakdevcol.project.hotelmanagement.domain.model.BalancePeriod
import com.peakdevcol.project.hotelmanagement.domain.model.BalanceReport
import com.peakdevcol.project.hotelmanagement.domain.model.BalanceSummary
import com.peakdevcol.project.hotelmanagement.domain.model.BalanceTotals
import com.peakdevcol.project.hotelmanagement.domain.model.BoardRoom
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.CashClosing
import com.peakdevcol.project.hotelmanagement.domain.model.CashClosingDraft
import com.peakdevcol.project.hotelmanagement.domain.model.CashClosingOverview
import com.peakdevcol.project.hotelmanagement.domain.model.CashClosingType
import com.peakdevcol.project.hotelmanagement.domain.model.CatalogGroup
import com.peakdevcol.project.hotelmanagement.domain.model.Category
import com.peakdevcol.project.hotelmanagement.domain.model.Correction
import com.peakdevcol.project.hotelmanagement.domain.model.CorrectionError
import com.peakdevcol.project.hotelmanagement.domain.model.CorrectionKind
import com.peakdevcol.project.hotelmanagement.domain.model.DaySales
import com.peakdevcol.project.hotelmanagement.domain.model.EmployeeSales
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettingsDetail
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.Inventory
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryError
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.Mark
import com.peakdevcol.project.hotelmanagement.domain.model.MarkDelivery
import com.peakdevcol.project.hotelmanagement.domain.model.MarkKind
import com.peakdevcol.project.hotelmanagement.domain.model.MarkOutcome
import com.peakdevcol.project.hotelmanagement.domain.model.MarkSource
import com.peakdevcol.project.hotelmanagement.domain.model.MethodSales
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.OpenEntry
import com.peakdevcol.project.hotelmanagement.domain.model.OrderAction
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDestination
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDetail
import com.peakdevcol.project.hotelmanagement.domain.model.OrderEvent
import com.peakdevcol.project.hotelmanagement.domain.model.OrderEventType
import com.peakdevcol.project.hotelmanagement.domain.model.OrderListing
import com.peakdevcol.project.hotelmanagement.domain.model.OrderState
import com.peakdevcol.project.hotelmanagement.domain.model.Payment
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.domain.model.OrderOwnerFilter
import com.peakdevcol.project.hotelmanagement.domain.model.OrderFilter
import com.peakdevcol.project.hotelmanagement.domain.model.PendingCollection
import com.peakdevcol.project.hotelmanagement.domain.model.Product
import com.peakdevcol.project.hotelmanagement.domain.model.ProductSales
import com.peakdevcol.project.hotelmanagement.domain.model.ProductSelection
import com.peakdevcol.project.hotelmanagement.domain.model.ReportError
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBoard
import com.peakdevcol.project.hotelmanagement.domain.model.RoomError
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.RoomType
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTypeCatalog
import com.peakdevcol.project.hotelmanagement.domain.model.Tax
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.byStartDay
import com.peakdevcol.project.hotelmanagement.domain.model.navigationFor
import com.peakdevcol.project.hotelmanagement.domain.model.report
import com.peakdevcol.project.hotelmanagement.domain.model.weekDays
import com.peakdevcol.project.hotelmanagement.domain.usecase.ScheduleDay
import com.peakdevcol.project.hotelmanagement.domain.usecase.ScheduledShift
import com.peakdevcol.project.hotelmanagement.domain.usecase.WorkingEntry
import com.peakdevcol.project.hotelmanagement.fakes.bogotaInstant
import com.peakdevcol.project.hotelmanagement.fakes.bogotaRecord
import com.peakdevcol.project.hotelmanagement.fakes.order
import com.peakdevcol.project.hotelmanagement.fakes.phoneMark
import com.peakdevcol.project.hotelmanagement.fakes.shift
import com.peakdevcol.project.hotelmanagement.ui.addorder.AddOrderContent
import com.peakdevcol.project.hotelmanagement.ui.addorder.AddOrderState
import com.peakdevcol.project.hotelmanagement.ui.addorder.AddProductsContent
import com.peakdevcol.project.hotelmanagement.ui.addorder.AddProductsState
import com.peakdevcol.project.hotelmanagement.ui.addorder.ProductPickerState
import com.peakdevcol.project.hotelmanagement.ui.attendance.AttendanceContent
import com.peakdevcol.project.hotelmanagement.ui.attendance.AttendanceState
import com.peakdevcol.project.hotelmanagement.ui.attendance.MarkResult
import com.peakdevcol.project.hotelmanagement.ui.attendance.PhoneMarking
import com.peakdevcol.project.hotelmanagement.ui.attendance.ReceptionMarkingState
import com.peakdevcol.project.hotelmanagement.ui.attendance.ReceptionResult
import com.peakdevcol.project.hotelmanagement.ui.attendance.WhoIsWorkingState
import com.peakdevcol.project.hotelmanagement.ui.attendancereview.AttendanceReviewContent
import com.peakdevcol.project.hotelmanagement.ui.attendancereview.AttendanceReviewState
import com.peakdevcol.project.hotelmanagement.ui.attendancereview.EditorForm
import com.peakdevcol.project.hotelmanagement.ui.attendancereview.EmployeeAttendanceContent
import com.peakdevcol.project.hotelmanagement.ui.attendancereview.RecordEditor
import com.peakdevcol.project.hotelmanagement.ui.attendancereview.RecordEditorFields
import com.peakdevcol.project.hotelmanagement.ui.attendancereview.ReviewTab
import com.peakdevcol.project.hotelmanagement.ui.balance.BalanceContent
import com.peakdevcol.project.hotelmanagement.ui.balance.BalanceState
import com.peakdevcol.project.hotelmanagement.ui.balance.CashClosingContent
import com.peakdevcol.project.hotelmanagement.ui.balance.CashClosingState
import com.peakdevcol.project.hotelmanagement.ui.currentorders.ChargeFields
import com.peakdevcol.project.hotelmanagement.ui.currentorders.ChargeForm
import com.peakdevcol.project.hotelmanagement.ui.currentorders.CurrentOrdersContent
import com.peakdevcol.project.hotelmanagement.ui.currentorders.CurrentOrdersState
import com.peakdevcol.project.hotelmanagement.ui.currentorders.OrderDetailContent
import com.peakdevcol.project.hotelmanagement.ui.currentorders.OrderDetailState
import com.peakdevcol.project.hotelmanagement.ui.currentorders.TipChoice
import com.peakdevcol.project.hotelmanagement.ui.designsystem.FRAME_TAG
import com.peakdevcol.project.hotelmanagement.ui.designsystem.LayoutFrame
import com.peakdevcol.project.hotelmanagement.ui.designsystem.assertNothingSpills
import com.peakdevcol.project.hotelmanagement.ui.designsystem.saveSnapshotIfAsked
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.devices.DevicesContent
import com.peakdevcol.project.hotelmanagement.ui.devices.DevicesState
import com.peakdevcol.project.hotelmanagement.ui.employees.EmployeeFormContent
import com.peakdevcol.project.hotelmanagement.ui.employees.EmployeeFormState
import com.peakdevcol.project.hotelmanagement.ui.employees.EmployeesContent
import com.peakdevcol.project.hotelmanagement.ui.employees.EmployeesState
import com.peakdevcol.project.hotelmanagement.ui.employees.OpenEmployee
import com.peakdevcol.project.hotelmanagement.ui.hotelzone.HotelZoneContent
import com.peakdevcol.project.hotelmanagement.ui.hotelzone.HotelZoneState
import com.peakdevcol.project.hotelmanagement.ui.inventory.CategoriesContent
import com.peakdevcol.project.hotelmanagement.ui.inventory.CategoriesState
import com.peakdevcol.project.hotelmanagement.ui.inventory.InventoryContent
import com.peakdevcol.project.hotelmanagement.ui.inventory.InventoryState
import com.peakdevcol.project.hotelmanagement.ui.inventory.OpenProduct
import com.peakdevcol.project.hotelmanagement.ui.inventory.ProductFormContent
import com.peakdevcol.project.hotelmanagement.ui.inventory.ProductFormState
import com.peakdevcol.project.hotelmanagement.ui.inventory.TaxesContent
import com.peakdevcol.project.hotelmanagement.ui.inventory.TaxesState
import com.peakdevcol.project.hotelmanagement.ui.login.LoginContent
import com.peakdevcol.project.hotelmanagement.ui.login.LoginMessage
import com.peakdevcol.project.hotelmanagement.ui.login.LoginState
import com.peakdevcol.project.hotelmanagement.ui.main.DaysRangePicker
import com.peakdevcol.project.hotelmanagement.ui.main.LocalAppMessages
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import com.peakdevcol.project.hotelmanagement.ui.main.MainState
import com.peakdevcol.project.hotelmanagement.ui.main.MoreScreen
import com.peakdevcol.project.hotelmanagement.ui.main.rememberAppMessages
import com.peakdevcol.project.hotelmanagement.ui.main.rememberDaysRangePickerState
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomDetailFields
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomForm
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomFormFields
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomTypeForm
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomTypeFormFields
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomTypesContent
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomTypesState
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomsContent
import com.peakdevcol.project.hotelmanagement.ui.rooms.RoomsState
import com.peakdevcol.project.hotelmanagement.ui.schedules.SchedulesContent
import com.peakdevcol.project.hotelmanagement.ui.schedules.SchedulesState
import com.peakdevcol.project.hotelmanagement.domain.model.ScheduleError
import com.peakdevcol.project.hotelmanagement.ui.schedules.ShiftFormSheet
import com.peakdevcol.project.hotelmanagement.ui.schedules.ShiftForm
import com.peakdevcol.project.hotelmanagement.ui.settings.SettingsContent
import com.peakdevcol.project.hotelmanagement.ui.settings.SettingsState
import com.peakdevcol.project.hotelmanagement.domain.model.AvailableRoom
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_ROOM_CAPACITY
import com.peakdevcol.project.hotelmanagement.domain.model.DocumentType
import com.peakdevcol.project.hotelmanagement.domain.model.Guest
import com.peakdevcol.project.hotelmanagement.domain.model.GuestError
import com.peakdevcol.project.hotelmanagement.domain.model.Reservation
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationSource
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.ui.reservations.GuestForm
import com.peakdevcol.project.hotelmanagement.ui.reservations.GuestFormFields
import com.peakdevcol.project.hotelmanagement.ui.reservations.GuestSearch
import com.peakdevcol.project.hotelmanagement.ui.reservations.NewReservationContent
import com.peakdevcol.project.hotelmanagement.ui.reservations.NewReservationState
import com.peakdevcol.project.hotelmanagement.ui.reservations.ReservationDetailFields
import com.peakdevcol.project.hotelmanagement.ui.reservations.ReservationsContent
import com.peakdevcol.project.hotelmanagement.ui.reservations.ReservationsState
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomSearch
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationHistory
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationHistoryEntry
import com.peakdevcol.project.hotelmanagement.domain.model.TodayArrival
import com.peakdevcol.project.hotelmanagement.domain.model.TodayReservations
import com.peakdevcol.project.hotelmanagement.domain.model.snapshot
import com.peakdevcol.project.hotelmanagement.ui.reservations.HistoryLoad
import com.peakdevcol.project.hotelmanagement.ui.reservations.ReservationDetailContent
import com.peakdevcol.project.hotelmanagement.ui.reservations.ReservationsTab
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyCalendar
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyPeriod
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancyRoom
import com.peakdevcol.project.hotelmanagement.domain.model.OccupancySpan
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.CompanionFields
import com.peakdevcol.project.hotelmanagement.domain.model.StayCompanion
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInStart
import com.peakdevcol.project.hotelmanagement.ui.reservations.CheckInContent
import com.peakdevcol.project.hotelmanagement.ui.reservations.CheckInForm
import com.peakdevcol.project.hotelmanagement.ui.reservations.CheckInState
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentSource
import com.peakdevcol.project.hotelmanagement.ui.balance.BalanceBreakdown
import com.peakdevcol.project.hotelmanagement.ui.balance.BalanceFiltersSheet
import com.peakdevcol.project.hotelmanagement.ui.reservations.StayPaymentForm
import com.peakdevcol.project.hotelmanagement.ui.reservations.StayDatesForm
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomChangeForm
import com.peakdevcol.project.hotelmanagement.domain.model.StayView
import com.peakdevcol.project.hotelmanagement.ui.reservations.CheckOutForm
import com.peakdevcol.project.hotelmanagement.ui.reservations.RefundForm
import com.peakdevcol.project.hotelmanagement.ui.reservations.StayContent
import com.peakdevcol.project.hotelmanagement.ui.reservations.EarlyCheckOutFields
import com.peakdevcol.project.hotelmanagement.ui.reservations.RefundFields
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomChangeFields
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomChangeFooter
import com.peakdevcol.project.hotelmanagement.ui.reservations.StayIntent
import com.peakdevcol.project.hotelmanagement.ui.reservations.StaySheets
import com.peakdevcol.project.hotelmanagement.ui.reservations.StayDatesFields
import com.peakdevcol.project.hotelmanagement.ui.reservations.WithoutChargeFields
import com.peakdevcol.project.hotelmanagement.ui.reservations.StayState
import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.holdsANightIn
import com.peakdevcol.project.hotelmanagement.domain.model.TaskBoard
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEvent
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEventType
import com.peakdevcol.project.hotelmanagement.domain.model.TaskHistory
import com.peakdevcol.project.hotelmanagement.domain.model.TaskHistoryEntry
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.model.TaskProvider
import com.peakdevcol.project.hotelmanagement.domain.usecase.AssigneeOption
import com.peakdevcol.project.hotelmanagement.ui.main.UrgentTasksStrip
import com.peakdevcol.project.hotelmanagement.ui.tasks.ReportDamageFields
import com.peakdevcol.project.hotelmanagement.ui.tasks.ReportDamageState
import com.peakdevcol.project.hotelmanagement.ui.tasks.TaskDetailFields
import com.peakdevcol.project.hotelmanagement.ui.tasks.TaskForm
import com.peakdevcol.project.hotelmanagement.ui.tasks.TaskFormFields
import com.peakdevcol.project.hotelmanagement.ui.tasks.TasksContent
import com.peakdevcol.project.hotelmanagement.ui.tasks.TasksState
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.TakenNight
import com.peakdevcol.project.hotelmanagement.ui.tasks.PhotoLoad
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenancePlan
import com.peakdevcol.project.hotelmanagement.domain.model.PlanBoard
import com.peakdevcol.project.hotelmanagement.domain.model.PlanScope
import com.peakdevcol.project.hotelmanagement.domain.model.PlanError
import com.peakdevcol.project.hotelmanagement.domain.model.RoomHistoryEntry
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenanceReport
import com.peakdevcol.project.hotelmanagement.domain.model.OpenTasksOfPriority
import com.peakdevcol.project.hotelmanagement.domain.model.BlockedNights
import com.peakdevcol.project.hotelmanagement.domain.model.MonthCost
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.TaskResolution
import com.peakdevcol.project.hotelmanagement.ui.maintenance.MaintenanceContent
import com.peakdevcol.project.hotelmanagement.ui.maintenance.MaintenancePlansContent
import com.peakdevcol.project.hotelmanagement.ui.maintenance.MaintenanceState
import com.peakdevcol.project.hotelmanagement.ui.maintenance.PlanEditor
import com.peakdevcol.project.hotelmanagement.ui.maintenance.PlanEditorFields
import com.peakdevcol.project.hotelmanagement.ui.maintenance.PlanScopeKind
import com.peakdevcol.project.hotelmanagement.ui.maintenance.RoomHistoryContent
import com.peakdevcol.project.hotelmanagement.ui.maintenance.RoomHistoryState
import com.peakdevcol.project.hotelmanagement.ui.maintenance.MaintenanceReportContent
import com.peakdevcol.project.hotelmanagement.ui.maintenance.MaintenanceReportState
import com.peakdevcol.project.hotelmanagement.ui.tasks.FreeDaysLoad
import com.peakdevcol.project.hotelmanagement.domain.model.NotDoneReason
import com.peakdevcol.project.hotelmanagement.domain.model.TaskChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.model.DEFAULT_CHECKLISTS
import com.peakdevcol.project.hotelmanagement.ui.settings.ChecklistsContent
import com.peakdevcol.project.hotelmanagement.ui.settings.ChecklistsState
import com.peakdevcol.project.hotelmanagement.domain.model.LostItem
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemBoard
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemError
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemListing
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemState
import com.peakdevcol.project.hotelmanagement.ui.lostitems.LostItemsContent
import com.peakdevcol.project.hotelmanagement.ui.lostitems.LostItemsState
import com.peakdevcol.project.hotelmanagement.ui.lostitems.LostItemsTab
import com.peakdevcol.project.hotelmanagement.ui.lostitems.LostItemDetailFields
import com.peakdevcol.project.hotelmanagement.ui.lostitems.LostItemForm
import com.peakdevcol.project.hotelmanagement.ui.lostitems.LostItemFormFields
import com.peakdevcol.project.hotelmanagement.ui.lostitems.RegisterLostItemState
import com.peakdevcol.project.hotelmanagement.ui.lostitems.RegisterLostItemFields
import com.peakdevcol.project.hotelmanagement.domain.model.CleaningReport
import com.peakdevcol.project.hotelmanagement.domain.model.CleanerSummary
import com.peakdevcol.project.hotelmanagement.domain.model.CleaningTypeSummary
import com.peakdevcol.project.hotelmanagement.domain.model.CLEANING_REPORT_TYPES
import com.peakdevcol.project.hotelmanagement.domain.model.PendingAtClose
import com.peakdevcol.project.hotelmanagement.domain.model.PendingCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.BlockDays
import com.peakdevcol.project.hotelmanagement.ui.cleaningreports.CleaningReportContent
import com.peakdevcol.project.hotelmanagement.ui.cleaningreports.CleaningReportState
import com.peakdevcol.project.hotelmanagement.ui.cleaningreports.PendingDayFields
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPicker
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPickerFields
import com.peakdevcol.project.hotelmanagement.ui.reservations.StayPaymentFields
import com.peakdevcol.project.hotelmanagement.ui.tasks.ReportRoomPicker
import com.peakdevcol.project.hotelmanagement.ui.addorder.OrderRoomChoice
import com.peakdevcol.project.hotelmanagement.ui.reservations.toOption
import com.peakdevcol.project.hotelmanagement.domain.model.UrgentTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * RNF-18 on whole screens: with long names and large amounts, at the narrowest phone (320 dp), a
 * common phone (360 dp), a tablet (720 dp) and a desktop window (1024 dp, where lists show their
 * detail beside them), with the text of the device at 100 % and 130 %.
 */
@OptIn(ExperimentalTestApi::class)
class ScreensLayoutTest {
    private val frames = listOf(320.dp, 360.dp, 720.dp, 1024.dp).flatMap { width -> listOf(1f, 1.3f).map { scale -> LayoutFrame(width, scale) } }

    private val snapshots = listOf(LayoutFrame(360.dp, 1f), LayoutFrame(360.dp, 1f, darkTheme = true), LayoutFrame(1024.dp, 1f))

    // Material fixes its date pickers at 360 dp on every platform, whatever the width of the window.
    private val datePickerFrames = listOf(1f, 1.3f).map { scale -> LayoutFrame(360.dp, scale) }
    private val datePickerSnapshots = listOf(LayoutFrame(360.dp, 1f), LayoutFrame(360.dp, 1f, darkTheme = true), LayoutFrame(360.dp, 1.3f))

    private fun checkEveryFrame(
        name: String,
        frames: List<LayoutFrame> = this.frames,
        snapshots: List<LayoutFrame> = this.snapshots,
        checkSplitWords: Boolean = false,
        content: @Composable () -> Unit,
    ) = runDesktopComposeUiTest(width = 1100, height = 900) {
        var frame by mutableStateOf(frames.first())
        setContent { ScreenFrame(frame, content) }
        frames.forEach { next ->
            frame = next
            waitForIdle()
            assertNothingSpills("$name a $next", checkSplitWords)
        }
        snapshots.forEach { snapshot ->
            frame = snapshot
            waitForIdle()
            saveSnapshotIfAsked(name, snapshot)
        }
    }

    // ---- Fake data, long on purpose

    private val now = Instant.parse("2026-11-20T01:00:00Z")
    private val beer = Product(id = "beer", name = "Cerveza Club Colombia dorada", unitPrice = 7_000, quantity = 2, lineId = "beer-line")
    private val burger = Product(id = "burger", name = "Hamburguesa de la casa con papas a la francesa", unitPrice = 1_284_000, quantity = 1, lineId = "burger-line", taxRate = 800)
    private val water = Product(id = "water", name = "Agua", unitPrice = 5_000)
    private val roomOrder = order("room", destination = OrderDestination.Room(1204), products = listOf(beer, burger), createdAt = "2026-11-19T22:45:00Z")
    private val employeeName = "Ana María Rojas Restrepo de la Cruz"
    private val admin = User("admin", "Laura Méndez Restrepo de la Cruz", "laura.mendez@hoteljuanmajestic.com", UserType.ADMIN, UserArea.MANAGEMENT, active = true)

    private val detailState = OrderDetailState.Loaded(
        detail = OrderDetail(
            order = roomOrder,
            employeeName = employeeName,
            history = listOf(
                OrderEvent(OrderEventType.CREATED, "ana", employeeName, at = Instant.parse("2026-11-19T22:45:00Z")),
                OrderEvent(OrderEventType.PRODUCTS_ADDED, "ana", employeeName, at = Instant.parse("2026-11-19T23:10:00Z"), products = listOf(burger)),
                OrderEvent(OrderEventType.REOPENED, "admin", admin.fullName, at = null),
            ),
            availableActions = listOf(OrderAction.CLOSE, OrderAction.PAY, OrderAction.CANCEL),
        ),
    )

    private val catalog = listOf(
        CatalogGroup(
            "Bebidas frías y calientes",
            listOf(beer.copy(quantity = 1, lineId = null), water, Product("lemonade", "Limonada de coco con hierbabuena y jengibre", 9_500)),
            // RF-INV-08: five digits, one left, and sold beyond the count.
            stockByProductId = mapOf(beer.id to 12_345, "lemonade" to 1, water.id to -12_345),
        ),
        CatalogGroup("Cocina", listOf(burger.copy(quantity = 1, lineId = null))),
        CatalogGroup(null, listOf(Product("wine", "Botella de vino reserva especial", 1_250_000))),
    )
    private val picker = ProductPickerState(
        catalog = catalog,
        catalogLoaded = true,
        selection = ProductSelection().add(water).increase(water.id).add(beer),
    )

    private val categories = listOf(Category("drinks", "Bebidas frías y calientes de la carta", 0), Category("kitchen", "Cocina", 1))
    private val taxes = listOf(Tax("consumption", "Impuesto nacional al consumo de restaurantes", 800), Tax("vat", "IVA", 1_900, active = false))

    private val totals = BalanceTotals(paymentCount = 1_284, salesAmount = 18_430_500, taxAmount = 2_124_500, tipAmount = 1_092_000)
    private val closing = CashClosing(
        number = 41,
        from = Instant.parse("2026-11-18T11:00:00Z"),
        to = Instant.parse("2026-11-19T11:00:00Z"),
        type = CashClosingType.DAILY,
        expectedCash = 1_284_000,
        countedCash = 1_280_000,
        difference = -4_000,
        note = "Faltó el cambio de la mesa 4, que se devolvió al huésped de la habitación 1204 al día siguiente.",
        closedBy = "admin",
        createdAt = Instant.parse("2026-11-19T11:05:00Z"),
    )
    private val payment = Payment(
        id = "payment",
        amount = 18_430_500,
        tipAmount = 1_092_000,
        taxAmount = 0,
        method = PaymentMethod.CASH,
        sourceId = "room",
        receivedBy = "admin",
        receivedAt = Instant.parse("2026-11-19T23:00:00Z"),
        destination = OrderDestination.Room(1204),
        lines = emptyList(),
    )

    // ---- Screens

    @Test
    fun login() = checkEveryFrame("inicio de sesión") {
        LoginContent(
            state = LoginState(email = "andres.gomez.rodriguez@hoteljuanmajestic.com", password = "contraseña", message = LoginMessage.PasswordEmailRequested),
            onIntent = {},
        )
    }

    @Test
    fun orders() = checkEveryFrame("lista de pedidos") {
        CurrentOrdersContent(
            state = CurrentOrdersState(
                isLoading = false,
                orders = listOf(
                    OrderListing(roomOrder, employeeName, isMine = true),
                    OrderListing(order("closed", state = OrderState.CLOSED, destination = OrderDestination.Table(4)), "Andrés", isMine = false),
                    OrderListing(order("pending", destination = OrderDestination.Pool(3), isPendingToSend = true), "Laura", isMine = false),
                ),
                selectedOrderId = "room",
                now = now,
            ),
            onIntent = {},
            orderDetail = { OrderDetailContent(state = detailState, onIntent = {}, onBack = null, onAddProducts = {}) },
            onBack = {},
        )
    }

    // RF-CUR-02 with the decision of 2026-12-13: one chip marked in each filter, with the line between them.
    @Test
    fun ordersFilteredByOwnerAndState() = checkEveryFrame("pedidos filtrados por dueño y estado") {
        CurrentOrdersContent(
            state = CurrentOrdersState(
                isLoading = false,
                orders = listOf(OrderListing(roomOrder, employeeName, isMine = true)),
                filter = OrderFilter(owner = OrderOwnerFilter.MINE, state = OrderState.IN_PROGRESS),
                now = now,
            ),
            onIntent = {},
            orderDetail = {},
            onBack = {},
        )
    }

    // An administrator has the orders in "Más" (decision 3A of 2026-12-10), so they need the arrow back.
    @Test
    fun ordersOpenedFromMoreHaveTheArrowBack() = runDesktopComposeUiTest(width = 400, height = 800) {
        setContent {
            ScreenFrame(LayoutFrame(360.dp, 1f)) {
                CurrentOrdersContent(state = CurrentOrdersState(isLoading = false, now = now), onIntent = {}, orderDetail = {}, onBack = {})
            }
        }
        onNodeWithContentDescription("Atrás").assertExists()
    }

    @Test
    fun orderDetail() = checkEveryFrame("detalle del pedido") {
        OrderDetailContent(state = detailState, onIntent = {}, onBack = {}, onAddProducts = {})
    }

    @Test
    fun charge() = checkEveryFrame("cobro") {
        val form = ChargeForm(method = PaymentMethod.TRANSFER, tip = TipChoice.OTHER, otherTipDigits = "1250000")
        Column(
            modifier = Modifier.fillMaxWidth().background(MajesticTheme.colors.surfaceRaised).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ChargeFields(state = detailState.copy(charge = form), form = form, onIntent = {})
        }
    }

    @Test
    fun newOrder() = checkEveryFrame("nuevo pedido") {
        AddOrderContent(state = AddOrderState(picker = picker, destination = OrderDestination.Room(1204)), onIntent = {}, onClose = {})
    }

    @Test
    fun addProducts() = checkEveryFrame("agregar productos") {
        AddProductsContent(
            state = AddProductsState(picker = picker, order = order("closed", state = OrderState.CLOSED, destination = OrderDestination.Room(1204))),
            onIntent = {},
            onClose = {},
        )
    }

    @Test
    fun balance() = checkEveryFrame("balance") {
        val days = listOf(CalendarDate(2026, 11, 12), CalendarDate(2026, 11, 14))
        BalanceContent(
            state = BalanceState(
                isLoading = false,
                report = BalanceReport(BalancePeriod(CalendarDate(2026, 11, 1), CalendarDate(2026, 11, 30)), dayStartMinutes = 360, payments = emptyList()),
                filter = BalanceFilter(method = PaymentMethod.CASH, employeeId = "admin"),
                summary = BalanceSummary(
                    totals = totals,
                    byDay = days.map { DaySales(it, totals) },
                    byMethod = PaymentMethod.entries.map { MethodSales(it, totals) },
                    byEmployee = listOf(EmployeeSales("admin", admin.fullName, totals)),
                    byProduct = listOf(ProductSales("burger", burger.name, quantity = 1_284, amount = 18_430_500, taxAmount = 2_124_500)),
                ),
                pending = PendingCollection(inProgressCount = 3, inProgressAmount = 300_000, closedCount = 6, closedAmount = 112_000),
                daysWithoutDailyClosing = days.toSet(),
            ),
            onIntent = {},
            onCashClosingClick = {},
        )
    }

    @Test
    fun balanceByProductWithLodging() = checkEveryFrame("balance por producto con alojamiento") {
        BalanceContent(
            state = BalanceState(
                isLoading = false,
                report = BalanceReport(BalancePeriod(CalendarDate(2026, 11, 1), CalendarDate(2026, 11, 30)), dayStartMinutes = 360, payments = emptyList()),
                filter = BalanceFilter(origin = PaymentSource.RESERVATION, method = PaymentMethod.TRANSFER),
                summary = BalanceSummary(
                    totals = totals,
                    byDay = emptyList(),
                    byMethod = PaymentMethod.entries.map { MethodSales(it, totals) },
                    byEmployee = emptyList(),
                    byProduct = listOf(ProductSales("burger", burger.name, quantity = 1_284, amount = 18_430_500, taxAmount = 2_124_500)),
                    lodging = BalanceTotals(paymentCount = 1_284, salesAmount = 1_284_000_000, taxAmount = 205_008_403),
                ),
                breakdown = BalanceBreakdown.BY_PRODUCT,
            ),
            onIntent = {},
            onCashClosingClick = {},
        )
    }

    @Test
    fun balanceFiltersWithOrigin() = checkEveryFrame("filtros del balance con origen") {
        EditorFrame {
            BalanceFiltersSheet(
                state = BalanceState(isLoading = false, filter = BalanceFilter(origin = PaymentSource.ORDER), isChoosingFilters = true),
                onIntent = {},
            )
        }
    }

    @Test
    fun cashClosing() = checkEveryFrame("cierre de caja") {
        CashClosingContent(
            state = CashClosingState(
                isLoading = false,
                overview = CashClosingOverview(draft = CashClosingDraft(lastClosing = closing, payments = listOf(payment)), recentClosings = listOf(closing)),
                employeeNames = mapOf("admin" to admin.fullName),
                type = CashClosingType.MANUAL,
                countedText = "19400000",
                note = "Faltan billetes de la caja menor.",
            ),
            onIntent = {},
            onBack = {},
        )
    }

    @Test
    fun daysRange() = checkEveryFrame("elegir periodo", datePickerFrames, datePickerSnapshots, checkSplitWords = true) {
        DaysRangePicker(state = rememberDaysRangePickerState(CalendarDate(2026, 11, 1), CalendarDate(2026, 11, 30)))
    }

    @Test
    fun daysRangeAcrossYears() = checkEveryFrame("elegir periodo entre dos años", datePickerFrames, datePickerSnapshots, checkSplitWords = true) {
        DaysRangePicker(state = rememberDaysRangePickerState(CalendarDate(2025, 12, 28), CalendarDate(2026, 1, 13)))
    }

    @Test
    fun inventory() = checkEveryFrame("inventario") {
        val inventory = Inventory(
            categories = categories,
            products = listOf(
                InventoryProduct("beer", beer.name, 7_000, "drinks", taxId = "consumption", tracksStock = true, stockQuantity = 12_345, lowStockThreshold = 20),
                InventoryProduct("lemonade", "Limonada de coco con hierbabuena y jengibre", 9_500, "drinks", taxId = "vat", active = false,
                    tracksStock = true, stockQuantity = -12_345),
                InventoryProduct("soda", "Gaseosa de naranja en botella de vidrio retornable", 4_500, "drinks", tracksStock = true, stockQuantity = 8, lowStockThreshold = 10),
                InventoryProduct("wine", "Botella de vino reserva especial", 1_250_000, "gone"),
            ),
            taxes = taxes,
        )
        InventoryContent(
            state = InventoryState(isLoading = false, inventory = inventory, openProduct = OpenProduct("beer")),
            onIntent = {},
            productForm = { _, _ -> ProductFormContent(state = productFormState(), onIntent = {}, onBack = {}) },
            // Opened from "Más" on the phone, with the arrow back.
            onBack = {},
        )
    }

    private fun productFormState() = ProductFormState(
        isLoading = false,
        isNew = false,
        name = "Limonada de coco con hierbabuena y jengibre",
        priceText = "1250000",
        categoryId = "drinks",
        taxId = "consumption",
        categories = categories,
        taxes = taxes,
        fieldError = InventoryError.InvalidPrice,
    )

    // RF-INV-10: the filter "Stock bajo", with what it finds and with nothing.
    @Test
    fun inventoryWithLowStock() = checkEveryFrame("inventario, stock bajo") {
        InventoryContent(
            state = InventoryState(isLoading = false, inventory = stockInventory, lowStockOnly = true),
            onIntent = {},
            productForm = { _, _ -> },
        )
    }

    @Test
    fun inventoryWithoutLowStock() = checkEveryFrame("inventario, sin stock bajo") {
        InventoryContent(
            state = InventoryState(isLoading = false, inventory = stockInventory.copy(products = stockInventory.products.filterNot { it.needsRestock }), lowStockOnly = true),
            onIntent = {},
            productForm = { _, _ -> },
        )
    }

    private val stockInventory = Inventory(
        categories = categories,
        products = listOf(
            InventoryProduct("beer", beer.name, 7_000, "drinks", tracksStock = true, stockQuantity = 12_345, lowStockThreshold = 99_999),
            InventoryProduct("soda", "Gaseosa de naranja en botella de vidrio retornable", 4_500, "drinks", tracksStock = true, stockQuantity = -12_345, lowStockThreshold = 10),
            InventoryProduct("water", "Agua", 3_000, "drinks", tracksStock = true, stockQuantity = 30, lowStockThreshold = 10),
            InventoryProduct("paisa", "Bandeja paisa", 32_000, "kitchen"),
        ),
        taxes = taxes,
    )

    @Test
    fun productForm() = checkEveryFrame("producto") {
        ProductFormContent(state = productFormState(), onIntent = {}, onBack = {})
    }

    // RF-INV-05: turning the control on asks for the count; without connection it explains why it cannot.
    @Test
    fun productFormStartingTheStockControl() = checkEveryFrame("producto, empezar a controlar existencias") {
        ProductFormContent(
            state = productFormState().copy(tracksStock = true, countText = "123456", thresholdText = "99999", fieldError = InventoryError.MissingStockCount),
            onIntent = {},
            onBack = {},
        )
    }

    // RF-INV-09: the block "Existencias" at the top, below zero, offline and with a long history.
    private val stockProduct = InventoryProduct(
        "lemonade", "Limonada de coco con hierbabuena y jengibre", 9_500, "drinks", tracksStock = true, stockQuantity = -12_345, lowStockThreshold = 99_999,
    )
    private val stockNote = "Botellas rotas en la bodega del sótano al mover las canastas, más las que se vencieron el mes pasado"
    private val stockHistory = StockHistory(
        entries = listOf(
            StockMovementEntry(StockMovement("m4", "lemonade", StockMovementType.ADJUSTMENT, -123_456, note = stockNote, createdBy = "admin", createdAt = null), admin.fullName),
            StockMovementEntry(StockMovement("m3", "lemonade", StockMovementType.SALE, -12_345, orderId = "o1", createdBy = "ana", createdAt = now), employeeName),
            StockMovementEntry(StockMovement("m2", "lemonade", StockMovementType.ENTRY, 123_456, createdBy = "gone", createdAt = now), null),
            StockMovementEntry(StockMovement("m1", "lemonade", StockMovementType.INITIAL_COUNT, 0, createdBy = "admin", createdAt = now), admin.fullName),
        ),
        hasMore = true,
    )
    private val stockState = ProductStockState(product = stockProduct, history = stockHistory, isUpToDate = false)

    @Test
    fun productFormKeepingStockBelowZero() = checkEveryFrame("producto con existencias negativas") {
        ProductFormContent(
            state = productFormState().copy(tracksStock = true, savedTracksStock = true, thresholdText = "99999", fieldError = null),
            onIntent = {},
            onBack = {},
            stockPanel = { ProductStockContent(state = stockState, onIntent = {}) },
        )
    }

    @Test
    fun productStockLowAndOnline() = checkEveryFrame("existencias del producto, stock bajo") {
        EditorFrame {
            ProductStockContent(
                state = stockState.copy(product = stockProduct.copy(stockQuantity = 12_345, lowStockThreshold = 99_999), isUpToDate = true, history = StockHistory(emptyList(), hasMore = false)),
                onIntent = {},
            )
        }
    }

    @Test
    fun productStockOlderMovementsFailed() = checkEveryFrame("existencias del producto, movimientos anteriores sin cargar") {
        EditorFrame { ProductStockContent(state = stockState.copy(olderFailed = true), onIntent = {}) }
    }

    @Test
    fun stockEntry() = checkEveryFrame("registrar entrada") {
        EditorFrame {
            StockSheetFields(
                state = stockState.copy(sheet = StockSheet(StockSheetKind.Entry, quantityText = "999999", noteText = stockNote, fieldError = InventoryError.InvalidStockQuantity)),
                onIntent = {},
            )
        }
    }

    @Test
    fun stockAdjustment() = checkEveryFrame("ajustar por conteo") {
        EditorFrame {
            StockSheetFields(
                state = stockState.copy(isUpToDate = true, sheet = StockSheet(StockSheetKind.Adjustment, quantityText = "999999", fieldError = InventoryError.MissingStockReason)),
                onIntent = {},
            )
        }
    }

    @Test
    fun productFormWithoutConnection() = checkEveryFrame("producto sin conexión") {
        ProductFormContent(state = productFormState().copy(isUpToDate = false, fieldError = null), onIntent = {}, onBack = {})
    }

    @Test
    fun categories() = checkEveryFrame("categorías") {
        CategoriesContent(state = CategoriesState(isLoading = false, categories = categories), onIntent = {}, onBack = {})
    }

    @Test
    fun taxes() = checkEveryFrame("impuestos") {
        TaxesContent(state = TaxesState(isLoading = false, taxes = taxes), onIntent = {}, onBack = {})
    }

    private fun employeeFormState() = EmployeeFormState(
        isLoading = false,
        isNew = false,
        fullName = admin.fullName,
        email = admin.email,
        type = UserType.ADMIN,
        area = UserArea.MANAGEMENT,
        isOwnProfile = true,
    )

    @Test
    fun employees() = checkEveryFrame("empleados") {
        EmployeesContent(
            state = EmployeesState(
                isLoading = false,
                employees = listOf(admin, admin.copy(id = "old", fullName = employeeName, type = UserType.BASIC, area = UserArea.HOUSEKEEPING, active = false)),
                openEmployee = OpenEmployee("admin"),
            ),
            onIntent = {},
            employeeForm = { _, _ -> EmployeeFormContent(state = employeeFormState(), onIntent = {}, onBack = {}) },
        )
    }

    @Test
    fun employeeForm() = checkEveryFrame("empleado") {
        EmployeeFormContent(state = employeeFormState(), onIntent = {}, onBack = {})
    }

    @Test
    fun settings() = checkEveryFrame("configuración") {
        SettingsContent(
            state = SettingsState(
                isLoading = false,
                detail = HotelSettingsDetail(
                    HotelSettings(operationalDayStartMinutes = 360, hotelLatitude = 4.60971, hotelLongitude = -74.08175, zoneRadiusMeters = 2_000, updatedBy = "admin", updatedAt = now),
                    admin.fullName,
                ),
                dayStartMinutes = 6 * 60,
                backupSince = CalendarDate(2026, 11, 1),
                showTimeError = true,
                backupAvailable = true,
                lastBackup = BackupSummary(filePath = "/Users/laura/Documentos/Respaldos del hotel/hotel-2026-11-20.json", documentCount = 1_284),
            ),
            onIntent = {},
            onBack = {},
        )
    }

    private val night = shift("night", "admin", "2026-11-20", "22:00", "06:00", area = UserArea.RECEPTION)
    private val morning = shift("morning", "admin", "2026-11-21", "06:00", "14:30")

    private val scheduleState = AttendanceState(isLoading = false, today = CalendarDate(2026, 11, 20), days = listOf(night, morning).byStartDay())
    private val noReception = ReceptionMarkingState(isChecking = false)

    // An entry pending and under review, and a mark that failed far from the hotel.
    private val openEntry = AttendanceRecord(
        id = "a-1",
        employeeId = "admin",
        clockIn = Mark(at = null, deviceTime = Instant.parse("2026-11-19T11:02:00Z"), source = MarkSource.PHONE, distanceMeters = 40, accuracyMeters = 18),
    )

    // RF-ASI-09: two employees working, one of them with a mark to confirm.
    private val working = WhoIsWorkingState(
        isVisible = true,
        now = Instant.parse("2026-11-19T22:47:00Z"),
        entries = listOf(
            WorkingEntry(OpenEntry(openEntry.copy(employeeId = "ana"), forgottenAt = Instant.parse("2026-11-20T03:02:00Z")), employeeName),
            WorkingEntry(
                OpenEntry(openEntry.copy(id = "a-2", clockIn = openEntry.clockIn.copy(at = Instant.parse("2026-11-19T13:30:00Z"))), forgottenAt = Instant.parse("2026-11-20T03:02:00Z")),
                admin.fullName,
            ),
        ),
    )

    @Test
    fun attendance() = checkEveryFrame("asistencia") {
        AttendanceContent(
            state = scheduleState.copy(
                marking = PhoneMarking(
                    now = Instant.parse("2026-11-19T22:47:00Z"),
                    isLoading = false,
                    openEntry = OpenEntry(openEntry, forgottenAt = Instant.parse("2026-11-20T03:02:00Z")),
                    result = MarkResult.Failed(MarkKind.EXIT, AttendanceError.OutsideZone(1_850)),
                ),
            ),
            onIntent = {},
            reception = noReception,
            onReceptionIntent = {},
            working = working,
        )
    }

    @Test
    fun attendanceNobodyWorking() = checkEveryFrame("asistencia sin nadie en turno") {
        AttendanceContent(state = scheduleState, onIntent = {}, reception = noReception, onReceptionIntent = {}, working = WhoIsWorkingState(isVisible = true, loadFailed = true))
    }

    @Test
    fun attendanceOffline() = checkEveryFrame("asistencia sin conexión") {
        AttendanceContent(
            state = scheduleState.copy(
                marking = PhoneMarking(
                    now = Instant.parse("2026-11-20T12:00:00Z"),
                    isLoading = false,
                    openEntry = OpenEntry(openEntry, forgottenAt = Instant.parse("2026-11-20T03:02:00Z")),
                    result = MarkResult.Done(MarkOutcome(MarkKind.EXIT, MarkDelivery.PENDING, now, workedTime = 11.hours + 58.minutes)),
                ),
            ),
            onIntent = {},
            reception = noReception,
            onReceptionIntent = {},
            onBack = {},
        )
    }

    @Test
    fun receptionMarking() = checkEveryFrame("marcación en recepción") {
        AttendanceContent(
            state = scheduleState,
            onIntent = {},
            reception = ReceptionMarkingState(
                isAvailable = true,
                isChecking = false,
                emailText = admin.email,
                result = ReceptionResult.Done(MarkOutcome(MarkKind.EXIT, MarkDelivery.SENT, now, workedTime = 8.hours + 3.minutes, employeeName = admin.fullName)),
            ),
            onReceptionIntent = {},
        )
    }

    @Test
    fun attendanceWithoutMarking() = checkEveryFrame("asistencia sin marcación") {
        AttendanceContent(state = scheduleState, onIntent = {}, reception = noReception, onReceptionIntent = {})
    }

    @Test
    fun hotelZone() = checkEveryFrame("zona del hotel") {
        HotelZoneContent(
            state = HotelZoneState(
                isLoading = false,
                latitudeText = "4.609710123456789",
                longitudeText = "-74.081750123456789",
                radiusText = "2000",
                accuracyText = "500",
                showError = true,
                canUseMyLocation = true,
                isLocating = true,
            ),
            onIntent = {},
            onBack = {},
        )
    }

    @Test
    fun devices() = checkEveryFrame("computadores autorizados") {
        DevicesContent(
            state = DevicesState(
                isLoading = false,
                devices = listOf(
                    AuthorizedDevice("pc-1", "Recepción principal del primer piso junto al ascensor", "admin", authorizedAt = now),
                    AuthorizedDevice("pc-2", "Bar de la piscina", "admin", authorizedAt = now),
                ),
                thisDeviceId = "pc-3",
                canAuthorizeThisDevice = true,
                nameText = "Recepción del segundo piso, al lado de la escalera",
            ),
            onIntent = {},
            onBack = {},
        )
    }

    @Test
    fun devicesThisOneAuthorized() = checkEveryFrame("este computador autorizado") {
        DevicesContent(
            state = DevicesState(
                isLoading = false,
                devices = listOf(AuthorizedDevice("pc-1", "Recepción principal del primer piso junto al ascensor", "admin", authorizedAt = now)),
                thisDeviceId = "pc-1",
                canAuthorizeThisDevice = true,
            ),
            onIntent = {},
            onBack = {},
        )
    }

    @Test
    fun schedules() = checkEveryFrame("horarios") {
        val monday = CalendarDate(2026, 11, 16)
        SchedulesContent(
            state = SchedulesState(
                monday = monday.plusDays(7),
                thisMonday = monday,
                isLoading = false,
                days = weekDays(monday.plusDays(7)).mapIndexed { index, date ->
                    ScheduleDay(date, if (index == 4) listOf(ScheduledShift(night, overlapsAnother = true), ScheduledShift(morning, overlapsAnother = false)) else emptyList())
                },
                employees = listOf(admin.toEmployee()),
            ),
            onIntent = {},
            onBack = {},
        )
    }

    @Test
    fun scheduleNewShiftOnSeveralDays() = checkEveryFrame("nuevo turno de varios días") {
        val monday = CalendarDate(2026, 11, 16)
        EditorFrame {
            ShiftFormSheet(
                form = ShiftForm(
                    employeeId = "admin",
                    days = (0L until 6L).map { monday.plusDays(it) }.toSet(),
                    startMinutes = 7 * 60,
                    endMinutes = 17 * 60,
                    area = UserArea.MANAGEMENT,
                    error = ScheduleError.EmptyShift,
                ),
                state = SchedulesState(monday = monday, thisMonday = monday, isLoading = false, employees = listOf(admin.toEmployee(), luis.toEmployee(), ana.toEmployee())),
                onIntent = {},
            )
        }
    }

    // ---- Marcaciones (RF-ASI-05 to RF-ASI-08), long on purpose

    private fun bogota(text: String) = Instant.parse(bogotaInstant(text))

    private val reviewNow = bogota("2026-11-21 10:00")
    private val luis = User("luis", "Luis Fernando Pérez Gómez de los Santos", "luis.perez@hoteljuanmajestic.com", UserType.BASIC, UserArea.SERVICE, active = true)
    private val ana = User("ana", employeeName, "ana.rojas@hoteljuanmajestic.com", UserType.BASIC, UserArea.HOUSEKEEPING, active = true)
    private val fortnight = AttendancePeriod(CalendarDate(2026, 11, 16), CalendarDate(2026, 11, 30))

    // The entry was moved by hand; the exit, marked at reception, waits to be confirmed.
    private val corrected = AttendanceRecord(
        id = "r-1",
        employeeId = "ana",
        clockIn = phoneMark(at = bogotaInstant("2026-11-20 09:15"), deviceTime = bogotaInstant("2026-11-20 07:02"), distanceMeters = 1_850),
        clockOut = Mark(at = bogota("2026-11-20 16:30"), deviceTime = bogota("2026-11-20 14:05"), source = MarkSource.KIOSK, deviceId = "pc-1"),
        corrections = listOf(
            Correction(
                id = "c-1",
                kind = CorrectionKind.OTHER_TIME,
                mark = MarkKind.ENTRY,
                time = bogota("2026-11-20 06:58"),
                reason = "Llegó con el turno de la mañana y marcó cuando subió del parqueadero, sin señal en el sótano",
                by = "admin",
                at = bogota("2026-11-21 08:30"),
            ),
        ),
    )
    private val forgottenExit = bogotaRecord("r-2", "luis", "2026-11-19 06:00")
    private val reviewData = AttendanceData(
        period = fortnight,
        shifts = listOf(
            shift("ana-fri", "ana", "2026-11-20", "06:00", "14:00"),
            shift("ana-wed", "ana", "2026-11-18", "06:00", "14:00"),
            shift("ana-tue", "ana", "2026-11-17", "06:00", "14:00"),
            shift("ana-night", "ana", "2026-11-21", "22:00", "06:00"),
            shift("luis-thu", "luis", "2026-11-19", "06:00", "14:00"),
        ),
        records = listOf(
            corrected,
            forgottenExit,
            bogotaRecord("r-3", "ana", "2026-11-17 06:47", "2026-11-17 14:00"),
            bogotaRecord("r-4", "ana", "2026-11-19 15:00", "2026-11-19 23:30"),
        ),
        lateToleranceMinutes = 10,
        maxOpenEntryHours = 16,
    )
    private val reviewState = AttendanceReviewState(
        today = CalendarDate(2026, 11, 21),
        now = reviewNow,
        period = fortnight,
        isLoading = false,
        data = reviewData,
        loadedAt = reviewNow,
        report = reviewData.report(reviewNow),
        openEntries = listOf(forgottenExit),
        pendingExits = listOf(forgottenExit),
        employees = listOf(ana, luis, admin).map(User::toEmployee),
    )

    @Test
    fun attendanceReview() = checkEveryFrame("marcaciones por revisar") {
        AttendanceReviewContent(state = reviewState, onIntent = {}, onBack = {})
    }

    @Test
    fun attendanceReviewHours() = checkEveryFrame("marcaciones horas") {
        AttendanceReviewContent(state = reviewState.copy(tab = ReviewTab.HOURS, loadError = ReportError.Network), onIntent = {})
    }

    @Test
    fun employeeAttendance() = checkEveryFrame("horas de un empleado") {
        EmployeeAttendanceContent(state = reviewState, employeeId = "ana", onIntent = {}, onBack = {})
    }

    @Test
    fun recordEditor() = checkEveryFrame("marcación por corregir") {
        EditorFrame {
            RecordEditorFields(editor = RecordEditor("ana", corrected, reviewData.shifts.first()), state = reviewState, onIntent = {})
        }
    }

    @Test
    fun recordEditorForm() = checkEveryFrame("otra hora con motivo") {
        EditorFrame {
            RecordEditorFields(
                editor = RecordEditor(
                    employeeId = "luis",
                    record = forgottenExit,
                    shift = reviewData.shifts.last(),
                    form = EditorForm.MarkTime(MarkKind.EXIT, 14 * 60, reasonText = "Se le olvidó marcar la salida porque salió por la puerta del parqueadero de proveedores"),
                    error = CorrectionError.Changed,
                ),
                state = reviewState,
                onIntent = {},
            )
        }
    }

    @Test
    fun registrationForm() = checkEveryFrame("registrar entrada y salida") {
        EditorFrame {
            RecordEditorFields(
                editor = RecordEditor(
                    employeeId = "ana",
                    record = null,
                    shift = reviewData.shifts[1],
                    form = EditorForm.Registration(6 * 60, 5 * 60 + 30),
                    error = CorrectionError.TooLong,
                ),
                state = reviewState,
                onIntent = {},
            )
        }
    }

    /** The inside of a sheet, as it is drawn on the phone: it scrolls when it is long. */
    @Composable
    private fun EditorFrame(content: @Composable () -> Unit) {
        Column(
            modifier = Modifier.fillMaxWidth().background(MajesticTheme.colors.surfaceRaised).verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            content()
        }
    }

    // ---- Tareas (RF-TAR-01 to RF-TAR-06, RF-MAN-01 and RF-MAN-05), long on purpose

    private val technicianUser = User("carlos", "Carlos Andrés Pérez Restrepo de la Cruz", "carlos@hoteljuanmajestic.com", UserType.BASIC, UserArea.MAINTENANCE, active = true)
    private val receptionUser = User("rita", "Rita Gómez", "rita@hoteljuanmajestic.com", UserType.BASIC, UserArea.RECEPTION, active = true)
    private val longDamage = "El aire acondicionado gotea sobre la cama, hace un ruido muy fuerte cuando se enciende de noche y el control remoto no responde"
    private val longNote = "Falta un repuesto del compresor, que llega el lunes por la mañana desde Bogotá con el proveedor de siempre"

    private fun task(id: String, priority: TaskPriority, category: DamageCategory, state: TaskState, assignedTo: String? = null, notes: String? = null, description: String = longDamage) = RoomTask(
        id = id,
        roomId = "r-$id",
        type = TaskType.CORRECTIVE,
        priority = priority,
        category = category,
        description = description,
        state = state,
        createdBy = "ana",
        createdAt = now - 3.hours,
        assignedTo = assignedTo,
        startedAt = if (state == TaskState.IN_PROGRESS || notes != null) now - 1.hours else null,
        notes = notes,
    )

    private val taskListings = listOf(
        TaskListing(task("doing", TaskPriority.URGENT, DamageCategory.AIR_CONDITIONING, TaskState.IN_PROGRESS, assignedTo = "carlos").copy(isPendingToSend = true), 9_999, technicianUser.fullName, employeeName),
        TaskListing(task("returned", TaskPriority.HIGH, DamageCategory.TV_OR_INTERNET, TaskState.PENDING, assignedTo = "carlos", notes = longNote), 1_204, technicianUser.fullName),
        TaskListing(task("free", TaskPriority.LOW, DamageCategory.FURNITURE, TaskState.PENDING, description = "Silla rota"), 204, null),
        TaskListing(task("gone", TaskPriority.NORMAL, DamageCategory.OTHER, TaskState.PENDING, assignedTo = "mario"), null, null),
        TaskListing(
            task("provider", TaskPriority.URGENT, DamageCategory.PLUMBING, TaskState.PENDING).copy(provider = TaskProvider("Refrigeración y Plomería Andina de Colombia", "3001234567")),
            305,
            null,
            employeeName,
        ),
    )
    private val assigneeOptions = listOf(
        AssigneeOption(technicianUser.copy(id = "mario", fullName = "Mario Alberto Díaz Restrepo de la Cruz").toEmployee(), onShift = true),
        AssigneeOption(technicianUser.toEmployee(), onShift = false),
    )
    private val tasksState = TasksState(isLoading = false, board = TaskBoard(user = technicianUser, tasks = taskListings), now = now)
    private val taskHistory = TaskHistory(
        entries = listOf(
            TaskHistoryEntry(TaskEvent("taken", TaskEventType.TAKEN, "carlos", at = now - 2.hours), technicianUser.fullName),
            TaskHistoryEntry(TaskEvent("started", TaskEventType.STARTED, "carlos", at = now - 1.hours), technicianUser.fullName),
            TaskHistoryEntry(TaskEvent("returned", TaskEventType.RETURNED, "carlos", note = longNote), null),
        ),
    )

    @Test
    fun tasks() = checkEveryFrame("tareas") {
        TasksContent(state = tasksState, onIntent = {}, onBack = {})
    }

    @Test
    fun tasksOfReception() = checkEveryFrame("tareas de recepción") {
        TasksContent(state = tasksState.copy(board = TaskBoard(user = receptionUser, tasks = taskListings)), onIntent = {})
    }

    @Test
    fun onlyTheUrgentTasks() = checkEveryFrame("tareas solo urgentes") {
        TasksContent(state = tasksState.copy(board = TaskBoard(user = receptionUser, tasks = taskListings), urgentOnly = true), onIntent = {})
    }

    @Test
    fun tasksEmpty() = checkEveryFrame("tareas vacías") {
        TasksContent(state = TasksState(isLoading = false, board = TaskBoard(user = technicianUser)), onIntent = {})
    }

    @Test
    fun taskInProgress() = checkEveryFrame("tarea en curso") {
        EditorFrame { TaskDetailFields(listing = taskListings[0], state = tasksState.copy(openTaskId = "doing", history = taskHistory, workingTaskId = "doing"), onIntent = {}) }
    }

    @Test
    fun taskGivenBack() = checkEveryFrame("tarea devuelta") {
        EditorFrame { TaskDetailFields(listing = taskListings[1], state = tasksState.copy(openTaskId = "returned", history = taskHistory), onIntent = {}) }
    }

    @Test
    fun taskFreeForMaintenance() = checkEveryFrame("tarea libre para mantenimiento") {
        EditorFrame { TaskDetailFields(listing = taskListings[2], state = tasksState.copy(openTaskId = "free"), onIntent = {}) }
    }

    @Test
    fun taskForAnAdministrator() = checkEveryFrame("tarea para un administrador") {
        val board = TaskBoard(user = admin, tasks = taskListings)
        EditorFrame { TaskDetailFields(listing = taskListings[2], state = tasksState.copy(board = board, openTaskId = "free"), onIntent = {}) }
    }

    @Test
    fun taskSeenByReception() = checkEveryFrame("tarea vista por recepción") {
        val board = TaskBoard(user = receptionUser, tasks = taskListings)
        EditorFrame { TaskDetailFields(listing = taskListings[2], state = tasksState.copy(board = board, openTaskId = "free"), onIntent = {}) }
    }

    @Test
    fun taskWithAProvider() = checkEveryFrame("tarea con proveedor") {
        val board = TaskBoard(user = receptionUser, tasks = taskListings)
        EditorFrame { TaskDetailFields(listing = taskListings[4], state = tasksState.copy(board = board, openTaskId = "provider"), onIntent = {}) }
    }

    @Test
    fun taskAssignForm() = checkEveryFrame("asignar la tarea") {
        val board = TaskBoard(user = receptionUser, tasks = taskListings)
        val form = TaskForm.Assign("doing")
        EditorFrame { TaskFormFields(form = form, state = tasksState.copy(board = board, form = form, assignees = assigneeOptions), onIntent = {}) }
    }

    @Test
    fun taskAssignFormOfAnAdministrator() = checkEveryFrame("asignar una tarea libre") {
        val board = TaskBoard(user = admin, tasks = taskListings)
        val form = TaskForm.Assign("free")
        EditorFrame { TaskFormFields(form = form, state = tasksState.copy(board = board, form = form, assignees = assigneeOptions), onIntent = {}) }
    }

    @Test
    fun taskAssignFormWhileItReads() = checkEveryFrame("asignar mientras carga") {
        val board = TaskBoard(user = receptionUser, tasks = taskListings)
        val form = TaskForm.Assign("free")
        EditorFrame { TaskFormFields(form = form, state = tasksState.copy(board = board, form = form), onIntent = {}) }
    }

    // The detail goes beside the list from 760 dp on, and over it, in its own window, with less.
    @Test
    fun taskOpenBesideTheList() = checkEveryFrame("tareas con el detalle al lado") {
        BoxWithConstraints {
            val beside = maxWidth >= MajesticSizes.twoColumnsWidth
            val urgentFree = TaskListing(task("urgent", TaskPriority.URGENT, DamageCategory.AIR_CONDITIONING, TaskState.PENDING), 304, null, employeeName)
            val board = cleaningState.board.copy(user = admin, tasks = cleaningListings + taskListings + urgentFree)
            TasksContent(state = tasksState.copy(board = board, openTaskId = "urgent".takeIf { beside }, assignees = assigneeOptions, detailBeside = beside), onIntent = {})
        }
    }

    @Test
    fun taskAssignToAProvider() = checkEveryFrame("asignar a un proveedor") {
        val board = TaskBoard(user = receptionUser, tasks = taskListings)
        val form = TaskForm.Provider("free", name = "Refrigeración y Plomería Andina de Colombia", phone = "300", error = TaskError.InvalidProviderPhone)
        EditorFrame { TaskFormFields(form = form, state = tasksState.copy(board = board, form = form, assignees = null), onIntent = {}) }
    }

    @Test
    fun urgentTasksBanner() = checkEveryFrame("aviso de tareas urgentes") {
        Column {
            UrgentTasksStrip(alerts = TaskAlerts(urgentNotStarted = 12), onOpen = {})
            UrgentTasksStrip(alerts = TaskAlerts(urgentNotStarted = 1, onlyUrgent = UrgentTask("urgent", 1_204)), onOpen = {})
            UrgentTasksStrip(alerts = TaskAlerts(urgentNotStarted = 1, onlyUrgent = UrgentTask("urgent", null)), onOpen = {})
        }
    }

    private val longBlock = RoomBlock("block", "r-doing", Stay(CalendarDate(2026, 12, 2), CalendarDate(2026, 12, 31)), longDamage, "doing", "carlos")
    private val takenNights = listOf(
        TakenNight(CalendarDate(2026, 12, 24), byBlock = false, guestName = "Ana María Rojas Restrepo de la Cruz"),
        TakenNight(CalendarDate(2026, 12, 25), byBlock = false),
        TakenNight(CalendarDate(2026, 12, 26), byBlock = true),
    )

    @Test
    fun taskWithABlock() = checkEveryFrame("tarea con la habitación bloqueada") {
        val listing = taskListings[0].copy(task = taskListings[0].task.copy(blockId = "block"), block = longBlock)
        val board = TaskBoard(user = technicianUser, tasks = listOf(listing))
        EditorFrame { TaskDetailFields(listing = listing, state = tasksState.copy(board = board, openTaskId = "doing"), onIntent = {}) }
    }

    @Test
    fun taskWithABlockRequest() = checkEveryFrame("tarea con bloqueo pendiente") {
        val listing = taskListings[2].copy(task = taskListings[2].task.copy(blockRequest = Stay(CalendarDate(2026, 12, 24), CalendarDate(2026, 12, 31))))
        val board = TaskBoard(user = receptionUser, tasks = listOf(listing))
        EditorFrame { TaskDetailFields(listing = listing, state = tasksState.copy(board = board, openTaskId = "free"), onIntent = {}) }
    }

    @Test
    fun taskBlockForm() = checkEveryFrame("bloquear la habitación") {
        val form = TaskForm.Block("doing", CalendarDate(2026, 12, 2), CalendarDate(2026, 12, 31), taken = takenNights, error = TaskError.NightsTaken(takenNights, requested = true))
        EditorFrame { TaskFormFields(form = form, state = tasksState.copy(form = form), onIntent = {}) }
    }

    @Test
    fun taskBlockFormWithNoEndDate() = checkEveryFrame("bloquear sin fecha de fin") {
        val form = TaskForm.Block("doing", CalendarDate(2026, 12, 2), until = null, taken = takenNights, error = TaskError.NightsTaken(takenNights, requested = false))
        EditorFrame { TaskFormFields(form = form, state = tasksState.copy(form = form), onIntent = {}) }
    }

    @Test
    fun taskBlockFormWithWrongDays() = checkEveryFrame("bloquear con días inválidos") {
        val form = TaskForm.Block("doing", CalendarDate(2026, 12, 2), CalendarDate(2026, 12, 3), error = TaskError.InvalidBlockDates)
        EditorFrame { TaskFormFields(form = form, state = tasksState.copy(form = form), onIntent = {}) }
    }

    @Test
    fun taskExtendBlockForm() = checkEveryFrame("ampliar el bloqueo") {
        val listing = taskListings[0].copy(task = taskListings[0].task.copy(blockId = "block"), block = longBlock.copy(days = BlockDays(CalendarDate(2026, 12, 2), CalendarDate(2026, 12, 20))))
        val form = TaskForm.ExtendBlock("doing", extraNights = 12, taken = takenNights.take(1), error = TaskError.NightsTaken(takenNights.take(1), requested = false))
        EditorFrame { TaskFormFields(form = form, state = tasksState.copy(board = TaskBoard(user = technicianUser, tasks = listOf(listing)), form = form), onIntent = {}) }
    }

    @Test
    fun taskUnblockForm() = checkEveryFrame("levantar el bloqueo") {
        val form = TaskForm.Unblock("doing")
        EditorFrame { TaskFormFields(form = form, state = tasksState.copy(form = form), onIntent = {}) }
    }

    @Test
    fun taskFinishFormInAFreeRoom() = checkEveryFrame("terminar en una habitación libre") {
        val listing = taskListings[0].copy(room = Room("r-doing", 9_999, "double", floor = 99))
        val form = TaskForm.Finish("doing", work = longDamage, minutesText = "45")
        EditorFrame { TaskFormFields(form = form, state = tasksState.copy(board = TaskBoard(user = technicianUser, tasks = listOf(listing)), form = form), onIntent = {}) }
    }

    @Test
    fun taskFinishFormInAnOccupiedRoom() = checkEveryFrame("terminar en una habitación ocupada") {
        val listing = taskListings[0].copy(room = Room("r-doing", 9_999, "double", floor = 99, occupancy = Occupancy.OCCUPIED))
        val form = TaskForm.Finish("doing", work = longDamage, minutesText = "45")
        EditorFrame { TaskFormFields(form = form, state = tasksState.copy(board = TaskBoard(user = technicianUser, tasks = listOf(listing)), form = form), onIntent = {}) }
    }

    @Test
    fun roomInMaintenance() = checkEveryFrame("habitación en mantenimiento") {
        val room = boardRooms[0].copy(block = longBlock.copy(roomId = "r-101"))
        EditorFrame { RoomDetailFields(room = room, state = roomsState, onIntent = {}) }
    }

    private val photoJpeg by lazy { com.peakdevcol.project.hotelmanagement.ui.designsystem.sampleJpeg() }

    @Test
    fun reportDamageWithAPhoto() = checkEveryFrame("reportar un daño con foto") {
        val state = ReportDamageState(roomNumber = 1204, roomFixed = true, category = DamageCategory.PLUMBING, priority = TaskPriority.URGENT, description = longDamage, photo = photoJpeg, isPreparingPhoto = true)
        EditorFrame { ReportDamageFields(state = state, onIntent = {}, onCancel = {}) }
    }

    @Test
    fun taskWithItsPhoto() = checkEveryFrame("tarea con foto") {
        val listing = taskListings[0].copy(task = taskListings[0].task.copy(photoId = "p1"))
        val board = TaskBoard(user = technicianUser, tasks = listOf(listing))
        EditorFrame { TaskDetailFields(listing = listing, state = tasksState.copy(board = board, openTaskId = "doing", photo = PhotoLoad.Loaded("p1", photoJpeg)), onIntent = {}) }
    }

    // ---- Mantenimiento (RF-MAN-06, RF-TAR-08 and RF-TAR-09), long on purpose

    private val longPlan = "Limpiar los filtros del aire acondicionado y revisar el desagüe de cada habitación del hotel"
    private val maintenanceRooms = (1..24).map { Room(id = "r-$it", number = 1_000 + it * 37, roomTypeId = if (it % 2 == 0) "suite" else "double", floor = it / 4) }
    private val planBoard = PlanBoard(
        plans = listOf(
            MaintenancePlan("all", longPlan, PlanScope.AllRooms, everyDays = 30, startDate = CalendarDate(2026, 11, 2)),
            MaintenancePlan("type", "Pintar", PlanScope.OfType("suite"), everyDays = 365, startDate = CalendarDate(2026, 11, 2)),
            MaintenancePlan("off", longPlan, PlanScope.SomeRooms(setOf("r-1", "r-2")), everyDays = 7, startDate = CalendarDate(2026, 11, 2), active = false),
        ),
        rooms = maintenanceRooms,
        roomTypes = listOf(RoomType("suite", "Suite presidencial con vista al mar y jacuzzi", 4, 900_000), RoomType("double", "Doble", 2, 250_000)),
        today = CalendarDate(2026, 11, 19),
    )

    @Test
    fun maintenancePlans() = checkEveryFrame("mantenimiento, planes") {
        val state = MaintenanceState(isLoading = false, board = planBoard)
        MaintenanceContent(state = state, onIntent = {}, onBack = {}) { MaintenancePlansContent(state = state, onIntent = {}) }
    }

    @Test
    fun maintenancePlanEditor() = checkEveryFrame("plan preventivo") {
        val editor = PlanEditor(
            planId = "off",
            title = longPlan,
            scopeKind = PlanScopeKind.SOME_ROOMS,
            roomIds = setOf("r-1", "r-5"),
            everyDaysText = "365",
            startDate = CalendarDate(2026, 12, 30),
            error = PlanError.InvalidStart,
        )
        EditorFrame { PlanEditorFields(editor = editor, state = MaintenanceState(isLoading = false, board = planBoard, editor = editor), onIntent = {}) }
    }

    @Test
    fun maintenancePlanEditorByType() = checkEveryFrame("plan preventivo por tipo") {
        val editor = PlanEditor(title = "", scopeKind = PlanScopeKind.ROOM_TYPE, roomTypeId = "suite", everyDaysText = "", startDate = CalendarDate(2026, 11, 19), error = PlanError.BlankTitle)
        EditorFrame { PlanEditorFields(editor = editor, state = MaintenanceState(isLoading = false, board = planBoard, editor = editor, isSaving = true), onIntent = {}) }
    }

    @Test
    fun roomHistoryPicker() = checkEveryFrame("historial, elegir habitación") {
        RoomHistoryContent(state = RoomHistoryState(rooms = maintenanceRooms), onIntent = {})
    }

    @Test
    fun roomHistory() = checkEveryFrame("historial de una habitación") {
        val done = task("done", TaskPriority.URGENT, DamageCategory.PLUMBING, TaskState.DONE, assignedTo = "carlos")
            .copy(resolution = TaskResolution(work = longNote, materials = "Empaque", cost = 1_234_500, minutes = 4_320), finishedAt = now)
        val cancelled = task("cancelled", TaskPriority.LOW, DamageCategory.OTHER, TaskState.CANCELLED).copy(cancelReason = longNote)
        val preventive = task("preventive", TaskPriority.NORMAL, DamageCategory.OTHER, TaskState.PENDING)
            .copy(type = TaskType.PREVENTIVE, category = null, description = longPlan, planId = "all", dueDate = CalendarDate(2026, 11, 19))
        val state = RoomHistoryState(
            rooms = maintenanceRooms,
            roomId = "r-1",
            entries = listOf(RoomHistoryEntry(preventive, employeeName, null), RoomHistoryEntry(done, employeeName, technicianUser.fullName), RoomHistoryEntry(cancelled, null, null)),
            hasMore = true,
        )
        RoomHistoryContent(state = state, onIntent = {})
    }

    @Test
    fun maintenanceReport() = checkEveryFrame("reporte de mantenimiento") {
        val month = ReportMonth(2026, 9)
        val report = MaintenanceReport(
            month = month,
            openByPriority = TaskPriority.entries.mapIndexed { index, priority -> OpenTasksOfPriority(priority, if (index == 3) 0 else 1_234, if (index == 3) null else now - (index * 30).hours) },
            startedOnTimePercent = 100,
            startedOnTime = 9_999,
            startedLate = 1_234,
            blockedNights = listOf(BlockedNights(9_999, 30), BlockedNights(null, 1)),
            costs = (4..9).map { MonthCost(ReportMonth(2026, it), 123_456_789, 1_234) },
            readAt = now,
        )
        MaintenanceReportContent(state = MaintenanceReportState(month = month, currentMonth = ReportMonth(2026, 11), report = report, isLoading = true), onIntent = {})
    }

    // ---- Reportes de limpieza (RF-TAR-09), long on purpose

    private val cleaningReport = CleaningReport(
        month = ReportMonth(2026, 11),
        byPerson = listOf(
            CleanerSummary("ana", employeeName, CLEANING_REPORT_TYPES.associateWith { 1_234 }, 9_999, 1_234),
            CleanerSummary("gone", null, emptyMap(), 1, null),
        ),
        byType = CLEANING_REPORT_TYPES.map { CleaningTypeSummary(it, 9_999, 1_234, 1_234, 600) },
        pendingByDay = listOf(
            PendingAtClose(CalendarDate(2026, 11, 20), listOf(
                PendingCleaning(9_999, TaskType.TOUCH_UP, EndedCleaning(CleaningOutcome.DO_NOT_DISTURB, CalendarDate(2026, 11, 30))),
                PendingCleaning(null, TaskType.DEPARTURE, EndedCleaning(CleaningOutcome.DONE, CalendarDate(2026, 11, 30))),
            ), isToday = true),
            PendingAtClose(CalendarDate(2026, 11, 19), List(1_234) { PendingCleaning(1_204, TaskType.STAYOVER) }, isToday = false),
            PendingAtClose(CalendarDate(2026, 11, 18), emptyList(), isToday = false),
        ),
        averageMinutes = 1_234,
        measured = 99_999,
        readAt = now,
    )

    @Test
    fun cleaningReport() = checkEveryFrame("reporte de limpieza") {
        CleaningReportContent(state = CleaningReportState(month = ReportMonth(2026, 11), currentMonth = ReportMonth(2026, 11), report = cleaningReport, isLoading = true), onIntent = {}, onBack = {})
    }

    @Test
    fun cleaningReportPendingDay() = checkEveryFrame("pendientes al cierre de un día") {
        EditorFrame { PendingDayFields(pending = cleaningReport.pendingByDay.first()) }
    }

    @Test
    fun preventiveTaskWithItsFreeDays() = checkEveryFrame("tarea preventiva con días libres") {
        val preventive = task("preventive", TaskPriority.NORMAL, DamageCategory.OTHER, TaskState.PENDING)
            .copy(type = TaskType.PREVENTIVE, category = null, description = longPlan, planId = "all", dueDate = CalendarDate(2026, 11, 19))
        val listing = TaskListing(preventive, 9_999, null, employeeName)
        val days = (0L until 14L).map { CalendarDate(2026, 11, 19).plusDays(it) }
        EditorFrame {
            TaskDetailFields(
                listing = listing,
                state = tasksState.copy(board = TaskBoard(user = technicianUser, tasks = listOf(listing)), openTaskId = "preventive", freeDays = FreeDaysLoad.Loaded("preventive", days)),
                onIntent = {},
            )
        }
    }

    // ---- Limpieza (RF-LIM-01 to RF-LIM-06), long on purpose

    private val housekeeperUser = User("lina", "Lina Marcela Torres Restrepo de la Cruz", "lina@hoteljuanmajestic.com", UserType.BASIC, UserArea.HOUSEKEEPING, active = true)

    private fun cleaningTask(id: String, type: TaskType, assignedTo: String? = null, state: TaskState = TaskState.PENDING) = RoomTask(
        id = id,
        roomId = "r-$id",
        type = type,
        priority = TaskPriority.NORMAL,
        category = null,
        description = "",
        state = state,
        createdBy = "lina",
        createdAt = now - 3.hours,
        assignedTo = assignedTo,
        dueDate = CalendarDate(2026, 11, 18),
    )

    private val cleaningListings = listOf(
        TaskListing(
            cleaningTask("arrival", TaskType.STAYOVER, assignedTo = "lina", state = TaskState.IN_PROGRESS).copy(
                checklist = listOf(
                    TaskChecklistItem("Retirar ropa de cama, toallas, tapetes de baño y cortinas de la ducha para lavar", required = true, done = true),
                    TaskChecklistItem("Limpiar el baño", required = true),
                    TaskChecklistItem("Reponer amenities", required = false, done = true),
                    TaskChecklistItem("Cambiar sábanas", required = true),
                ),
            ),
            9_999,
            housekeeperUser.fullName,
        ),
        TaskListing(cleaningTask("departure", TaskType.DEPARTURE).copy(priority = TaskPriority.URGENT), 1_204, null),
        TaskListing(cleaningTask("deep", TaskType.DEEP), 204, null),
        TaskListing(cleaningTask("touch", TaskType.TOUCH_UP), 305, null),
    )

    private val waitingCleaning = TaskListing(
        cleaningTask("dnd", TaskType.STAYOVER, assignedTo = "lina").copy(state = TaskState.NOT_DONE, notDoneReason = NotDoneReason.DO_NOT_DISTURB, notDoneAt = now - 3.hours),
        1_205,
        housekeeperUser.fullName,
    )

    private val cleaningState = TasksState(
        isLoading = false,
        board = TaskBoard(user = housekeeperUser, tasks = cleaningListings, waiting = listOf(waitingCleaning), arrivalsToday = setOf("r-arrival")),
        now = now,
    )

    @Test
    fun cleaningTasks() = checkEveryFrame("tareas de limpieza") {
        TasksContent(state = cleaningState, onIntent = {})
    }

    @Test
    fun cleaningTasksForReception() = checkEveryFrame("tareas de recepción con filtro") {
        TasksContent(state = cleaningState.copy(board = cleaningState.board.copy(user = receptionUser, tasks = cleaningListings + taskListings)), onIntent = {})
    }

    @Test
    fun cleaningLeftForDoNotDisturb() = checkEveryFrame("limpieza con no molestar") {
        EditorFrame { TaskDetailFields(listing = waitingCleaning, state = cleaningState.copy(openTaskId = "dnd"), onIntent = {}) }
    }

    @Test
    fun freeCleaning() = checkEveryFrame("limpieza libre") {
        EditorFrame { TaskDetailFields(listing = cleaningListings[1], state = cleaningState.copy(openTaskId = "departure"), onIntent = {}) }
    }

    @Test
    fun cleaningInProgress() = checkEveryFrame("limpieza en curso") {
        EditorFrame { TaskDetailFields(listing = cleaningListings.first(), state = cleaningState.copy(openTaskId = "arrival"), onIntent = {}) }
    }

    @Test
    fun checklists() = checkEveryFrame("listas de chequeo") {
        val items = DEFAULT_CHECKLISTS.getValue(TaskType.DEPARTURE) + ChecklistItem("", required = true)
        ChecklistsContent(state = ChecklistsState(isLoading = false, drafts = mapOf(TaskType.DEPARTURE to items), showError = true), onIntent = {}, onBack = {})
    }

    // ---- Objetos olvidados (RF-LIM-07), long on purpose

    private val longObject = "Cargador de computador portátil negro con el cable enredado y una calcomanía de una banda"
    private val lostListings = listOf(
        LostItemListing(LostItem("due", longObject, "r-1", "lina", "Recepción, cajón de abajo junto a la caja fuerte", foundAt = now - (100 * 24).hours, photoId = "p1"), 9_999, housekeeperUser.fullName),
        LostItemListing(LostItem("recent", "Gafas", "r-2", "lina", "Bodega", foundAt = now - 3.hours, isPendingToSend = true), 1_204, housekeeperUser.fullName),
    )
    private val lostState = LostItemsState(isLoading = false, board = LostItemBoard(stored = lostListings), now = now)

    @Test
    fun lostItems() = checkEveryFrame("objetos olvidados") {
        LostItemsContent(state = lostState, onIntent = {}, onBack = {})
    }

    @Test
    fun lostItemsClosed() = checkEveryFrame("objetos entregados y descartados") {
        val returned = LostItemListing(
            lostListings[0].item.copy(state = LostItemState.RETURNED, closedAt = now, returnedTo = "Pedro Antonio Pérez Restrepo de la Cruz", returnedContact = "CC 1.020.304.506"),
            9_999,
            housekeeperUser.fullName,
            employeeName,
        )
        LostItemsContent(state = lostState.copy(tab = LostItemsTab.CLOSED, month = ReportMonth(2026, 11), currentMonth = ReportMonth(2026, 11), closed = listOf(returned)), onIntent = {})
    }

    @Test
    fun lostItemDetail() = checkEveryFrame("objeto olvidado") {
        EditorFrame { LostItemDetailFields(listing = lostListings[0], state = lostState.copy(openItemId = "due", photo = PhotoLoad.Failed("p1")), onIntent = {}) }
    }

    @Test
    fun lostItemReturnForm() = checkEveryFrame("entregar objeto") {
        val form = LostItemForm.Return("due", receiver = "Pedro Antonio Pérez Restrepo de la Cruz", error = LostItemError.BlankReceiver)
        EditorFrame { LostItemFormFields(form = form, state = lostState.copy(form = form), onIntent = {}) }
    }

    @Test
    fun registerLostItem() = checkEveryFrame("registrar objeto olvidado") {
        val state = RegisterLostItemState(description = longObject, place = "Recepción, cajón de abajo junto a la caja fuerte", error = LostItemError.MissingRoom)
        EditorFrame { RegisterLostItemFields(state = state, onIntent = {}, onCancel = {}) }
    }

    @Test
    fun cleaningNotDoneForm() = checkEveryFrame("limpieza no realizada") {
        val form = TaskForm.NotDone("arrival", reason = NotDoneReason.DO_NOT_DISTURB)
        EditorFrame { TaskFormFields(form = form, state = cleaningState.copy(form = form), onIntent = {}) }
    }

    @Test
    fun taskWithAPhotoThatDidNotLoad() = checkEveryFrame("tarea con foto que no cargó") {
        val listing = taskListings[1].copy(task = taskListings[1].task.copy(photoId = "p1"))
        val board = TaskBoard(user = receptionUser, tasks = listOf(listing))
        EditorFrame { TaskDetailFields(listing = listing, state = tasksState.copy(board = board, openTaskId = "returned", photo = PhotoLoad.Failed("p1")), onIntent = {}) }
    }

    @Test
    fun taskFinishForm() = checkEveryFrame("terminar la tarea") {
        val form = TaskForm.Finish("doing", work = longDamage, materials = longNote, costDigits = "1284000", minutesText = "10080", error = TaskError.InvalidMinutes)
        EditorFrame { TaskFormFields(form = form, state = tasksState.copy(form = form, workingTaskId = "doing"), onIntent = {}) }
    }

    @Test
    fun taskReturnForm() = checkEveryFrame("devolver la tarea") {
        val form = TaskForm.Return("doing", error = TaskError.BlankNote)
        EditorFrame { TaskFormFields(form = form, state = tasksState.copy(form = form), onIntent = {}) }
    }

    @Test
    fun taskCancelForm() = checkEveryFrame("cancelar la tarea") {
        val form = TaskForm.Cancel("free", reason = longNote)
        EditorFrame { TaskFormFields(form = form, state = tasksState.copy(form = form), onIntent = {}) }
    }

    @Test
    fun reportDamage() = checkEveryFrame("reportar un daño") {
        val state = ReportDamageState(rooms = null, category = DamageCategory.AIR_CONDITIONING, priority = TaskPriority.HIGH, description = longDamage, error = TaskError.MissingRoom, isSaving = true)
        EditorFrame { ReportDamageFields(state = state, onIntent = {}, onCancel = {}) }
    }

    // The decision of 2026-12-12: the room of a damage is chosen from the list, in the same sheet.
    @Test
    fun reportDamageWithItsRoomChosen() = checkEveryFrame("reportar un daño con la habitación elegida") {
        val rooms = pickerRooms.map { it.toOption().copy(nightlyRate = null, status = null) }
        val state = ReportDamageState(roomNumber = 9_999, rooms = rooms, category = DamageCategory.AIR_CONDITIONING, description = longDamage)
        EditorFrame { ReportDamageFields(state = state, onIntent = {}, onCancel = {}) }
    }

    @Test
    fun reportDamageChoosingTheRoom() = checkEveryFrame("reportar un daño eligiendo la habitación") {
        val rooms = pickerRooms.map { it.toOption().copy(nightlyRate = null, status = null) }
        EditorFrame { ReportRoomPicker(picker = RoomPicker(query = "99"), rooms = rooms, selectedRoomId = "r-9999", onIntent = {}) }
    }

    @Test
    fun reportDamageFromTheBoard() = checkEveryFrame("reportar un daño desde el tablero") {
        val state = ReportDamageState(roomNumber = 1204, roomFixed = true, error = TaskError.MissingCategory)
        EditorFrame { ReportDamageFields(state = state, onIntent = {}, onCancel = {}) }
    }

    // ---- Habitaciones (RF-HAB-01 to RF-HAB-04), long on purpose

    private val doubleType = RoomType("double", "Doble", capacity = 2, baseRate = 250_000)
    private val suiteType = RoomType("suite", "Suite presidencial con jacuzzi y vista al mar", capacity = 12, baseRate = 1_284_000, taxId = "consumption")
    private val oldType = RoomType("old", "Sencilla antigua del primer piso junto a la recepción", capacity = 1, baseRate = 90_000, taxId = "vat", active = false)
    private val boardRooms = listOf(
        BoardRoom(Room("r-101", 101, "double", floor = 1), doubleType),
        BoardRoom(
            Room("r-102", 102, "suite", floor = 1, housekeeping = Housekeeping.DIRTY, housekeepingChangedBy = "ana", housekeepingChangedAt = now),
            suiteType,
            housekeepingChangedByName = employeeName,
        ),
        BoardRoom(
            Room("r-1204", 1_204, "suite", floor = 12, occupancy = Occupancy.OCCUPIED, expectedCheckOutDate = CalendarDate(2026, 11, 22), stayReservationId = "stay"),
            suiteType,
            stay = Reservation(
                id = "stay",
                guestId = "g-ana",
                guestName = "Ana María Rojas Restrepo de la Cruz",
                roomId = "r-1204",
                roomNumber = 1_204,
                stay = Stay(CalendarDate(2026, 11, 20), CalendarDate(2026, 11, 22)),
                adults = 12,
                children = 8,
                nightlyRates = listOf(1_284_000, 1_284_000),
                taxAmount = 0,
                source = ReservationSource.DIRECT,
                state = ReservationState.CHECKED_IN,
            ),
            account = RoomAccount(stayBalance = 2_568_000, unpaidOrderCount = 12, unpaidOrdersAmount = 1_284_000),
            housekeepingChangedByName = employeeName,
        ),
        BoardRoom(Room("r-9999", 9_999, "gone", floor = 99, housekeeping = Housekeeping.CLEANING), type = null),
    )
    private val roomBoard = RoomBoard(
        rooms = boardRooms,
        inactiveRooms = listOf(BoardRoom(Room("r-305", 305, "old", floor = 3, active = false), oldType)),
        types = listOf(doubleType, oldType, suiteType),
        canManage = true,
        canReceiveGuests = true,
        viewer = admin,
        today = CalendarDate(2026, 11, 22),
    )
    private val roomsState = RoomsState(isLoading = false, board = roomBoard, now = now)

    // The board of the design of 2026-12-26, a room for each thing that can come next.
    private val designToday = CalendarDate(2026, 12, 26)
    private fun designStay(id: String, room: Int, guest: String, checkIn: Int, checkOut: Int, state: ReservationState) = Reservation(
        id = id,
        guestId = id,
        guestName = guest,
        roomId = "r-$room",
        roomNumber = room,
        stay = Stay(CalendarDate(2026, 12, checkIn), CalendarDate(2026, 12, checkOut)),
        adults = 2,
        children = 0,
        nightlyRates = List(checkOut - checkIn) { 160_000L },
        taxAmount = 0,
        source = ReservationSource.DIRECT,
        state = state,
    )
    private fun designRoom(number: Int, housekeeping: Housekeeping = Housekeeping.CLEAN) = BoardRoom(
        room = Room("r-$number", number, "double", floor = number / 100, housekeeping = housekeeping, housekeepingChangedAt = Instant.parse("2026-12-26T14:10:00Z")),
        type = doubleType,
        housekeepingChangedByName = "Rosa Díaz",
        knowsReservations = true,
    )
    private fun designOccupied(number: Int, guest: String, checkOut: Int, account: RoomAccount) = designRoom(number).let { free ->
        free.copy(
            room = free.room.copy(occupancy = Occupancy.OCCUPIED, expectedCheckOutDate = CalendarDate(2026, 12, checkOut)),
            stay = designStay("s-$number", number, guest, 25, checkOut, ReservationState.CHECKED_IN),
            account = account,
        )
    }
    private fun designArrival(number: Int, guest: String, housekeeping: Housekeeping = Housekeeping.CLEAN) =
        designRoom(number, housekeeping).copy(arrival = designStay("a-$number", number, guest, 26, 28, ReservationState.CONFIRMED), arrivesToday = true)
    private fun designTask(number: Int, type: TaskType, priority: TaskPriority = TaskPriority.NORMAL) = RoomTask(
        id = "t-$number", roomId = "r-$number", type = type, priority = priority, category = null, description = "El aire gotea sobre la cama", state = TaskState.PENDING, createdBy = "ana",
    )
    private val settled = RoomAccount(stayBalance = 0)
    private val designRooms = listOf(
        designOccupied(201, "Carlos Medina", 27, settled),
        designArrival(202, "Andrea Castillo"),
        designArrival(203, "Ricardo Téllez", Housekeeping.DIRTY).copy(openTasks = listOf(designTask(203, TaskType.DEPARTURE))),
        designOccupied(204, "Marta Lucía Peña", 26, RoomAccount(stayBalance = 160_000, unpaidOrderCount = 1, unpaidOrdersAmount = 46_000)),
        designRoom(206, Housekeeping.CLEANING).copy(cleanerName = "Rosa Díaz", openTasks = listOf(designTask(206, TaskType.DEPARTURE))),
        designOccupied(302, "Daniela Vargas", 26, settled),
        designRoom(303),
        designRoom(304, Housekeeping.DIRTY).copy(openTasks = listOf(designTask(304, TaskType.CORRECTIVE, TaskPriority.URGENT))),
        designRoom(305).copy(block = RoomBlock("b", "r-305", Stay(designToday, CalendarDate(2026, 12, 29)), "Aire", "t-305", "carlos"), openTasks = listOf(designTask(305, TaskType.CORRECTIVE))),
        designOccupied(306, "Paola Rincón", 30, settled),
    )
    private val designState = RoomsState(
        isLoading = false,
        board = roomBoard.copy(rooms = designRooms, inactiveRooms = emptyList(), today = designToday),
        now = Instant.parse("2026-12-26T16:00:00Z"),
    )

    /** The detail beside the board from 760 dp on; in the narrower frames, only the board. */
    @Test
    fun roomsWithWhatComesNext() = checkEveryFrame("habitaciones con lo que sigue", snapshots = snapshots + LayoutFrame(1024.dp, 1f, darkTheme = true)) {
        BoxWithConstraints {
            val beside = maxWidth >= MajesticSizes.twoColumnsWidth
            RoomsContent(state = designState.copy(openRoomId = "r-204".takeIf { beside }, detailBeside = beside), onIntent = {})
        }
    }

    @Test
    fun roomDetailOfEveryState() = designRooms.forEach { room ->
        checkEveryFrame("detalle de la ${room.room.number}", snapshots = listOf(LayoutFrame(360.dp, 1f))) {
            EditorFrame { RoomDetailCard(room = room, state = designState, onIntent = {}) }
        }
    }

    private val roomTypeCatalog = RoomTypeCatalog(types = listOf(doubleType, oldType, suiteType), taxes = taxes)

    @Test
    fun rooms() = checkEveryFrame("habitaciones") {
        RoomsContent(state = roomsState, onIntent = {}, onBack = {})
    }

    @Test
    fun roomsAskingBeforeCancellingACleaning() = checkEveryFrame("habitaciones confirmando limpia a mano") {
        RoomsContent(state = roomsState.copy(confirmingCleanRoomId = "r-101"), onIntent = {}, onBack = {})
    }

    @Test
    fun roomsOfAnEmployee() = checkEveryFrame("habitaciones de un empleado") {
        RoomsContent(state = RoomsState(isLoading = false, board = roomBoard.copy(inactiveRooms = emptyList(), canManage = false, canReceiveGuests = false), filter = RoomStatus.OCCUPIED), onIntent = {})
    }

    @Test
    fun roomsWithoutTypes() = checkEveryFrame("habitaciones sin tipos") {
        RoomsContent(state = RoomsState(isLoading = false, board = RoomBoard(canManage = true)), onIntent = {})
    }

    @Test
    fun roomDetail() = checkEveryFrame("habitación por limpiar") {
        EditorFrame { RoomDetailFields(room = boardRooms[1], state = roomsState.copy(markingRoomId = "r-102"), onIntent = {}) }
    }

    @Test
    fun roomDetailOccupied() = checkEveryFrame("habitación ocupada") {
        EditorFrame { RoomDetailFields(room = boardRooms[2], state = roomsState, onIntent = {}) }
    }

    @Test
    fun roomDetailAvailableForACheckIn() = checkEveryFrame("habitación disponible para check-in") {
        EditorFrame { RoomDetailFields(room = boardRooms[0], state = roomsState, onIntent = {}) }
    }

    @Test
    fun roomForm() = checkEveryFrame("datos de la habitación") {
        val form = RoomForm(roomId = "r-305", numberText = "9999", floorText = "99", roomTypeId = "old", active = false, error = RoomError.DuplicateNumber)
        EditorFrame { RoomFormFields(form = form, state = roomsState.copy(form = form), onIntent = {}) }
    }

    @Test
    fun roomTypes() = checkEveryFrame("tipos de habitación") {
        RoomTypesContent(state = RoomTypesState(isLoading = false, catalog = roomTypeCatalog), onIntent = {}, onBack = {})
    }

    @Test
    fun roomTypeForm() = checkEveryFrame("tipo de habitación") {
        val form = RoomTypeForm(typeId = "old", name = oldType.name, capacityText = "12", rateDigits = "1284000", taxId = "vat", active = false, error = RoomError.DuplicateTypeName)
        EditorFrame { RoomTypeFormFields(form = form, state = RoomTypesState(isLoading = false, catalog = roomTypeCatalog, form = form), onIntent = {}) }
    }

    // ---- Reservations (M11), with long names, large amounts and the longest dates

    private val longGuest = Guest(
        id = "g-ana",
        fullName = "Ana María Rojas Restrepo de la Cruz",
        phone = "+57 310 555 1234 ext. 108",
        documentType = DocumentType.PASSPORT,
        documentNumber = "AB1234567890",
    )
    private val suite = RoomType("suite", "Suite presidencial con jacuzzi y vista al mar", capacity = MAX_ROOM_CAPACITY, baseRate = 1_284_000, taxId = "vat")
    private val freeRooms = listOf(
        AvailableRoom(Room("r-1204", 1204, "suite", floor = 12), suite, nightlyRate = 1_284_000, taxRate = 1_900),
        AvailableRoom(Room("r-9999", 9999, "suite", floor = 99), suite, nightlyRate = 1_284_000, taxRate = 1_900),
    )
    private val longStay = Stay(CalendarDate(2026, 12, 28), CalendarDate(2027, 1, 27))
    private val reservationsList = listOf(
        Reservation(
            id = "r1",
            guestId = "g-ana",
            guestName = longGuest.fullName,
            roomId = "r-1204",
            roomNumber = 1204,
            stay = longStay,
            adults = 12,
            children = 8,
            nightlyRates = List(longStay.nightCount) { 1_284_000L },
            taxAmount = 6_150_252,
            source = ReservationSource.WHATSAPP,
            notes = "Llega en el último vuelo de la noche; pidió cuna, cama extra, almohadas sin plumas y que la habitación quede lejos del ascensor y de la piscina.",
        ),
        Reservation(
            id = "r2",
            guestId = "g-luis",
            guestName = "Luis",
            roomId = "r-9999",
            roomNumber = 9999,
            stay = Stay(CalendarDate(2026, 12, 30), CalendarDate(2026, 12, 31)),
            adults = 1,
            children = 0,
            nightlyRates = listOf(250_000),
            taxAmount = 0,
            source = ReservationSource.DIRECT,
        ),
    )

    private val longToday = TodayReservations(
        today = CalendarDate(2026, 12, 28),
        arrivals = listOf(TodayArrival(reservationsList.first(), RoomStatus.CLEANING), TodayArrival(reservationsList.last(), null)),
        overdue = listOf(reservationsList.first().copy(id = "late", stay = Stay(CalendarDate(2026, 12, 24), CalendarDate(2026, 12, 30)))),
    )
    private val longHistory = ReservationHistory(
        createdByName = admin.fullName,
        entries = listOf(
            ReservationHistoryEntry(
                ReservationEvent(
                    id = "e1",
                    type = ReservationEventType.MODIFIED,
                    by = "admin",
                    at = Instant.parse("2026-12-20T15:00:00Z"),
                    before = reservationsList.first().snapshot().copy(stay = Stay(CalendarDate(2026, 12, 1), CalendarDate(2026, 12, 31)), roomNumber = 9999, adults = 1),
                    after = reservationsList.first().snapshot(),
                ),
                byName = employeeName,
            ),
            ReservationHistoryEntry(ReservationEvent(id = "e2", type = ReservationEventType.CANCELLED, by = "x", at = null, reason = reservationsList.first().notes), byName = null),
        ),
    )

    @Test
    fun reservations() = checkEveryFrame("reservas") {
        ReservationsContent(
            state = ReservationsState(tab = ReservationsTab.UPCOMING, isLoading = false, reservations = reservationsList, query = "Ana María Rojas Restrepo de la Cruz"),
            onIntent = {},
            onBack = {},
        )
    }

    @Test
    fun reservationsWithTheLaterOnes() = checkEveryFrame("reservas con las siguientes") {
        ReservationsContent(
            state = ReservationsState(
                tab = ReservationsTab.UPCOMING,
                isLoading = false,
                later = reservationsList,
                laterLoad = LaterLoad.FAILED,
            ),
            onIntent = {},
        )
    }

    @Test
    fun reservationsWithoutArrivalsSoon() = checkEveryFrame("reservas sin llegadas pronto") {
        ReservationsContent(state = ReservationsState(tab = ReservationsTab.UPCOMING, isLoading = false, laterLoad = LaterLoad.LOADING), onIntent = {})
    }

    @Test
    fun reservationsCalendarWithABlockWithNoEndDate() = checkEveryFrame("calendario con bloqueo sin fecha de fin") {
        val period = OccupancyPeriod.from(CalendarDate(2026, 12, 28), OccupancySpan.MONTH)
        val room = freeRooms.last().room
        val block = RoomBlock("open-block", room.id, BlockDays(CalendarDate(2026, 11, 2), until = null), longDamage, "doing", "carlos")
        ReservationsContent(
            state = ReservationsState(
                tab = ReservationsTab.CALENDAR,
                isLoading = false,
                calendarToday = CalendarDate(2026, 12, 28),
                calendarPeriod = period,
                occupancy = OccupancyCalendar(period = period, rooms = listOf(OccupancyRoom(room, null, emptyList(), blocks = listOf(block)))),
            ),
            onIntent = {},
        )
    }

    @Test
    fun roomsWithABlockWithNoEndDate() = checkEveryFrame("habitación fuera de servicio sin fecha de fin") {
        val room = Room("r-1310", 1_310, "suite", floor = 13, blockedSince = CalendarDate(2026, 11, 2))
        val blocked = BoardRoom(room, null, block = RoomBlock("open-block", room.id, BlockDays(CalendarDate(2026, 11, 2), until = null), longDamage, "doing", "carlos"))
        RoomsContent(state = roomsState.copy(board = roomBoard.copy(rooms = roomBoard.rooms + blocked), openRoomId = room.id), onIntent = {}, onBack = {})
    }

    @Test
    fun reservationsToday() = checkEveryFrame("reservas de hoy") {
        ReservationsContent(state = ReservationsState(isLoading = false, reservations = reservationsList, today = longToday), onIntent = {})
    }

    @Test
    fun reservationsCalendar() = checkEveryFrame("calendario de reservas") {
        val period = OccupancyPeriod.from(CalendarDate(2026, 12, 28), OccupancySpan.MONTH)
        val suiteRoom = freeRooms.first().room
        ReservationsContent(
            state = ReservationsState(
                tab = ReservationsTab.CALENDAR,
                isLoading = false,
                calendarToday = CalendarDate(2026, 12, 28),
                calendarPeriod = period,
                occupancy = OccupancyCalendar(
                    period = period,
                    rooms = listOf(
                        OccupancyRoom(suiteRoom, suite.name, listOf(reservationsList.first().copy(state = ReservationState.CHECKED_IN))),
                        OccupancyRoom(
                            freeRooms.last().room,
                            null,
                            listOf(reservationsList.last()),
                            blocks = listOf(RoomBlock("calendar-block", freeRooms.last().room.id, Stay(CalendarDate(2026, 12, 2), CalendarDate(2026, 12, 9)), longDamage, "doing", "carlos")),
                        ),
                    ),
                ),
            ),
            onIntent = {},
        )
    }

    // The day of the design of 2026-12-26, with an arrival for each state of its room.
    private val designFrontDesk = run {
        fun arrival(id: String, room: Int, guest: String, checkOut: Int, status: RoomStatus, cleaning: RoomTask? = null) =
            TodayArrival(designStay(id, room, guest, 26, checkOut, ReservationState.CONFIRMED), status, cleaning)
        val cleaning = RoomTask("c", "r-203", TaskType.DEPARTURE, TaskPriority.NORMAL, null, "", TaskState.PENDING, createdBy = "app", createdAt = now)
        val departures = listOf(
            designStay("marta", 204, "Marta Lucía Peña", 24, 26, ReservationState.CHECKED_IN),
            designStay("daniela", 302, "Daniela Vargas Restrepo de la Cruz", 24, 25, ReservationState.CHECKED_IN).let { it.copy(paidAmount = it.total) },
        )
        TodayReservations(
            today = designToday,
            arrivals = listOf(
                arrival("andrea", 202, "Andrea Castillo", 28, RoomStatus.AVAILABLE),
                arrival("ricardo", 203, "Ricardo Téllez", 27, RoomStatus.DIRTY, cleaning),
                arrival("lucia", 205, "Lucía Herrera", 29, RoomStatus.DIRTY, cleaning.copy(priority = TaskPriority.URGENT)),
                arrival("sara", 206, "Sara León", 28, RoomStatus.CLEANING),
                arrival("ivan", 302, "Iván Rueda", 28, RoomStatus.OCCUPIED),
                arrival("laura", 305, "Laura Nieto", 28, RoomStatus.MAINTENANCE),
            ),
            departures = departures,
            inHouse = departures + designStay("julian", 301, "Julián Ortiz", 25, 28, ReservationState.CHECKED_IN),
        )
    }

    private fun designDayState(hidden: Boolean, tab: ReservationsTab = ReservationsTab.TODAY, query: String = ""): ReservationsState {
        val read = OccupancyPeriod.from(designToday)
        val stays = (designFrontDesk.inHouse + designFrontDesk.arrivals.dropLast(1).map { it.reservation }).groupBy { it.roomNumber }
        val calendarRooms = (201..206).plus(301..306).map { number ->
            val block = RoomBlock("b-$number", "r-$number", Stay(designToday, designToday.plusDays(3)), "Aire", "d", "carlos").takeIf { number == 305 }
            OccupancyRoom(Room("r-$number", number, "double", floor = number / 100), "Doble", stays[number].orEmpty().filter { it.holdsANightIn(read) }, listOfNotNull(block))
        }
        return ReservationsState(
            tab = tab,
            isLoading = false,
            reservations = reservationsList,
            today = designFrontDesk,
            query = query,
            isDayPanelHidden = hidden,
            calendarBeside = true,
            calendarToday = designToday,
            calendarPeriod = if (hidden) read else read.copy(span = OccupancySpan.WEEK),
            occupancy = OccupancyCalendar(read, calendarRooms),
        )
    }

    private val wideFrames = listOf(LayoutFrame(760.dp, 1f), LayoutFrame(1024.dp, 1f), LayoutFrame(1024.dp, 1.3f))

    @Test
    fun reservationsDayAndCalendar() = checkEveryFrame("reservas con el panel del día", snapshots = snapshots + LayoutFrame(1024.dp, 1f, darkTheme = true)) {
        ReservationsContent(state = designDayState(hidden = false), onIntent = {})
    }

    @Test
    fun reservationsWithTheDayPanelHidden() = checkEveryFrame("reservas con el panel oculto", frames = wideFrames, snapshots = wideFrames.take(2)) {
        ReservationsContent(state = designDayState(hidden = true), onIntent = {})
    }

    @Test
    fun reservationsPanelWithTheGuestsInHouse() = checkEveryFrame("panel con los huéspedes en casa", frames = wideFrames, snapshots = wideFrames.take(1)) {
        ReservationsContent(state = designDayState(hidden = false, tab = ReservationsTab.IN_HOUSE), onIntent = {})
    }

    @Test
    fun reservationsPanelWithTheUpcoming() = checkEveryFrame("panel con las próximas", frames = wideFrames, snapshots = wideFrames.take(1)) {
        ReservationsContent(state = designDayState(hidden = false, tab = ReservationsTab.UPCOMING), onIntent = {})
    }

    @Test
    fun reservationsSearchWithoutMatches() = checkEveryFrame("reservas sin coincidencias") {
        ReservationsContent(state = designDayState(hidden = false, query = "Nadie").copy(isSearching = true), onIntent = {})
    }

    @Test
    fun reservationsTodayEmpty() = checkEveryFrame("reservas de hoy vacías") {
        ReservationsContent(state = ReservationsState(isLoading = false, today = TodayReservations(CalendarDate(2026, 12, 28))), onIntent = {})
    }

    @Test
    fun overdueReservationDetail() = checkEveryFrame("reserva sin llegar") {
        val state = ReservationsState(isLoading = false, today = longToday, openReservationId = "late", history = HistoryLoad.Loaded(longHistory), closeError = ReservationError.Changed)
        EditorFrame { ReservationDetailContent(reservation = state.openReservation!!, state = state, onIntent = {}) }
    }

    @Test
    fun reservationBeingCancelled() = checkEveryFrame("reserva por cancelar") {
        val state = ReservationsState(
            isLoading = false,
            reservations = reservationsList,
            openReservationId = "r1",
            history = HistoryLoad.Failed,
            cancelReason = reservationsList.first().notes,
            isClosing = true,
        )
        EditorFrame { ReservationDetailContent(reservation = state.openReservation!!, state = state, onIntent = {}) }
    }

    @Test
    fun reservationsEmpty() = checkEveryFrame("reservas vacías") {
        ReservationsContent(state = ReservationsState(isLoading = false), onIntent = {})
    }

    @Test
    fun reservationDetail() = checkEveryFrame("detalle de la reserva") {
        EditorFrame { ReservationDetailFields(reservationsList.first()) }
    }

    @Test
    fun newReservationOfAnAdministrator() = checkEveryFrame("nueva reserva") {
        NewReservationContent(
            state = NewReservationState(
                isStarting = false,
                today = CalendarDate(2026, 12, 28),
                canChangeRate = true,
                stay = longStay,
                adults = 12,
                children = 8,
                roomSearch = RoomSearch.Found(freeRooms),
                roomId = "r-1204",
                guest = longGuest,
                source = ReservationSource.WHATSAPP,
                rateText = "1284000",
                notes = reservationsList.first().notes,
                error = ReservationError.NightsTaken(listOf(CalendarDate(2026, 12, 31), CalendarDate(2027, 1, 1))),
            ),
            onIntent = {},
            onBack = {},
        )
    }

    @Test
    fun reservationBeingChanged() = checkEveryFrame("modificar reserva") {
        NewReservationContent(
            state = NewReservationState(
                isStarting = false,
                changing = reservationsList.first(),
                today = CalendarDate(2026, 12, 28),
                stay = longStay,
                adults = 12,
                children = 8,
                roomSearch = RoomSearch.Found(freeRooms),
                roomId = "r-1204",
                guest = longGuest,
                rateText = "1284000",
            ),
            onIntent = {},
            onBack = {},
        )
    }

    @Test
    fun newReservationSearchingOtherNights() = checkEveryFrame("nueva reserva buscando otras noches") {
        NewReservationContent(
            state = NewReservationState(
                isStarting = false,
                today = CalendarDate(2026, 12, 28),
                walkIn = true,
                stay = longStay,
                adults = 12,
                children = 8,
                roomSearch = RoomSearch.Searching,
                previousRooms = freeRooms,
                roomId = "r-1204",
                guest = longGuest,
            ),
            onIntent = {},
            onBack = {},
        )
    }

    @Test
    fun reservationThatCouldNotBeChanged() = checkEveryFrame("reserva que no se pudo abrir") {
        NewReservationContent(state = NewReservationState(isStarting = false, loadError = ReservationError.Changed), onIntent = {}, onBack = {})
    }

    @Test
    fun newReservationSearchingTheGuest() = checkEveryFrame("nueva reserva buscando huésped") {
        NewReservationContent(
            state = NewReservationState(
                isStarting = false,
                today = CalendarDate(2026, 12, 28),
                stay = longStay,
                roomSearch = RoomSearch.Found(emptyList()),
                guestQuery = "Ana María Rojas Restrepo de la Cruz",
                guestSearch = GuestSearch.Found(listOf(longGuest, longGuest.copy(id = "g-2", documentType = null, documentNumber = null))),
            ),
            onIntent = {},
            onBack = {},
        )
    }

    @Test
    fun newReservationWithTheLastGuests() = checkEveryFrame("nueva reserva con los últimos huéspedes") {
        NewReservationContent(
            state = NewReservationState(
                isStarting = false,
                today = CalendarDate(2026, 12, 28),
                stay = longStay,
                roomSearch = RoomSearch.Found(emptyList()),
                recentGuests = listOf(longGuest, longGuest.copy(id = "g-2", documentType = null, documentNumber = null)),
            ),
            onIntent = {},
            onBack = {},
        )
    }

    @Test
    fun newReservationWithoutDays() = checkEveryFrame("nueva reserva sin fechas") {
        NewReservationContent(
            state = NewReservationState(isStarting = false, today = CalendarDate(2026, 12, 28), guestSearch = GuestSearch.Failed(GuestError.NoConnection)),
            onIntent = {},
            onBack = {},
        )
    }

    @Test
    fun guestForm() = checkEveryFrame("datos del huésped") {
        val form = GuestForm(
            existing = longGuest,
            fullName = longGuest.fullName,
            phone = longGuest.phone,
            documentType = DocumentType.PASSPORT,
            documentNumber = "AB1234567890",
            nationality = "República Bolivariana de Venezuela",
            email = "ana.maria.rojas.restrepo.de.la.cruz@correo-electronico.com",
            error = GuestError.DuplicateDocument,
        )
        EditorFrame { GuestFormFields(form = form, isSaving = true, onIntent = {}) }
    }

    @Test
    fun more() = checkEveryFrame("más") {
        MoreScreen(state = MainState(employee = admin, navigation = navigationFor(admin)), onOpenSection = {}, onIntent = {})
    }

    // RNF-19: on the development project the version says "pruebas".
    @Test
    fun moreOnDevelopment() = checkEveryFrame("más en pruebas") {
        MoreScreen(state = MainState(employee = admin, navigation = navigationFor(admin), environment = AppEnvironment.Development), onOpenSection = {}, onIntent = {})
    }

    // Decision 7A of 2026-12-11: each row of "Más" shows what its icon would warn about.
    @Test
    fun moreWithCounters() = checkEveryFrame("más con contadores") {
        MoreScreen(
            state = MainState(
                employee = admin,
                navigation = navigationFor(admin),
                pendingOrderCount = 3,
                taskAlerts = TaskAlerts(urgentNotStarted = 2, needingAttention = 120),
                lowStockCount = 7,
            ),
            onOpenSection = {},
            onIntent = {},
        )
    }

    // ---- The panel "Inicio" of the administrators (RF-EMP-08), long on purpose

    private val hotelDay = HotelDaySources(
        board = roomBoard,
        reservations = longToday,
        tasks = TaskBoard(user = admin, tasks = taskListings),
        working = listOf(
            WorkingEntry(OpenEntry(openEntry, forgottenAt = Instant.parse("2026-11-20T03:02:00Z")), employeeName),
            WorkingEntry(OpenEntry(openEntry.copy(id = "a-2"), forgottenAt = now - 2.hours), employeeName),
        ),
        pendingCollection = PendingCollection(inProgressCount = 12, inProgressAmount = 1_198_000, closedCount = 3, closedAmount = 86_000),
    )
    private val dayMoney = DayMoney(
        today = PaymentTotals(count = 1_284, amount = 17_338_500, tips = 1_092_000),
        cash = CashStatus(lastClosingAt = Instant.parse("2026-11-19T04:40:00Z"), unclosedPayments = 1_204, fromBeforeToday = true),
    )

    @Test
    fun home() = checkEveryFrame("inicio") {
        HomeContent(state = HomeState(sources = hotelDay, money = MoneyLoad.Loaded(dayMoney), now = now), onIntent = {})
    }

    @Test
    fun homeWithLowStock() = checkEveryFrame("inicio con stock bajo") {
        HomeContent(state = HomeState(sources = hotelDay, money = MoneyLoad.Loaded(dayMoney), now = now, lowStockCount = 1_284), onIntent = {})
    }

    @Test
    fun homeWithAnUrgentTaskToAssign() = checkEveryFrame("inicio con una urgente") {
        HomeContent(state = homeWith(task("free", TaskPriority.URGENT, DamageCategory.AIR_CONDITIONING, TaskState.PENDING), assignedToName = null), onIntent = {})
    }

    @Test
    fun homeWithAnUrgentTaskOfSomeone() = checkEveryFrame("inicio con una urgente asignada") {
        HomeContent(state = homeWith(task("taken", TaskPriority.URGENT, DamageCategory.AIR_CONDITIONING, TaskState.PENDING, assignedTo = "carlos"), technicianUser.fullName), onIntent = {})
    }

    @Test
    fun homeWithSeveralUrgentTasks() = checkEveryFrame("inicio con varias urgentes") {
        val listings = (1..12).map { TaskListing(task("free-$it", TaskPriority.URGENT, DamageCategory.PLUMBING, TaskState.PENDING), it, assignedToName = null) }
        HomeContent(state = HomeState(sources = hotelDay.copy(tasks = TaskBoard(user = admin, tasks = listings)), money = MoneyLoad.Loaded(dayMoney), now = now), onIntent = {})
    }

    @Test
    fun homeWithNothingToAttend() = checkEveryFrame("inicio sin pendientes") {
        val quiet = hotelDay.copy(tasks = TaskBoard(user = admin), working = emptyList())
        HomeContent(state = HomeState(sources = quiet, money = MoneyLoad.Loading, now = now), onIntent = {})
    }

    private fun homeWith(urgent: RoomTask, assignedToName: String?) = HomeState(
        sources = hotelDay.copy(tasks = TaskBoard(user = admin, tasks = listOf(TaskListing(urgent, 1_204, assignedToName)))),
        money = MoneyLoad.Loaded(dayMoney),
        now = now,
        lowStockCount = 3,
    )

    @Test
    fun homeWithoutTheMoney() = checkEveryFrame("inicio sin el dinero") {
        HomeContent(state = HomeState(sources = hotelDay, money = MoneyLoad.Failed, now = now), onIntent = {}, onBack = {})
    }

    @Test
    fun homeThatCouldNotLoad() = checkEveryFrame("inicio sin conexión") {
        HomeContent(state = HomeState(loadFailed = true, now = now), onIntent = {})
    }

    // ---- Stays (M12): the check-in and the guests in the hotel, long on purpose

    private val longCompanions = listOf(
        StayCompanion("Juan Sebastián Rojas Restrepo de la Cruz", adult = true, documentType = DocumentType.PASSPORT, documentNumber = "AB1234567890"),
        StayCompanion("Sofía", adult = false),
    )
    private val checkedInStay = reservationsList.first().copy(
        state = ReservationState.CHECKED_IN,
        companions = longCompanions,
        checkedInAt = Instant.parse("2026-12-28T23:59:00Z"),
        stay = Stay(CalendarDate(2026, 12, 24), CalendarDate(2026, 12, 27)),
    )
    private val longCheckInForm = CheckInForm(
        documentType = DocumentType.PASSPORT,
        documentNumber = "AB1234567890",
        nationality = "República Bolivariana de Venezuela",
        companions = listOf(
            CompanionFields(adult = true, fullName = "Juan Sebastián Rojas Restrepo de la Cruz", documentType = DocumentType.PPT, documentNumber = "PPT-1234567890123"),
            CompanionFields(adult = false, fullName = "Sofía Rojas Restrepo de la Cruz y Martínez"),
        ),
        handoverReason = reservationsList.first().notes,
    )

    private fun checkInStart(byAdministrator: Boolean) = CheckInStart(
        reservation = reservationsList.first().copy(adults = 2, children = 1),
        guest = longGuest,
        room = freeRooms.first().room.copy(housekeeping = Housekeeping.CLEANING),
        today = CalendarDate(2026, 12, 28),
        byAdministrator = byAdministrator,
    )

    @Test
    fun reservationsInHouse() = checkEveryFrame("huéspedes en casa") {
        val leavingToday = reservationsList.last().copy(id = "today", state = ReservationState.CHECKED_IN, stay = Stay(CalendarDate(2026, 12, 27), CalendarDate(2026, 12, 28)))
        ReservationsContent(
            state = ReservationsState(tab = ReservationsTab.IN_HOUSE, isLoading = false, today = longToday.copy(inHouse = listOf(checkedInStay, leavingToday))),
            onIntent = {},
        )
    }

    @Test
    fun reservationsInHouseEmpty() = checkEveryFrame("nadie en casa") {
        ReservationsContent(state = ReservationsState(tab = ReservationsTab.IN_HOUSE, isLoading = false, today = TodayReservations(CalendarDate(2026, 12, 28))), onIntent = {})
    }

    @Test
    fun stayDetail() = checkEveryFrame("detalle de la estadía") {
        val history = longHistory.copy(
            entries = listOf(
                ReservationHistoryEntry(
                    ReservationEvent(id = "e3", type = ReservationEventType.CHECKED_IN, by = "admin", at = Instant.parse("2026-12-24T23:59:00Z"), reason = reservationsList.first().notes),
                    byName = employeeName,
                ),
            ),
        )
        val state = ReservationsState(isLoading = false, today = longToday.copy(inHouse = listOf(checkedInStay)), openReservationId = checkedInStay.id, history = HistoryLoad.Loaded(history))
        EditorFrame { ReservationDetailContent(reservation = checkedInStay, state = state, onIntent = {}) }
    }

    @Test
    fun arrivalReadyForTheCheckIn() = checkEveryFrame("llegada lista para el check-in") {
        val arriving = reservationsList.first().copy(stay = Stay(CalendarDate(2026, 12, 28), CalendarDate(2027, 1, 27)))
        val state = ReservationsState(
            isLoading = false,
            today = longToday.copy(arrivals = listOf(TodayArrival(arriving, RoomStatus.AVAILABLE))),
            openReservationId = arriving.id,
            history = HistoryLoad.Loading,
        )
        EditorFrame { ReservationDetailContent(reservation = arriving, state = state, onIntent = {}) }
    }

    @Test
    fun checkInHandedOverByAnAdministrator() = checkEveryFrame("check-in de una habitación sin limpiar") {
        CheckInContent(
            state = CheckInState(
                isLoading = false,
                start = checkInStart(byAdministrator = true),
                alternatives = RoomSearch.Found(freeRooms),
                handOverAnyway = true,
                form = longCheckInForm,
                error = ReservationError.BlankReason,
            ),
            onIntent = {},
            onBack = {},
        )
    }

    @Test
    fun checkInInAnotherRoom() = checkEveryFrame("check-in en otra habitación") {
        CheckInContent(
            state = CheckInState(
                isLoading = false,
                start = checkInStart(byAdministrator = false),
                alternatives = RoomSearch.Found(freeRooms.map { it.copy(room = it.room.copy(id = it.room.id + "-other")) }),
                otherRoomId = "r-9999-other",
                form = longCheckInForm.copy(dataConsent = true),
                error = ReservationError.IncompleteCompanion(0),
            ),
            onIntent = {},
            onBack = {},
        )
    }

    @Test
    fun checkInChoosingAnotherRoom() = checkEveryFrame("check-in eligiendo otra habitación") {
        CheckInContent(
            state = CheckInState(
                isLoading = false,
                start = checkInStart(byAdministrator = false),
                alternatives = RoomSearch.Found(freeRooms.map { it.copy(room = it.room.copy(id = it.room.id + "-other")) }),
                form = longCheckInForm,
            ),
            onIntent = {},
            onBack = {},
        )
    }

    // RF-RES-03: many rooms of three types, the largest number and rate, and one still to be cleaned.
    private val pickerTypes = listOf(
        suite,
        RoomType("double", "Doble", capacity = 2, baseRate = 119_000),
        RoomType("family", "Familiar con balcón y vista a la piscina", capacity = 6, baseRate = 999_999_999),
    )
    private val pickerRooms = (9_970..9_999).mapIndexed { index, number ->
        val type = pickerTypes[index % pickerTypes.size]
        val room = Room("r-$number", number, type.id, floor = 99).let { if (index == 4) it.copy(housekeeping = Housekeeping.DIRTY) else it }
        AvailableRoom(room, type, nightlyRate = type.baseRate, taxRate = 0)
    }

    @Test
    fun roomPickerWithManyRooms() = checkEveryFrame("selector de habitación") {
        EditorFrame {
            RoomPickerFields(picker = RoomPicker(), rooms = pickerRooms.map { it.toOption() }, selectedRoomId = "r-9971", onPickerIntent = {}, onSelect = {})
        }
    }

    @Test
    fun roomPickerNarrowedWithoutMatches() = checkEveryFrame("selector de habitación sin resultados") {
        EditorFrame {
            RoomPickerFields(picker = RoomPicker(query = "77", typeId = "family"), rooms = pickerRooms.map { it.toOption() }, selectedRoomId = null, onPickerIntent = {}, onSelect = {})
        }
    }

    // RF-ORD-03: the occupied rooms of an order, with long guests for reception and one room without a stay.
    private val orderRoomOptions = pickerRooms.mapIndexed { index, room ->
        room.toOption().copy(nightlyRate = null, status = null, guestName = if (index == 3) null else "María Fernanda Restrepo de la Cruz Villegas $index")
    }

    @Test
    fun orderRoomWithGuests() = checkEveryFrame("habitación del pedido con huéspedes") {
        val state = AddOrderState(orderRooms = orderRoomOptions, roomPicker = RoomPicker(query = "María", byGuest = true), destination = OrderDestination.Room(9_970))
        EditorFrame { OrderRoomChoice(state = state, onIntent = {}) }
    }

    @Test
    fun orderRoomForService() = checkEveryFrame("habitación del pedido para el mesero") {
        val state = AddOrderState(orderRooms = orderRoomOptions.map { it.copy(guestName = null) })
        EditorFrame { OrderRoomChoice(state = state, onIntent = {}) }
    }

    @Test
    fun orderRoomWithoutOccupiedRooms() = checkEveryFrame("habitación del pedido sin ocupadas") {
        EditorFrame {
            OrderRoomChoice(state = AddOrderState(orderRooms = emptyList()), onIntent = {})
            OrderRoomChoice(state = AddOrderState(orderRoomsFailed = true), onIntent = {})
        }
    }

    @Test
    fun checkInOfAnotherDay() = checkEveryFrame("check-in de otro día") {
        CheckInContent(state = CheckInState(isLoading = false, loadError = ReservationError.NotArrivalDay), onIntent = {}, onBack = {})
    }

    @Test
    fun walkInOfAnAdministrator() = checkEveryFrame("llega ahora") {
        NewReservationContent(
            state = NewReservationState(
                isStarting = false,
                today = CalendarDate(2026, 12, 28),
                canChangeRate = true,
                walkIn = true,
                stay = Stay(CalendarDate(2026, 12, 28), CalendarDate(2027, 1, 27)),
                adults = 2,
                children = 1,
                roomSearch = RoomSearch.Found(freeRooms.map { it.copy(room = it.room.copy(housekeeping = Housekeeping.DIRTY)) }),
                roomId = "r-1204",
                guest = longGuest,
                rateText = "1284000",
                checkInForm = longCheckInForm,
                error = ReservationError.NoDataConsent,
            ),
            onIntent = {},
            onBack = {},
        )
    }

    // ---- Payments of the stay (RF-EST-09), with the largest amounts

    private val owingStay = checkedInStay.copy(paidAmount = 1_000_000, paidTaxAmount = 159_663)

    // ---- The stay screen (RF-EST-07, RF-EST-09 and decision 10A), with the largest amounts

    private val longStayView = StayView(
        reservation = owingStay,
        unpaidOrders = List(12) { order("o$it", destination = OrderDestination.Room(1204)) },
        today = CalendarDate(2026, 12, 25),
        byAdministrator = true,
    )
    private val paymentHistory = HistoryLoad.Loaded(
        longHistory.copy(
            entries = listOf(
                ReservationHistoryEntry(
                    ReservationEvent(id = "p1", type = ReservationEventType.PAYMENT, by = "admin", at = Instant.parse("2026-12-24T23:59:00Z"), amount = 1_000_000, method = PaymentMethod.TRANSFER),
                    byName = employeeName,
                ),
                ReservationHistoryEntry(
                    ReservationEvent(id = "r1", type = ReservationEventType.REFUND, by = "admin", at = Instant.parse("2026-12-24T23:59:00Z"), amount = 9_999_999, method = PaymentMethod.CASH, reason = reservationsList.first().notes),
                    byName = null,
                ),
            ),
        ),
    )

    private fun stayState(view: StayView = longStayView, form: CheckOutForm? = null, history: HistoryLoad? = paymentHistory) =
        StayState(isLoading = false, view = view, history = history, checkOutForm = form)

    private val leavingView = longStayView.copy(today = owingStay.stay.checkOut)
    private val lateView = longStayView.copy(today = CalendarDate(2027, 1, 20))

    @Test
    fun stayOfAGuestWhoStaysOn() = checkEveryFrame("estadía sin salida hoy") {
        StayContent(state = stayState(), onIntent = {}, onBack = {})
    }

    @Test
    fun staySettledOfAGuestWhoStaysOn() = checkEveryFrame("estadía al día sin salida hoy") {
        val settled = longStayView.copy(reservation = owingStay.copy(paidAmount = owingStay.total), unpaidOrders = emptyList(), byAdministrator = false)
        StayContent(state = stayState(settled, history = HistoryLoad.Failed), onIntent = {}, onBack = {})
    }

    @Test
    fun stayReadyToCharge() = checkEveryFrame("estadía lista para cobrar") {
        StayContent(state = stayState(leavingView, CheckOutForm(ordersApart = setOf("o0"))), onIntent = {}, onBack = {})
    }

    @Test
    fun stayBeingCharged() = checkEveryFrame("estadía cobrándose") {
        StayContent(state = stayState(leavingView, CheckOutForm(method = PaymentMethod.TRANSFER)).copy(isSaving = true), onIntent = {}, onBack = {})
    }

    // The names and the figures of the design, to compare them side by side.
    @Test
    fun stayOfTheDesign() = checkEveryFrame("estadía del diseño") {
        val marta = designStay("marta", 204, "Marta Lucía Peña", 24, 26, ReservationState.CHECKED_IN).copy(nightlyRates = List(2) { 180_000L }, taxAmount = 57_479, paidAmount = 200_000, paidTaxAmount = 31_932)
        val dinner = order(
            "dinner",
            destination = OrderDestination.Room(204),
            products = listOf(burger.copy(name = "Hamburguesa de la casa", unitPrice = 32_000), beer.copy(name = "Cerveza Club Colombia")),
            createdAt = "2026-12-26T01:10:00Z",
        )
        val history = HistoryLoad.Loaded(
            ReservationHistory(
                createdByName = "Sofía Ruiz",
                entries = listOf(
                    ReservationHistoryEntry(ReservationEvent("e1", ReservationEventType.CHECKED_IN, by = "sofia", at = Instant.parse("2026-12-24T20:12:00Z")), "Sofía Ruiz"),
                    ReservationHistoryEntry(ReservationEvent("e2", ReservationEventType.PAYMENT, by = "sofia", at = Instant.parse("2026-12-24T20:20:00Z"), amount = 200_000, method = PaymentMethod.TRANSFER), "Sofía Ruiz"),
                ),
            ),
        )
        val view = StayView(reservation = marta, unpaidOrders = listOf(dinner), today = CalendarDate(2026, 12, 26), byAdministrator = true)
        StayContent(state = stayState(view, CheckOutForm(method = PaymentMethod.CASH), history), onIntent = {}, onBack = {})
    }

    @Test
    fun stayWithNothingToCharge() = checkEveryFrame("estadía al día que sale hoy") {
        val paid = leavingView.copy(reservation = owingStay.copy(paidAmount = owingStay.total), unpaidOrders = emptyList())
        StayContent(state = stayState(paid, CheckOutForm(error = ReservationError.Changed)), onIntent = {}, onBack = {})
    }

    @Test
    fun stayLeavingEarlyWithCredit() = checkEveryFrame("salida anticipada con saldo a favor") {
        val paidMore = longStayView.copy(reservation = owingStay.copy(paidAmount = owingStay.total))
        StayContent(state = stayState(paidMore, CheckOutForm(early = true)), onIntent = {}, onBack = {})
    }

    @Test
    fun stayLeavingEarly() = checkEveryFrame("salida anticipada") {
        StayContent(state = stayState(form = CheckOutForm(early = true, method = PaymentMethod.CASH, error = ReservationError.ChargeChanged)), onIntent = {}, onBack = {})
    }

    // Decision of 2026-12-25: once the expected day has passed, the screen asks which day the guest left.
    @Test
    fun stayOverdueWithNightsTaken() = checkEveryFrame("salida vencida, se quedó hasta hoy") {
        val taken = ReservationError.NightsTaken(List(6) { CalendarDate(2027, 1, 14 + it) })
        StayContent(state = stayState(lateView, CheckOutForm(leftOn = CalendarDate(2027, 1, 20), method = PaymentMethod.CASH, error = taken)), onIntent = {}, onBack = {})
    }

    @Test
    fun stayOverdueLeftEarlier() = checkEveryFrame("salida vencida, salió antes") {
        StayContent(state = stayState(lateView.copy(unpaidOrders = emptyList()), CheckOutForm(leftOn = CalendarDate(2026, 12, 25))), onIntent = {}, onBack = {})
    }

    @Test
    fun stayThatFailedAfterPaying() = checkEveryFrame("check-out que falló después del cobro") {
        val error = ReservationError.PaidButNotCheckedOut(9_999_999_999, ReservationError.Changed)
        StayContent(state = stayState(leavingView.copy(byAdministrator = false), CheckOutForm(method = PaymentMethod.CASH, error = error)), onIntent = {}, onBack = {})
    }

    @Test
    fun stayPayment() = checkEveryFrame("registrar pago de la estadía") {
        val form = StayPaymentForm(amountDigits = "9999999999", method = PaymentMethod.TRANSFER, error = ReservationError.InvalidPaymentAmount)
        EditorFrame { StayPaymentFields(state = StayState(isLoading = false, view = longStayView.copy(unpaidOrders = emptyList()), paymentForm = form, isSaving = true), onIntent = {}) }
    }

    // Decision of 2026-12-29: the orders to the room are charged with the payment.
    @Test
    fun stayPaymentWithOrders() = checkEveryFrame("registrar pago de la estadía con pedidos") {
        val error = ReservationError.PartlyCharged(9_999_999_999, ReservationError.OrdersChanged)
        val form = StayPaymentForm(amountDigits = "9999999999", method = PaymentMethod.TRANSFER, error = error, ordersApart = setOf(leavingView.unpaidOrders.last().id))
        EditorFrame { StayPaymentFields(state = StayState(isLoading = false, view = leavingView, paymentForm = form), onIntent = {}) }
    }

    @Test
    fun stayRefund() = checkEveryFrame("devolución de la estadía") {
        val form = RefundForm(amountDigits = "9999999999", method = PaymentMethod.CASH, reason = reservationsList.first().notes, error = ReservationError.InvalidRefundAmount)
        EditorFrame { RefundFields(state = stayState().copy(refundForm = form), onIntent = {}) }
    }

    @Test
    fun earlyCheckOutNotice() = checkEveryFrame("aviso de salida anticipada") {
        EditorFrame { EarlyCheckOutFields(view = longStayView, onIntent = {}) }
    }

    @Test
    fun checkOutWithoutCharging() = checkEveryFrame("check-out sin cobrar, con pedidos") {
        val form = CheckOutForm(withoutCharge = true, error = ReservationError.BlankReason)
        EditorFrame { WithoutChargeFields(state = stayState(leavingView, form), onIntent = {}) }
    }

    // Decision 5A of 2026-12-12: right after the check-in.
    @Test
    fun stayArrivalPayment() = checkEveryFrame("cobro de llegada") {
        val form = StayPaymentForm(amountDigits = "9999999999", atArrival = true)
        EditorFrame { StayPaymentFields(state = StayState(isLoading = false, view = longStayView, paymentForm = form), onIntent = {}) }
    }

    // ---- RF-EST-05 and RF-EST-06, with the longest stay and the largest amounts

    @Test
    fun stayShortenedWithCredit() = checkEveryFrame("acortar con saldo a favor") {
        val paidAll = longStayView.copy(reservation = owingStay.copy(paidAmount = owingStay.total))
        val form = StayDatesForm(nights = 2, error = ReservationError.NightsTaken(List(10) { CalendarDate(2027, 1, 1).plusDays(it.toLong()) }))
        EditorFrame { StayDatesFields(state = StayState(isLoading = false, view = paidAll, datesForm = form, isSaving = true), onIntent = {}) }
    }

    private fun disponibleRooms(count: Int) = RoomSearch.Found(
        List(count) { index -> AvailableRoom(Room("r-$index", 9_900 + index, "suite", floor = 99), suite, nightlyRate = 1_284_000, taxRate = 1_900) },
    )

    @Test
    fun stayRoomChange() = checkEveryFrame("cambiar de habitación") {
        val form = RoomChangeForm(search = disponibleRooms(6), roomId = "r-1", error = ReservationError.RoomNotReady(RoomStatus.OCCUPIED))
        val state = StayState(isLoading = false, view = longStayView, roomForm = form)
        EditorFrame {
            RoomChangeFields(state = state, onIntent = {})
            RoomChangeFooter(state = state, onIntent = {})
        }
    }

    @Test
    fun stayRoomChangeWithoutRooms() = checkEveryFrame("cambiar de habitación sin habitaciones") {
        val state = StayState(isLoading = false, view = longStayView, roomForm = RoomChangeForm(search = disponibleRooms(0)))
        EditorFrame {
            RoomChangeFields(state = state, onIntent = {})
            RoomChangeFooter(state = state, onIntent = {})
        }
    }

    // Decision of 2026-12-27: the rooms may be many, and the change is confirmed without scrolling.
    @Test
    fun stayRoomChangeConfirmsWithoutScrolling() = listOf(false, true).forEach { isWide ->
        runDesktopComposeUiTest(width = if (isWide) 1024 else 360, height = 700) {
            val intents = mutableListOf<StayIntent>()
            val form = RoomChangeForm(search = disponibleRooms(60), roomId = "r-1")
            setContent {
                MajesticTheme {
                    CompositionLocalProvider(LocalWideWindow provides isWide) {
                        StaySheets(state = StayState(isLoading = false, view = longStayView, roomForm = form), onIntent = { intents += it })
                    }
                }
            }
            waitForIdle()

            onNodeWithText("9959", substring = true).assertIsNotDisplayed()
            onNode(hasText("Cambiar habitación") and hasClickAction()).assertIsDisplayed().performClick()

            assertEquals(listOf<StayIntent>(StayIntent.ConfirmRoomChange), intents.toList())
        }
    }

    @Test
    fun stayOver() = checkEveryFrame("estadía que ya terminó") {
        StayContent(state = StayState(isLoading = false, isOver = true), onIntent = {}, onBack = {})
    }

    @Test
    fun guestsInHouseWithTheirBalance() = checkEveryFrame("huéspedes en casa con saldo") {
        val settled = reservationsList.last().copy(id = "settled", state = ReservationState.CHECKED_IN, paidAmount = 250_000)
        val departures = longToday.copy(departures = listOf(owingStay, settled), inHouse = listOf(owingStay, settled))
        ReservationsContent(state = ReservationsState(tab = ReservationsTab.IN_HOUSE, isLoading = false, today = departures), onIntent = {})
    }

    @Test
    fun departuresWithTheirBalance() = checkEveryFrame("salidas de hoy con saldo") {
        val settled = reservationsList.last().copy(id = "settled", state = ReservationState.CHECKED_IN, paidAmount = 250_000)
        ReservationsContent(state = ReservationsState(isLoading = false, today = longToday.copy(departures = listOf(owingStay, settled))), onIntent = {})
    }
}

/** A window of [frame] width and of the height of a phone, with what the screens get from the app. */
@Composable
private fun ScreenFrame(frame: LayoutFrame, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, frame.fontScale)) {
        MajesticTheme(darkTheme = frame.darkTheme) {
            CompositionLocalProvider(
                LocalAppMessages provides rememberAppMessages(),
                LocalWideWindow provides (frame.width >= MajesticSizes.mediumWidth),
            ) {
                Box(modifier = Modifier.testTag(FRAME_TAG).size(frame.width, SCREEN_HEIGHT).background(MajesticTheme.colors.surface)) {
                    content()
                }
            }
        }
    }
}

private val SCREEN_HEIGHT = 760.dp
