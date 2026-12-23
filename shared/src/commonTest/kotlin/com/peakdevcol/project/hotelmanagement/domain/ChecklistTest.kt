package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistTemplates
import com.peakdevcol.project.hotelmanagement.domain.model.DEFAULT_CHECKLISTS
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.HousekeepingChange
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.SHEET_CHANGE_ITEM
import com.peakdevcol.project.hotelmanagement.domain.model.SettingsError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskStep
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.model.dailyCleaningOf
import com.peakdevcol.project.hotelmanagement.domain.model.departureCleaningOf
import com.peakdevcol.project.hotelmanagement.domain.model.hasRequiredPending
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckAllItemsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckItemUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CleaningSettingsDraft
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishCleaningUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.HotelToday
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveChecklistTemplatesUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveChecklistUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveCleaningSettingsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TaskStepRunner
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.cleaning
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.housekeeper
import com.peakdevcol.project.hotelmanagement.fakes.room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** RF-LIM-04 and the parameters of the cleaning, with decisions 10A of M15 and 1A to 5A of its second PR. */
class ChecklistTest {
    private val today = CalendarDate(2026, 12, 6)
    private val clock = clockAt("2026-12-06T15:00:00Z")
    private val settings = FakeSettingsRepository()
    private val users = FakeUserRepository(housekeeper("lina", "Lina Torres"), housekeeper("sara", "Sara Díaz"))
    private val tasks = FakeRoomTaskRepository()

    private fun runner(userId: String) = TaskStepRunner(FakeAuthRepository(userId = userId), users, tasks)

    private fun task(id: String) = tasks.tasks.value.first { it.id == id }

    @Test
    fun aKindWithoutASavedListUsesTheBasicOne() {
        val saved = listOf(ChecklistItem("Tender la cama", required = true))
        val templates = ChecklistTemplates(mapOf(TaskType.STAYOVER to saved))

        assertEquals(saved, templates.itemsFor(TaskType.STAYOVER))
        assertEquals(DEFAULT_CHECKLISTS.getValue(TaskType.DEPARTURE), templates.itemsFor(TaskType.DEPARTURE))
        assertTrue(DEFAULT_CHECKLISTS.getValue(TaskType.DEPARTURE).count { it.required } >= 7)
        assertEquals(listOf(TaskChecklistItem("Tender la cama", required = true)), templates.forNewTask(TaskType.STAYOVER))
    }

    @Test
    fun theStayoverTakesTheSheetsOnceTheirNightsPassAndTheNewRoomsStartCounting() {
        val rooms = listOf(
            room("r-1", 101).copy(occupancy = Occupancy.OCCUPIED, sheetsChangedOn = today.plusDays(-3), deepCleaningSince = today),
            room("r-2", 102).copy(occupancy = Occupancy.OCCUPIED, sheetsChangedOn = today.plusDays(-2), deepCleaningSince = today),
            room("r-3", 103).copy(occupancy = Occupancy.OCCUPIED),
        )

        val day = dailyCleaningOf(today, rooms, emptyList(), emptySet(), HotelSettings(), ChecklistTemplates(), createdBy = "lina")

        val byRoom = day.tasks.associateBy { it.roomId }
        assertEquals(SHEET_CHANGE_ITEM.text, byRoom.getValue("r-1").checklist.last().text)
        assertFalse(byRoom.getValue("r-2").checklist.any { it.text == SHEET_CHANGE_ITEM.text })
        assertFalse(byRoom.getValue("r-3").checklist.any { it.text == SHEET_CHANGE_ITEM.text })
        assertEquals(listOf("r-3"), day.startingToCount.map { it.roomId })
        assertTrue(day.startingToCount.single().let { it.deepCleaning && it.sheets })
    }

    @Test
    fun theDepartureTakesItsListWhenItIsCreated() {
        val cleaning = departureCleaningOf("r-305", "res-1", emptyList(), by = "rita", templates = ChecklistTemplates())

        assertEquals(DEFAULT_CHECKLISTS.getValue(TaskType.DEPARTURE).map { it.text }, cleaning.departure.checklist.map { it.text })
        assertTrue(cleaning.departure.hasRequiredPending)
    }

    @Test
    fun whoHasTheCleaningInProgressChecksItsPoints() = runTest {
        val list = listOf(TaskChecklistItem("Tender la cama", required = true), TaskChecklistItem("Reponer amenities", required = false))
        tasks.tasks.value = listOf(cleaning("c1", TaskType.STAYOVER, assignedTo = "lina").copy(checklist = list))
        val check = CheckItemUseCase(runner("lina"), tasks)

        assertEquals(TaskError.Changed, check(task("c1"), 0).exceptionOrNull())
        tasks.tasks.value = listOf(task("c1").copy(state = TaskState.IN_PROGRESS))
        assertEquals(TaskError.Changed, CheckItemUseCase(runner("sara"), tasks).invoke(task("c1"), 0).exceptionOrNull())
        assertEquals(TaskError.Changed, check(task("c1"), 5).exceptionOrNull())
        check(task("c1"), 0).getOrThrow()

        assertEquals(listOf(true, false), task("c1").checklist.map { it.done })
        check(task("c1"), 0).getOrThrow()
        assertEquals(listOf(false, false), task("c1").checklist.map { it.done })
    }

    @Test
    fun whoHasTheCleaningInProgressChecksTheWholeListAtOnce() = runTest {
        val list = listOf(TaskChecklistItem("Tender la cama", required = true, done = true), TaskChecklistItem("Reponer amenities", required = false))
        tasks.tasks.value = listOf(cleaning("c1", TaskType.STAYOVER, assignedTo = "lina").copy(checklist = list))
        val checkAll = CheckAllItemsUseCase(runner("lina"), tasks)

        assertEquals(TaskError.Changed, checkAll(task("c1")).exceptionOrNull(), "not started yet")
        tasks.tasks.value = listOf(task("c1").copy(state = TaskState.IN_PROGRESS))
        assertEquals(TaskError.Changed, CheckAllItemsUseCase(runner("sara"), tasks).invoke(task("c1")).exceptionOrNull())
        checkAll(task("c1")).getOrThrow()

        assertEquals(list.map { it.copy(done = true) }, task("c1").checklist)
        assertTrue(tasks.steps.isEmpty(), "it leaves no event in the history")
    }

    @Test
    fun aCleaningFinishesOnlyWithItsRequiredPointsAndAStayoverWithSheetsRestartsTheirNights() = runTest {
        val list = listOf(TaskChecklistItem("Tender la cama", required = true), TaskChecklistItem(SHEET_CHANGE_ITEM.text, required = true))
        tasks.tasks.value = listOf(cleaning("c1", TaskType.STAYOVER, state = TaskState.IN_PROGRESS, assignedTo = "lina").copy(checklist = list))
        val finish = FinishCleaningUseCase(runner("lina"), HotelToday(settings, clock))

        assertEquals(TaskError.ChecklistIncomplete, finish(task("c1")).exceptionOrNull())
        tasks.tasks.value = listOf(task("c1").copy(checklist = list.map { it.copy(done = true) }))
        finish(task("c1")).getOrThrow()

        assertEquals(HousekeepingChange("r-305", Housekeeping.CLEAN, sheetsChangedOn = today), (tasks.steps.last().second as TaskStep.Finish).room)
    }

    @Test
    fun aStayoverWithoutSheetsLeavesTheirNightsAsTheyWere() = runTest {
        tasks.tasks.value = listOf(cleaning("c1", TaskType.STAYOVER, state = TaskState.IN_PROGRESS, assignedTo = "lina"))

        FinishCleaningUseCase(runner("lina"), HotelToday(settings, clock)).invoke(task("c1")).getOrThrow()

        assertNull((tasks.steps.last().second as TaskStep.Finish).room?.sheetsChangedOn)
    }

    @Test
    fun anAdministratorSavesTheListOfAKindAndItShowsWithTheBasicOnes() = runTest {
        val templates = FakeChecklistTemplateRepository()
        val save = SaveChecklistUseCase(FakeAuthRepository(userId = "admin"), templates)

        assertEquals(SettingsError.InvalidChecklist, save(TaskType.STAYOVER, listOf(ChecklistItem(" ", required = true))).exceptionOrNull())
        assertEquals(SettingsError.InvalidChecklist, save(TaskType.CORRECTIVE, emptyList()).exceptionOrNull())
        assertEquals(SettingsError.InvalidChecklist, save(TaskType.STAYOVER, List(31) { ChecklistItem("Punto $it", required = false) }).exceptionOrNull())
        save(TaskType.STAYOVER, listOf(ChecklistItem("  Tender la cama  ", required = true))).getOrThrow()

        val observed = ObserveChecklistTemplatesUseCase(templates).invoke().first()
        assertEquals(listOf(ChecklistItem("Tender la cama", required = true)), observed.itemsFor(TaskType.STAYOVER))
        assertEquals(DEFAULT_CHECKLISTS.getValue(TaskType.DEEP), observed.itemsFor(TaskType.DEEP))
    }

    @Test
    fun anAdministratorChangesTheParametersOfTheCleaningWithinTheirRanges() = runTest {
        val save = SaveCleaningSettingsUseCase(FakeAuthRepository(userId = "admin"), settings)
        val valid = CleaningSettingsDraft(dailyStayover = false, sheetChangeEveryNights = 4, deepCleaningEveryDays = 45, doNotDisturbHours = 3, lostItemDays = 120)

        assertEquals(SettingsError.InvalidCleaningSettings, save(valid.copy(sheetChangeEveryNights = 15)).exceptionOrNull())
        assertEquals(SettingsError.InvalidCleaningSettings, save(valid.copy(deepCleaningEveryDays = 6)).exceptionOrNull())
        assertEquals(SettingsError.InvalidCleaningSettings, save(valid.copy(doNotDisturbHours = null)).exceptionOrNull())
        assertEquals(SettingsError.InvalidCleaningSettings, save(valid.copy(lostItemDays = 366)).exceptionOrNull())
        save(valid).getOrThrow()

        val saved = settings.observeSettings().first()
        assertEquals(listOf(4, 45, 3, 120), listOf(saved.sheetChangeEveryNights, saved.deepCleaningEveryDays, saved.doNotDisturbHours, saved.lostItemDays))
        assertFalse(saved.dailyStayover)
    }
}
