package com.peakdevcol.project.hotelmanagement.domain.model

/** How the side navigation groups the sections. */
enum class SectionGroup {
    OPERATION,
    ADMINISTRATION,
}

/** Who reaches a section. The Firestore rules apply the same permissions (PRD, section 3). */
enum class SectionAccess {
    EVERY_EMPLOYEE,

    /** RNF-14: the sections with the data of the guests. */
    RECEPTION_AND_ADMINISTRATORS,

    /** RF-TAR-01 and decision 2A of M14: who does the tasks of an area, and reception and the administrators, who see them all. */
    ROOM_TASKS,
    ADMINISTRATORS,
    ;

    fun allows(user: User): Boolean = when (this) {
        EVERY_EMPLOYEE -> true
        RECEPTION_AND_ADMINISTRATORS -> user.isReceptionOrAdmin
        ROOM_TASKS -> user.seesEveryTask || TaskKind.entries.any(user::doesTasksOf)
        ADMINISTRATORS -> user.type == UserType.ADMIN
    }
}

/** The sections of the app, in the order of the side navigation. */
enum class AppSection(val group: SectionGroup, val access: SectionAccess) {
    /** RF-EMP-08 with decisions 1A and 2A of 2026-12-10: the day of the hotel at a glance, first in every list. */
    HOME(SectionGroup.OPERATION, SectionAccess.ADMINISTRATORS),
    ORDERS(SectionGroup.OPERATION, SectionAccess.EVERY_EMPLOYEE),

    /** RF-HAB-01 to RF-HAB-04: the board of every employee, where an administrator also sets the rooms up (decision 1A). */
    ROOMS(SectionGroup.OPERATION, SectionAccess.EVERY_EMPLOYEE),

    /** RF-RES-01 to RF-RES-09, with decision 2A of M11: today, the upcoming reservations and the calendar. */
    RESERVATIONS(SectionGroup.OPERATION, SectionAccess.RECEPTION_AND_ADMINISTRATORS),

    /** RF-TAR-01 to RF-TAR-06 and RF-MAN-01: the tasks of the rooms (decision 2A of M14). */
    TASKS(SectionGroup.OPERATION, SectionAccess.ROOM_TASKS),

    /** RF-LIM-07 with decision 2A of the third PR of M15: what reception keeps, returns and discards. */
    LOST_ITEMS(SectionGroup.OPERATION, SectionAccess.RECEPTION_AND_ADMINISTRATORS),

    /** RF-ASI-02 to RF-ASI-05: the shifts of the employee and, from the second PR of M8, marking them. */
    ATTENDANCE(SectionGroup.OPERATION, SectionAccess.EVERY_EMPLOYEE),
    BALANCE(SectionGroup.ADMINISTRATION, SectionAccess.ADMINISTRATORS),

    /** RF-ASI-01: the shifts of the whole team. */
    SCHEDULES(SectionGroup.ADMINISTRATION, SectionAccess.ADMINISTRATORS),

    /** RF-ASI-05 to RF-ASI-08: what waits for the administrator, the corrections and the report of hours (P37). */
    ATTENDANCE_REVIEW(SectionGroup.ADMINISTRATION, SectionAccess.ADMINISTRATORS),

    /** RF-MAN-06, RF-TAR-08 and RF-TAR-09 with decision 1A of the fifth PR of M14: plans, history and reports (P37). */
    MAINTENANCE(SectionGroup.ADMINISTRATION, SectionAccess.ADMINISTRATORS),

    /** RF-TAR-09 for cleaning with decision 1A of the fourth PR of M15 (P37). */
    CLEANING_REPORTS(SectionGroup.ADMINISTRATION, SectionAccess.ADMINISTRATORS),
    INVENTORY(SectionGroup.ADMINISTRATION, SectionAccess.ADMINISTRATORS),
    EMPLOYEES(SectionGroup.ADMINISTRATION, SectionAccess.ADMINISTRATORS),
    SETTINGS(SectionGroup.ADMINISTRATION, SectionAccess.ADMINISTRATORS),
}

/**
 * RF-AUTH-05 and RF-EMP-05: what an employee reaches and where the app opens, without an
 * intermediate menu. [sections] has every section the role allows. [mainSections] are the ones of
 * the area that go in the bottom bar of the phone; the first one is where the app opens, and the
 * rest of [sections] goes in "Más".
 */
data class AppNavigation(
    val sections: List<AppSection>,
    val mainSections: List<AppSection>,
) {
    val startSection: AppSection get() = mainSections.first()
    val moreSections: List<AppSection> get() = sections - mainSections.toSet()
}

/** The Firestore rules apply the same permissions (PRD, section 3). */
fun navigationFor(user: User): AppNavigation {
    val allowed = AppSection.entries.filter { section -> section.access.allows(user) }
    val main = user.area.mainSections().filter { it in allowed }.take(MAX_BAR_SECTIONS).ifEmpty { allowed.take(1) }
    return AppNavigation(sections = allowed, mainSections = main)
}

/** The sections the bottom bar of the phone fits next to "Más". */
private const val MAX_BAR_SECTIONS = 4

// In order of importance for each area: the bar keeps the first ones the role allows, and the rest
// go to "Más". With decision 2A of M10, reception, housekeeping and maintenance open on the rooms;
// service and administration have them in "Más", like administration has attendance. With decision
// 2A of M11, the reservations go next to the rooms in the bar of reception. With decision 2A of M14,
// maintenance opens on its tasks and reception has them in its bar, so its attendance goes to "Más".
// With decision 2A of M15, housekeeping opens on its tasks too. With decisions 3A and 4A of
// 2026-12-10, administration opens on "Inicio", with the cash, the rooms and the reservations; an
// employee of administration who is not an administrator keeps the rooms, the orders and attendance.
private fun UserArea.mainSections(): List<AppSection> = when (this) {
    UserArea.MANAGEMENT -> listOf(AppSection.HOME, AppSection.BALANCE, AppSection.ROOMS, AppSection.RESERVATIONS, AppSection.ORDERS, AppSection.ATTENDANCE)
    UserArea.SERVICE -> listOf(AppSection.ORDERS, AppSection.ATTENDANCE)
    UserArea.RECEPTION -> listOf(AppSection.ROOMS, AppSection.RESERVATIONS, AppSection.TASKS, AppSection.ORDERS, AppSection.ATTENDANCE)
    UserArea.HOUSEKEEPING -> listOf(AppSection.TASKS, AppSection.ROOMS, AppSection.ORDERS, AppSection.ATTENDANCE)
    UserArea.MAINTENANCE -> listOf(AppSection.TASKS, AppSection.ROOMS, AppSection.ORDERS, AppSection.ATTENDANCE)
}
