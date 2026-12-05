package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.PlanError
import com.peakdevcol.project.hotelmanagement.domain.model.PlanScope
import com.peakdevcol.project.hotelmanagement.domain.model.RoomNight
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.usecase.CreateDuePreventiveTasksUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.HotelToday
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadFreeDaysUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveMaintenancePlansUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.PlanDraft
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveMaintenancePlanUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeMaintenancePlanRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.plan
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.roomType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** RF-MAN-06 with decisions 2A and 3A of the fifth PR of M14. */
class MaintenancePlanUseCasesTest {
    // 10:00 in Bogotá: the operational day of December 2.
    private val clock = clockAt("2026-12-02T15:00:00Z")
    private val today = CalendarDate(2026, 12, 2)
    private val hotelToday = HotelToday(FakeSettingsRepository(), clock)
    private val rooms = FakeRoomRepository(room("r-305", 305), room("r-401", 401, roomTypeId = "suite"), room("r-501", 501).copy(active = false))
    private val tasks = FakeRoomTaskRepository()
    private val plans = FakeMaintenancePlanRepository(tasks = tasks)
    private val save = SaveMaintenancePlanUseCase(FakeAuthRepository(userId = "admin"), plans, hotelToday)

    private fun createDue(userId: String = "carlos") = CreateDuePreventiveTasksUseCase(FakeAuthRepository(userId = userId), plans, plans, rooms, tasks, hotelToday)

    private fun draft(id: String? = null, title: String = "Limpiar filtros", scope: PlanScope = PlanScope.AllRooms, everyDays: Int? = 30, start: CalendarDate? = today) =
        PlanDraft(id = id, title = title, scope = scope, everyDays = everyDays, startDate = start)

    @Test
    fun anAdministratorSavesAPlanThatStartsTodayOrLater() = runTest {
        val saved = save(draft(title = "  Limpiar filtros  ")).getOrThrow()

        val stored = plans.plans.value.single()
        assertEquals("Limpiar filtros", stored.title)
        assertEquals("admin", stored.updatedBy)
        assertEquals(saved.id, stored.id)
    }

    @Test
    fun aPlanNeedsWhatToDoItsDaysItsRoomsAndAStartNotPast() = runTest {
        assertEquals(PlanError.BlankTitle, save(draft(title = " ")).exceptionOrNull())
        assertEquals(PlanError.InvalidEveryDays, save(draft(everyDays = 0)).exceptionOrNull())
        assertEquals(PlanError.InvalidEveryDays, save(draft(everyDays = 366)).exceptionOrNull())
        assertEquals(PlanError.InvalidEveryDays, save(draft(everyDays = null)).exceptionOrNull())
        assertEquals(PlanError.NoRooms, save(draft(scope = PlanScope.SomeRooms(emptySet()))).exceptionOrNull())
        assertEquals(PlanError.NoRooms, save(draft(scope = PlanScope.OfType(""))).exceptionOrNull())
        assertEquals(PlanError.InvalidStart, save(draft(start = CalendarDate(2026, 12, 1))).exceptionOrNull())
        assertEquals(PlanError.NoSession, SaveMaintenancePlanUseCase(FakeAuthRepository(userId = null), plans, hotelToday).invoke(draft()).exceptionOrNull())
        assertTrue(plans.plans.value.isEmpty())
    }

    @Test
    fun aSavedPlanKeepsItsPastStartAndTheDaysAlreadyCreated() = runTest {
        plans.plans.value = listOf(plan("filters", startDate = CalendarDate(2026, 11, 2), createdThrough = CalendarDate(2026, 12, 2)))

        save(draft(id = "filters", title = "Limpiar los filtros", start = CalendarDate(2026, 11, 2), everyDays = 45)).getOrThrow()

        val stored = plans.plans.value.single()
        assertEquals(45, stored.everyDays)
        assertEquals(CalendarDate(2026, 12, 2), stored.createdThrough)
    }

    @Test
    fun theFirstDeviceOfTheDayCreatesTheTasksOfEachRoomAndMarksTheDay() = runTest {
        plans.plans.value = listOf(plan("filters", startDate = CalendarDate(2026, 11, 2), everyDays = 30))

        assertEquals(2, createDue().invoke().getOrThrow())

        assertEquals(setOf("r-305_2026-12-02_filters", "r-401_2026-12-02_filters"), tasks.tasks.value.map { it.id }.toSet())
        assertTrue(tasks.tasks.value.all { it.type == TaskType.PREVENTIVE && it.createdBy == "carlos" })
        assertEquals(today, plans.plans.value.single().createdThrough)
        assertEquals(0, createDue("rita").invoke().getOrThrow())
        assertEquals(2, tasks.tasks.value.size)
    }

    @Test
    fun aRoomWhoseTaskOfThePlanIsStillOpenGetsNoOtherOne() = runTest {
        plans.plans.value = listOf(plan("filters", startDate = CalendarDate(2026, 11, 2), everyDays = 30, scope = PlanScope.OfType("suite")))
        tasks.tasks.value = listOf(damageTask("r-401_2026-11-02_filters", roomId = "r-401").copy(type = TaskType.PREVENTIVE, category = null, planId = "filters"))

        assertEquals(0, createDue().invoke().getOrThrow())

        assertEquals(1, tasks.tasks.value.size)
        assertEquals(today, plans.plans.value.single().createdThrough)
    }

    @Test
    fun aPlanThatHasNotStartedOrIsInactiveCreatesNothing() = runTest {
        plans.plans.value = listOf(plan("later", startDate = CalendarDate(2026, 12, 3)), plan("off", startDate = CalendarDate(2026, 11, 2), active = false))

        assertEquals(0, createDue().invoke().getOrThrow())
        assertTrue(tasks.tasks.value.isEmpty())
    }

    @Test
    fun withoutConnectionItWaitsForTheNextTime() = runTest {
        plans.plans.value = listOf(plan("filters", startDate = CalendarDate(2026, 11, 2)))
        plans.createFailure = IllegalStateException("offline")

        assertTrue(createDue().invoke().isFailure)
        assertEquals(null, plans.plans.value.single().createdThrough)
    }

    @Test
    fun theFreeDaysAreOnlyThoseOfTheRoomOfTheTask() = runTest {
        val reservations = FakeReservationRepository()
        reservations.nights.value = listOf(RoomNight("r-305", CalendarDate(2026, 12, 3), "res-1"), RoomNight("r-401", CalendarDate(2026, 12, 4), "res-2"))

        val days = LoadFreeDaysUseCase(reservations, hotelToday).invoke("r-305").getOrThrow()

        assertEquals(13, days.size)
        assertTrue(CalendarDate(2026, 12, 3) !in days)
        assertTrue(CalendarDate(2026, 12, 4) in days)
    }

    @Test
    fun theAdministratorSeesTheActivePlansFirstWithTheActiveRoomsAndToday() = runTest {
        plans.plans.value = listOf(plan("b", title = "Pintar", active = false), plan("a", title = "Revisar duchas"), plan("c", title = "Limpiar filtros"))
        val observe = ObserveMaintenancePlansUseCase(plans, rooms, FakeRoomTypeRepository(roomType("suite", "Suite"), roomType("old", "Vieja", active = false)), FakeSettingsRepository(), clock)

        val board = observe().first()

        assertEquals(listOf("Limpiar filtros", "Revisar duchas", "Pintar"), board.plans.map { it.title })
        assertEquals(listOf(305, 401), board.rooms.map { it.number })
        assertEquals(listOf("Suite"), board.roomTypes.map { it.name })
        assertEquals(today, board.today)
        assertEquals(2, board.roomCount(board.plans.first()))
    }
}
