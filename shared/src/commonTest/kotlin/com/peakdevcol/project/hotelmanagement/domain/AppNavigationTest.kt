package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.AppSection
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.navigationFor
import com.peakdevcol.project.hotelmanagement.fakes.employee
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** RF-AUTH-05 and RF-EMP-05, with the sections built so far (PRD, section 13, 2026-11-20, and decisions 2A of M10, M11 and M14). */
class AppNavigationTest {
    private val waiter = employee("waiter", "Ana Gómez")
    private val admin = employee("admin", "Laura Méndez", type = UserType.ADMIN).copy(area = UserArea.MANAGEMENT)
    private val everyEmployeeSection = listOf(AppSection.ORDERS, AppSection.ROOMS, AppSection.ATTENDANCE)
    private val receptionSections = listOf(AppSection.ORDERS, AppSection.ROOMS, AppSection.RESERVATIONS, AppSection.TASKS, AppSection.LOST_ITEMS, AppSection.ATTENDANCE)

    @Test
    fun aWaiterOpensOnTheOrdersAndHasTheRoomsInMore() {
        val navigation = navigationFor(waiter)

        assertEquals(everyEmployeeSection, navigation.sections)
        assertEquals(listOf(AppSection.ORDERS, AppSection.ATTENDANCE), navigation.mainSections)
        assertEquals(AppSection.ORDERS, navigation.startSection)
        assertEquals(listOf(AppSection.ROOMS), navigation.moreSections)
    }

    @Test
    fun receptionOpensOnTheRoomsWithTheReservationsAndTheTasksBesideThem() {
        val navigation = navigationFor(waiter.copy(area = UserArea.RECEPTION))

        assertEquals(receptionSections, navigation.sections)
        assertEquals(listOf(AppSection.ROOMS, AppSection.RESERVATIONS, AppSection.TASKS, AppSection.ORDERS), navigation.mainSections)
        assertEquals(AppSection.ROOMS, navigation.startSection)
        // Decision 2A of the third PR of M15: the forgotten objects go in "Más".
        assertEquals(listOf(AppSection.LOST_ITEMS, AppSection.ATTENDANCE), navigation.moreSections)
    }

    @Test
    fun maintenanceOpensOnItsTasks() {
        val navigation = navigationFor(waiter.copy(area = UserArea.MAINTENANCE))

        assertEquals(listOf(AppSection.ORDERS, AppSection.ROOMS, AppSection.TASKS, AppSection.ATTENDANCE), navigation.sections)
        assertEquals(listOf(AppSection.TASKS, AppSection.ROOMS, AppSection.ORDERS, AppSection.ATTENDANCE), navigation.mainSections)
        assertEquals(AppSection.TASKS, navigation.startSection)
        assertTrue(navigation.moreSections.isEmpty())
    }

    @Test
    fun housekeepingOpensOnItsTasksWithTheRoomsNext() {
        val navigation = navigationFor(waiter.copy(area = UserArea.HOUSEKEEPING))

        assertEquals(listOf(AppSection.ORDERS, AppSection.ROOMS, AppSection.TASKS, AppSection.ATTENDANCE), navigation.sections)
        assertEquals(listOf(AppSection.TASKS, AppSection.ROOMS, AppSection.ORDERS, AppSection.ATTENDANCE), navigation.mainSections)
        assertTrue(navigation.moreSections.isEmpty())
    }

    @Test
    fun onlyTheAreaOfReceptionGivesTheGuestsToAnEmployee() {
        // Decision 1A of 2026-12-09: reception is an area, not a role.
        (UserArea.entries - UserArea.RECEPTION).forEach { area ->
            val sections = navigationFor(waiter.copy(area = area)).sections
            assertTrue(AppSection.RESERVATIONS !in sections && AppSection.LOST_ITEMS !in sections, "$area")
        }
    }

    @Test
    fun anAdministratorOfManagementOpensOnTheHomeWithTheCashTheRoomsAndTheReservations() {
        // Decisions 1A and 3A of 2026-12-10.
        val navigation = navigationFor(admin)

        assertEquals(AppSection.entries, navigation.sections)
        assertEquals(AppSection.HOME, navigation.startSection)
        assertEquals(listOf(AppSection.HOME, AppSection.BALANCE, AppSection.ROOMS, AppSection.RESERVATIONS), navigation.mainSections)
        assertEquals(
            listOf(
                AppSection.ORDERS,
                AppSection.TASKS,
                AppSection.LOST_ITEMS,
                AppSection.ATTENDANCE,
                AppSection.SCHEDULES,
                AppSection.ATTENDANCE_REVIEW,
                AppSection.MAINTENANCE,
                AppSection.CLEANING_REPORTS,
                AppSection.INVENTORY,
                AppSection.EMPLOYEES,
                AppSection.SETTINGS,
            ),
            navigation.moreSections,
        )
    }

    @Test
    fun anAdministratorOfAnotherAreaKeepsTheBarOfTheArea() {
        val navigation = navigationFor(admin.copy(area = UserArea.HOUSEKEEPING))

        assertEquals(listOf(AppSection.TASKS, AppSection.ROOMS, AppSection.ORDERS, AppSection.ATTENDANCE), navigation.mainSections)
        assertEquals(AppSection.entries - everyEmployeeSection.toSet() - AppSection.TASKS, navigation.moreSections)
        // Decision 4A of 2026-12-10: the home waits first in "Más".
        assertEquals(AppSection.HOME, navigation.moreSections.first())
    }

    @Test
    fun theAreaOfAdministrationDoesNotMakeAnAdministrator() {
        val navigation = navigationFor(waiter.copy(area = UserArea.MANAGEMENT))

        assertEquals(everyEmployeeSection, navigation.sections)
        assertEquals(listOf(AppSection.ROOMS, AppSection.ORDERS, AppSection.ATTENDANCE), navigation.mainSections)
    }

    @Test
    fun onlyTheAdministratorsHaveTheHome() {
        UserArea.entries.forEach { area ->
            assertTrue(AppSection.HOME !in navigationFor(waiter.copy(area = area)).sections, "$area")
            assertTrue(AppSection.HOME in navigationFor(admin.copy(area = area)).sections, "$area")
        }
    }
}
