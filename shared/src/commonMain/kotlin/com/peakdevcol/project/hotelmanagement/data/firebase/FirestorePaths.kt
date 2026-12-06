package com.peakdevcol.project.hotelmanagement.data.firebase

/** Collection names. They must match section 8 of the PRD, which the Firestore rules use. */
internal object FirestorePaths {
    const val USERS = "Users"
    const val ORDERS = "Orders"
    const val ORDER_EVENTS = "events"
    const val PAYMENTS = "Payments"
    const val CASH_CLOSINGS = "CashClosings"
    const val PRODUCTS = "Products"
    const val CATEGORIES = "Categories"
    const val TAXES = "Taxes"
    const val SETTINGS = "Settings"
    const val SHIFTS = "Shifts"
    const val ATTENDANCE = "Attendance"
    const val DEVICES = "Devices"
    const val ROOM_TYPES = "RoomTypes"
    const val ROOMS = "Rooms"
    const val GUESTS = "Guests"
    const val RESERVATIONS = "Reservations"
    const val ROOM_NIGHTS = "RoomNights"
    const val ROOM_TASKS = "RoomTasks"
    const val ROOM_BLOCKS = "RoomBlocks"
    const val PHOTOS = "Photos"
    const val MAINTENANCE_PLANS = "MaintenancePlans"
    const val CLEANING_DAYS = "CleaningDays"
    const val CHECKLIST_TEMPLATES = "ChecklistTemplates"
    const val LOST_ITEMS = "LostItems"
}
