package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckItemUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskGroup
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.CancelTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskBoardUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskHistoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReturnTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.StartTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TakeTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TaskStepRunner
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.technician
import com.peakdevcol.project.hotelmanagement.ui.tasks.TaskForm
import com.peakdevcol.project.hotelmanagement.ui.tasks.TasksEffect
import com.peakdevcol.project.hotelmanagement.ui.tasks.TasksIntent
import com.peakdevcol.project.hotelmanagement.ui.tasks.TasksViewModel
import com.peakdevcol.project.hotelmanagement.domain.usecase.AssignTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveAssigneesUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAttendanceRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTeamAttendanceRepository
import com.peakdevcol.project.hotelmanagement.fakes.entry
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import com.peakdevcol.project.hotelmanagement.domain.usecase.BlockRoomUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ExtendBlockUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.HotelToday
import com.peakdevcol.project.hotelmanagement.domain.usecase.TakenNightsFinder
import com.peakdevcol.project.hotelmanagement.domain.usecase.UnblockRoomUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.RoomNight
import com.peakdevcol.project.hotelmanagement.fakes.day
import com.peakdevcol.project.hotelmanagement.domain.usecase.AttachPhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.DeleteExpiredPhotosUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadPhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.PreparePhotoUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakePhotoCompressor
import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoError
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.ui.tasks.PhotoLoad
import kotlin.test.assertContentEquals
import com.peakdevcol.project.hotelmanagement.domain.usecase.CreateDuePreventiveTasksUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadFreeDaysUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeMaintenancePlanRepository
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.ui.tasks.FreeDaysLoad
import com.peakdevcol.project.hotelmanagement.ui.tasks.BlockDay
import com.peakdevcol.project.hotelmanagement.ui.tasks.BlockLength
import com.peakdevcol.project.hotelmanagement.fakes.plan
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishCleaningUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.MarkNotDoneUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.PrioritizeTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CreateDailyCleaningTasksUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeCleaningRepository
import com.peakdevcol.project.hotelmanagement.fakes.housekeeper
import com.peakdevcol.project.hotelmanagement.fakes.cleaning
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.NotDoneReason
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.TaskLoad
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import com.peakdevcol.project.hotelmanagement.domain.model.TaskChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.model.BlockDays
import com.peakdevcol.project.hotelmanagement.domain.usecase.BeginCleaningUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckAllItemsUseCase
import com.peakdevcol.project.hotelmanagement.ui.tasks.TasksRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** RF-TAR-01, RF-TAR-03, RF-TAR-06 and RF-MAN-05, with decision 5A of M14. */
class TasksViewModelTest : MainDispatcherTest() {
    private val users = FakeUserRepository(
        technician("carlos", "Carlos Pérez"),
        technician("mario", "Mario Díaz"),
        housekeeper("lina", "Lina Torres"),
        employee("rita", "Rita Gómez", area = UserArea.RECEPTION),
        employee("admin", "Laura Méndez", UserType.ADMIN).copy(area = UserArea.MANAGEMENT),
    )
    private val rooms = FakeRoomRepository(room("r-305", 305), room("r-204", 204))
    private val startedAt = Instant.parse("2026-12-02T14:00:00Z")
    private val reservations = FakeReservationRepository()
    private val compressor = FakePhotoCompressor()
    private val tasks = FakeRoomTaskRepository(
        damageTask("free", roomId = "r-204"),
        damageTask("doing", state = TaskState.IN_PROGRESS, assignedTo = "carlos", startedAt = startedAt),
        nights = reservations.nights,
    )

    private val settings = FakeSettingsRepository()
    private val plans = FakeMaintenancePlanRepository(tasks = tasks)
    private val cleanings = FakeCleaningRepository(tasks, rooms)
    private val attendance = FakeAttendanceRepository(entry("e-mario", "mario", at = "2026-12-02T12:00:00Z"))
    private val team = FakeTeamAttendanceRepository(attendance)

    private val today get() = HotelToday(settings, clock)

    private val clock = object : Clock {
        override fun now() = Instant.parse("2026-12-02T14:45:30Z")
    }

    private fun viewModel(userId: String = "carlos", ticks: Flow<Instant> = emptyFlow()): TasksViewModel {
        val runner = TaskStepRunner(FakeAuthRepository(userId = userId), users, tasks)
        return TasksViewModel(
            observeTaskBoard = ObserveTaskBoardUseCase(FakeAuthRepository(userId = userId), users, users, rooms, tasks, FakeSettingsRepository(), tasks, reservations, clock),
            observeTaskHistory = ObserveTaskHistoryUseCase(tasks, users),
            takeTask = TakeTaskUseCase(runner),
            startTask = StartTaskUseCase(runner),
            returnTask = ReturnTaskUseCase(runner),
            finishTask = FinishTaskUseCase(runner, today, cleanings, FakeChecklistTemplateRepository()),
            cancelTask = CancelTaskUseCase(runner, today),
            assignTask = AssignTaskUseCase(runner, users),
            observeAssignees = ObserveAssigneesUseCase(users, team, settings, clock),
            blockRoom = BlockRoomUseCase(runner, TakenNightsFinder(reservations, reservations), today),
            extendBlock = ExtendBlockUseCase(runner, TakenNightsFinder(reservations, reservations)),
            unblockRoom = UnblockRoomUseCase(runner, today),
            loadPhoto = LoadPhotoUseCase(tasks),
            preparePhoto = PreparePhotoUseCase(compressor, settings),
            attachPhoto = AttachPhotoUseCase(runner),
            deleteExpiredPhotos = DeleteExpiredPhotosUseCase(tasks, settings, clock),
            createDuePreventiveTasks = CreateDuePreventiveTasksUseCase(FakeAuthRepository(userId = userId), plans, plans, rooms, tasks, today),
            loadFreeDays = LoadFreeDaysUseCase(reservations, today),
            finishCleaning = FinishCleaningUseCase(runner, today),
            markNotDone = MarkNotDoneUseCase(runner),
            prioritizeTask = PrioritizeTaskUseCase(runner),
            checkItem = CheckItemUseCase(runner, tasks),
            beginCleaning = BeginCleaningUseCase(runner, TakeTaskUseCase(runner), StartTaskUseCase(runner)),
            checkAllItems = CheckAllItemsUseCase(runner, tasks),
            createDailyCleaningTasks = CreateDailyCleaningTasksUseCase(FakeAuthRepository(userId = userId), cleanings, rooms, tasks, reservations, settings, FakeChecklistTemplateRepository(), today),
            minuteTicks = ticks,
            clock = clock,
        ).also { it.state.shown() }
    }

    @Test
    fun maintenanceSeesItsTasksFirstAndTheFreeOnesAfter() {
        val state = viewModel().state.value

        assertEquals(listOf(TaskGroup.MINE, TaskGroup.UNASSIGNED), state.board.groups.map { it.first })
        assertTrue(state.canReport)
    }

    // ---- What another screen asks to open (RF-MAN-02 and RF-EMP-08)

    private val urgent = damageTask("urgent", priority = TaskPriority.URGENT)

    @Test
    fun opensOnlyTheUrgentTasksUntilNoneIsLeft() {
        tasks.tasks.value += urgent
        val viewModel = viewModel("admin")

        viewModel.onIntent(TasksIntent.Open(TasksRequest.Urgent))
        assertEquals(listOf("urgent"), viewModel.state.value.groups.flatMap { it.second }.map { it.task.id })
        assertTrue(viewModel.state.value.showsFilter)

        tasks.tasks.value = tasks.tasks.value.map { if (it.id == "urgent") it.copy(state = TaskState.IN_PROGRESS, assignedTo = "carlos") else it }
        assertFalse(viewModel.state.value.urgentOnly)
        assertEquals(3, viewModel.state.value.groups.flatMap { it.second }.size)
    }

    @Test
    fun choosingAKindLeavesTheUrgentFilter() {
        tasks.tasks.value += urgent
        val viewModel = viewModel("admin")
        viewModel.onIntent(TasksIntent.Open(TasksRequest.Urgent))

        viewModel.onIntent(TasksIntent.SelectKind(null))

        assertFalse(viewModel.state.value.urgentOnly)
        assertEquals(3, viewModel.state.value.groups.flatMap { it.second }.size)
    }

    @Test
    fun theUrgentFilterIsOfferedWithoutComingFromAWarning() {
        tasks.tasks.value += listOf(urgent, cleaning("c1").copy(priority = TaskPriority.URGENT))
        val viewModel = viewModel("admin")
        assertTrue(viewModel.state.value.offersUrgent)
        assertFalse(viewModel.state.value.urgentOnly)

        viewModel.onIntent(TasksIntent.SelectUrgent)
        assertEquals(setOf("urgent", "c1"), viewModel.state.value.groups.flatMap { it.second }.map { it.task.id }.toSet())

        viewModel.onIntent(TasksIntent.SelectKind(TaskKind.CLEANING))
        assertTrue(viewModel.state.value.offersUrgent)
        assertEquals(listOf("c1"), viewModel.state.value.groups.flatMap { it.second }.map { it.task.id })
    }

    @Test
    fun withoutUrgentTasksTheirFilterIsNotOffered() {
        val viewModel = viewModel("admin")

        viewModel.onIntent(TasksIntent.SelectUrgent)

        assertFalse(viewModel.state.value.offersUrgent)
        assertFalse(viewModel.state.value.urgentOnly)
    }

    @Test
    fun aSingleKindIsNotOfferedBesideTheUrgentFilter() {
        tasks.tasks.value += urgent
        val state = viewModel().state.value

        assertTrue(state.showsFilter)
        assertTrue(state.kindsToFilter.isEmpty())
    }

    @Test
    fun opensTheDetailOrTheAssignmentOfATask() {
        val viewModel = viewModel("admin")

        viewModel.onIntent(TasksIntent.Open(TasksRequest.Detail("free")))
        assertEquals("free", viewModel.state.value.openTaskId)

        viewModel.onIntent(TasksIntent.Open(TasksRequest.Assign("free")))
        assertNull(viewModel.state.value.openTaskId)
        assertEquals("free", assertIs<TaskForm.Assign>(viewModel.state.value.form).taskId)
    }

    // The navigation keeps the view model, whose list may be from before the task was reported.
    @Test
    fun aTaskTheListDoesNotHaveYetOpensWhenItArrives() {
        val viewModel = viewModel("admin")
        viewModel.onIntent(TasksIntent.Open(TasksRequest.Detail("urgent")))
        assertNull(viewModel.state.value.openTaskId)

        tasks.tasks.value += urgent

        assertEquals("urgent", viewModel.state.value.openTaskId)
    }

    @Test
    fun takingAFreeTaskMakesItTheirsAndSaysSo() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(TasksIntent.OpenTask("free"))

        viewModel.onIntent(TasksIntent.Take("free"))

        assertEquals(TasksEffect.Done(TaskAction.TAKE, 204), viewModel.effects.first())
        assertEquals("carlos", viewModel.state.value.openTask?.task?.assignedTo)
        assertEquals(listOf(TaskAction.START, TaskAction.BLOCK, TaskAction.ATTACH_PHOTO), viewModel.state.value.openTask?.let(viewModel.state.value::actionsOf))
        assertEquals("Carlos Pérez", viewModel.state.value.history?.entries?.single()?.byName)
    }

    @Test
    fun aFailedChangeIsToldAndTheTaskStaysAsItWas() = runTest {
        val viewModel = viewModel()
        tasks.stepFailure = TaskError.NoConnection

        viewModel.onIntent(TasksIntent.Take("free"))

        assertEquals(TasksEffect.Failed(TaskError.NoConnection), viewModel.effects.first())
        assertNull(viewModel.state.value.workingTaskId)
        assertNull(viewModel.state.value.board.listingOf("free")?.task?.assignedTo)
    }

    @Test
    fun anActionTheTaskDoesNotAllowIsIgnored() {
        val viewModel = viewModel(userId = "rita")

        viewModel.onIntent(TasksIntent.Take("free"))
        viewModel.onIntent(TasksIntent.OpenFinish("doing"))

        assertTrue(tasks.steps.isEmpty())
        assertNull(viewModel.state.value.form)
    }

    @Test
    fun finishingStartsWithTheMinutesSinceTheStart() {
        val viewModel = viewModel()

        viewModel.onIntent(TasksIntent.OpenFinish("doing"))

        assertEquals(TaskForm.Finish("doing", minutesText = "45"), viewModel.state.value.form)
    }

    @Test
    fun aWrongFieldKeepsTheFormOpenWithItsError() {
        val viewModel = viewModel()
        viewModel.onIntent(TasksIntent.OpenFinish("doing"))

        viewModel.onIntent(TasksIntent.SubmitForm)

        assertEquals(TaskError.BlankWork, viewModel.state.value.form?.error)
        viewModel.onIntent(TasksIntent.WorkChange("Cambié el empaque"))
        assertNull(viewModel.state.value.form?.error)
    }

    @Test
    fun aFinishedTaskLeavesTheListAndTakesItsDetailWithIt() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(TasksIntent.OpenTask("doing"))
        viewModel.onIntent(TasksIntent.OpenFinish("doing"))
        viewModel.onIntent(TasksIntent.WorkChange("Cambié el empaque"))
        viewModel.onIntent(TasksIntent.CostChange("35.000"))

        viewModel.onIntent(TasksIntent.SubmitForm)

        assertEquals(TasksEffect.Done(TaskAction.FINISH, 305), viewModel.effects.first())
        val state = viewModel.state.value
        assertNull(state.openTask)
        assertNull(state.form)
        assertNull(state.board.listingOf("doing"))
        assertEquals(35_000, tasks.tasks.value.first { it.id == "doing" }.resolution?.cost)
    }

    @Test
    fun givingBackKeepsTheDetailOpenWithItsNote() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(TasksIntent.OpenTask("doing"))
        viewModel.onIntent(TasksIntent.OpenReturn("doing"))
        viewModel.onIntent(TasksIntent.NoteChange("Falta un repuesto"))

        viewModel.onIntent(TasksIntent.SubmitForm)

        assertEquals(TasksEffect.Done(TaskAction.RETURN, 305), viewModel.effects.first())
        val open = viewModel.state.value.openTask?.task
        assertEquals(TaskState.PENDING, open?.state)
        assertEquals("Falta un repuesto", open?.notes)
        assertNull(viewModel.state.value.form)
    }

    @Test
    fun anAdministratorCancelsWithAReason() = runTest {
        val viewModel = viewModel(userId = "admin")
        viewModel.onIntent(TasksIntent.OpenCancel("free"))
        viewModel.onIntent(TasksIntent.ReasonChange("Ya estaba reportada"))

        viewModel.onIntent(TasksIntent.SubmitForm)

        assertEquals(TasksEffect.Done(TaskAction.CANCEL, 204), viewModel.effects.first())
        assertEquals("Ya estaba reportada", tasks.tasks.value.first { it.id == "free" }.cancelReason)
    }

    @Test
    fun reportingADamageOpensItsFormAndClosesTheDetail() {
        val viewModel = viewModel()
        viewModel.onIntent(TasksIntent.OpenTask("free"))

        viewModel.onIntent(TasksIntent.ReportDamage())

        assertTrue(viewModel.state.value.isReporting)
        assertNull(viewModel.state.value.openTaskId)
        viewModel.onIntent(TasksIntent.CloseReport)
        assertFalse(viewModel.state.value.isReporting)
    }

    @Test
    fun aListThatCannotBeReadOffersToTryAgain() {
        tasks.readFailure = IllegalStateException("offline")
        val viewModel = viewModel()

        assertTrue(viewModel.state.value.loadFailed)
        tasks.readFailure = null
        viewModel.onIntent(TasksIntent.Retry)

        assertFalse(viewModel.state.value.loadFailed)
        assertEquals(2, viewModel.state.value.board.tasks.size)
    }

    @Test
    fun theAgeOfEachTaskFollowsTheClock() {
        val ticks = Instant.parse("2026-12-02T15:00:00Z")
        val runner = TaskStepRunner(FakeAuthRepository(userId = "carlos"), users, tasks)
        val viewModel = TasksViewModel(
            observeTaskBoard = ObserveTaskBoardUseCase(FakeAuthRepository(userId = "carlos"), users, users, rooms, tasks, FakeSettingsRepository(), tasks, reservations, clock),
            observeTaskHistory = ObserveTaskHistoryUseCase(tasks, users),
            takeTask = TakeTaskUseCase(runner),
            startTask = StartTaskUseCase(runner),
            returnTask = ReturnTaskUseCase(runner),
            finishTask = FinishTaskUseCase(runner, today, cleanings, FakeChecklistTemplateRepository()),
            cancelTask = CancelTaskUseCase(runner, today),
            assignTask = AssignTaskUseCase(runner, users),
            observeAssignees = ObserveAssigneesUseCase(users, team, settings, clock),
            blockRoom = BlockRoomUseCase(runner, TakenNightsFinder(reservations, reservations), today),
            extendBlock = ExtendBlockUseCase(runner, TakenNightsFinder(reservations, reservations)),
            unblockRoom = UnblockRoomUseCase(runner, today),
            loadPhoto = LoadPhotoUseCase(tasks),
            preparePhoto = PreparePhotoUseCase(compressor, settings),
            attachPhoto = AttachPhotoUseCase(runner),
            deleteExpiredPhotos = DeleteExpiredPhotosUseCase(tasks, settings, clock),
            createDuePreventiveTasks = CreateDuePreventiveTasksUseCase(FakeAuthRepository(userId = "carlos"), plans, plans, rooms, tasks, today),
            loadFreeDays = LoadFreeDaysUseCase(reservations, today),
            finishCleaning = FinishCleaningUseCase(runner, today),
            markNotDone = MarkNotDoneUseCase(runner),
            prioritizeTask = PrioritizeTaskUseCase(runner),
            checkItem = CheckItemUseCase(runner, tasks),
            beginCleaning = BeginCleaningUseCase(runner, TakeTaskUseCase(runner), StartTaskUseCase(runner)),
            checkAllItems = CheckAllItemsUseCase(runner, tasks),
            createDailyCleaningTasks = CreateDailyCleaningTasksUseCase(FakeAuthRepository(userId = "carlos"), cleanings, rooms, tasks, reservations, settings, FakeChecklistTemplateRepository(), today),
            minuteTicks = flowOf(ticks),
        ).also { it.state.shown() }

        assertEquals(ticks, viewModel.state.value.now)
    }

    @Test
    fun receptionAssignsATaskWithOneTouch() = runTest {
        val viewModel = viewModel(userId = "rita")
        viewModel.onIntent(TasksIntent.OpenAssign("free"))

        assertEquals(listOf("mario", "carlos"), viewModel.state.value.rankedAssignees?.map { it.option.employee.id })
        assertEquals(listOf(TaskLoad(), TaskLoad(inProgress = 1)), viewModel.state.value.rankedAssignees?.map { it.load })
        viewModel.onIntent(TasksIntent.AssignTo("free", "mario"))

        assertEquals(TasksEffect.Done(TaskAction.ASSIGN, 204), viewModel.effects.first())
        assertEquals("mario", tasks.tasks.value.first { it.id == "free" }.assignedTo)
        assertNull(viewModel.state.value.form)
        assertNull(viewModel.state.value.assignees)
    }

    @Test
    fun anAssignmentThatFailsIsToldAndClosesTheList() = runTest {
        val viewModel = viewModel(userId = "rita")
        viewModel.onIntent(TasksIntent.OpenAssign("free"))
        tasks.stepFailure = TaskError.NoConnection

        viewModel.onIntent(TasksIntent.AssignTo("free", "mario"))

        assertEquals(TasksEffect.Failed(TaskError.NoConnection), viewModel.effects.first())
        assertNull(viewModel.state.value.form)
        assertTrue(viewModel.state.value.board.listingOf("free")!!.task.isFree)
    }

    @Test
    fun anAdministratorTakesAFreeTaskFromTheListOfPeople() = runTest {
        val viewModel = viewModel(userId = "admin")
        viewModel.onIntent(TasksIntent.OpenAssign("free"))

        viewModel.onIntent(TasksIntent.Take("free"))

        assertEquals(TasksEffect.Done(TaskAction.TAKE, 204), viewModel.effects.first())
        assertEquals("admin", tasks.tasks.value.first { it.id == "free" }.assignedTo)
        assertNull(viewModel.state.value.form)
    }

    // ---- The detail beside the list (redesign of 2026-12-26)

    @Test
    fun besideTheListAFreeTaskIsAssignedFromItsDetail() {
        val viewModel = viewModel(userId = "rita")
        viewModel.onIntent(TasksIntent.PlaceDetail(beside = true))
        assertNull(viewModel.state.value.assignees)

        viewModel.onIntent(TasksIntent.Open(TasksRequest.Assign("free")))
        assertEquals("free", viewModel.state.value.openTaskId)
        assertNull(viewModel.state.value.form)
        assertEquals(2, viewModel.state.value.assignees?.size)

        viewModel.onIntent(TasksIntent.OpenTask("doing"))
        assertNull(viewModel.state.value.assignees)
    }

    @Test
    fun aTaskThatStopsBeingFreeStopsReadingWhoCanTakeIt() {
        val viewModel = viewModel(userId = "rita")
        viewModel.onIntent(TasksIntent.PlaceDetail(beside = true))
        viewModel.onIntent(TasksIntent.OpenTask("free"))

        viewModel.onIntent(TasksIntent.AssignTo("free", "mario"))

        assertEquals("free", viewModel.state.value.openTaskId)
        assertNull(viewModel.state.value.assignees)
    }

    @Test
    fun aTaskSomeoneHasIsReassignedInItsOwnWindow() {
        val viewModel = viewModel(userId = "rita")
        viewModel.onIntent(TasksIntent.PlaceDetail(beside = true))

        viewModel.onIntent(TasksIntent.Open(TasksRequest.Assign("doing")))

        assertIs<TaskForm.Assign>(viewModel.state.value.form)
        assertEquals(2, viewModel.state.value.assignees?.size)
    }

    // The window is measured after "Inicio" asks for the assignment.
    @Test
    fun theAssignmentAskedBeforeMeasuringTheWindowMovesBesideTheList() {
        val viewModel = viewModel(userId = "rita")
        viewModel.onIntent(TasksIntent.Open(TasksRequest.Assign("free")))

        viewModel.onIntent(TasksIntent.PlaceDetail(beside = true))

        assertNull(viewModel.state.value.form)
        assertEquals("free", viewModel.state.value.openTaskId)
        assertEquals(2, viewModel.state.value.assignees?.size)
    }

    @Test
    fun measuringTheWindowKeepsWhatAnotherScreenAskedFor() {
        val viewModel = viewModel("admin")
        viewModel.onIntent(TasksIntent.Open(TasksRequest.Detail("urgent")))
        viewModel.onIntent(TasksIntent.PlaceDetail(beside = true))

        tasks.tasks.value += urgent

        assertEquals("urgent", viewModel.state.value.openTaskId)
    }

    @Test
    fun reportingADamageKeepsTheDetailBesideTheList() {
        val viewModel = viewModel()
        viewModel.onIntent(TasksIntent.PlaceDetail(beside = true))
        viewModel.onIntent(TasksIntent.OpenTask("free"))

        viewModel.onIntent(TasksIntent.ReportDamage())

        assertTrue(viewModel.state.value.isReporting)
        assertEquals("free", viewModel.state.value.openTaskId)
    }

    @Test
    fun theFilterStaysWhenItsLastTaskLeaves() {
        tasks.tasks.value += cleaning("c1")
        val viewModel = viewModel("admin")
        viewModel.onIntent(TasksIntent.SelectKind(TaskKind.CLEANING))
        assertEquals(1, viewModel.state.value.countOf(TaskKind.CLEANING))
        assertEquals(3, viewModel.state.value.countOf(null))

        tasks.tasks.value = tasks.tasks.value.filterNot { it.id == "c1" }

        assertTrue(viewModel.state.value.groups.isEmpty())
        assertTrue(viewModel.state.value.showsFilter)
    }

    @Test
    fun aTaskInProgressGivenToSomeoneElseGoesBackToPending() = runTest {
        val viewModel = viewModel(userId = "rita")
        viewModel.onIntent(TasksIntent.OpenAssign("doing"))

        viewModel.onIntent(TasksIntent.AssignTo("doing", "mario"))

        assertEquals(TasksEffect.Done(TaskAction.ASSIGN, 305), viewModel.effects.first())
        val task = tasks.tasks.value.first { it.id == "doing" }
        assertEquals(TaskState.PENDING, task.state)
        assertEquals("mario", task.assignedTo)
        assertEquals(startedAt, task.startedAt)
    }

    @Test
    fun aProviderNeedsANameAndAPhone() {
        val viewModel = viewModel(userId = "rita")
        viewModel.onIntent(TasksIntent.OpenAssign("free"))
        viewModel.onIntent(TasksIntent.OpenProvider("free"))

        viewModel.onIntent(TasksIntent.SubmitForm)
        assertEquals(TaskError.BlankProviderName, viewModel.state.value.form?.error)

        viewModel.onIntent(TasksIntent.ProviderNameChange("Refrigeración Andina"))
        viewModel.onIntent(TasksIntent.ProviderPhoneChange("300 12"))
        viewModel.onIntent(TasksIntent.SubmitForm)
        assertEquals(TaskError.InvalidProviderPhone, viewModel.state.value.form?.error)

        viewModel.onIntent(TasksIntent.ProviderPhoneChange("300 123 4567"))
        viewModel.onIntent(TasksIntent.SubmitForm)
        val task = tasks.tasks.value.first { it.id == "free" }
        assertEquals("Refrigeración Andina", task.provider?.name)
        assertEquals("3001234567", task.provider?.phone)
    }

    @Test
    fun aTaskIsLeftUnassignedWithOneTouch() = runTest {
        val viewModel = viewModel(userId = "rita")
        viewModel.onIntent(TasksIntent.OpenAssign("doing"))

        viewModel.onIntent(TasksIntent.LeaveUnassigned("doing"))

        assertEquals(TasksEffect.Done(TaskAction.ASSIGN, 305), viewModel.effects.first())
        assertTrue(tasks.tasks.value.first { it.id == "doing" }.isFree)
        assertNull(viewModel.state.value.form)
    }

    @Test
    fun maintenanceDoesNotAssign() {
        val viewModel = viewModel()

        viewModel.onIntent(TasksIntent.OpenAssign("free"))

        assertNull(viewModel.state.value.form)
    }

    @Test
    fun aTaskThatDidNotStartInItsTimeIsLate() {
        val viewModel = viewModel()
        val free = viewModel.state.value.board.listingOf("free")!!

        assertFalse(viewModel.state.value.isLate(free))
        val late = viewModel.state.value.copy(now = Instant.parse("2026-12-06T13:00:00Z"))
        assertTrue(late.isLate(free))
    }

    @Test
    fun theBlockFormStartsOnTonightAndTakesTheChosenDays() {
        val viewModel = viewModel()

        viewModel.onIntent(TasksIntent.OpenBlock("doing"))
        assertEquals(TaskForm.Block("doing", from = day("2026-12-02"), until = day("2026-12-03")), viewModel.state.value.form)
        assertEquals(BlockLength.ONE_NIGHT, (viewModel.state.value.form as TaskForm.Block).length)
        assertEquals(day("2026-12-02"), viewModel.state.value.today)

        viewModel.onIntent(TasksIntent.PickBlockDay(BlockDay.UNTIL))
        assertEquals(BlockDay.UNTIL, viewModel.state.value.pickingBlockDay)
        viewModel.onIntent(TasksIntent.BlockDayChosen(day("2026-12-06").epochDay))

        assertEquals(BlockDays(day("2026-12-02"), day("2026-12-06")), (viewModel.state.value.form as TaskForm.Block).days)
        assertNull(viewModel.state.value.pickingBlockDay)
    }

    @Test
    fun theShortcutsSetTheEndAndANewFirstNightKeepsTheLength() {
        val viewModel = viewModel()
        viewModel.onIntent(TasksIntent.OpenBlock("doing"))
        fun form() = viewModel.state.value.form as TaskForm.Block

        viewModel.onIntent(TasksIntent.SelectBlockLength(BlockLength.ONE_WEEK))
        assertEquals(day("2026-12-09"), form().until)

        viewModel.onIntent(TasksIntent.PickBlockDay(BlockDay.FROM))
        viewModel.onIntent(TasksIntent.BlockDayChosen(day("2026-12-04").epochDay))
        assertEquals(BlockDays(day("2026-12-04"), day("2026-12-11")), form().days)
        assertEquals(BlockLength.ONE_WEEK, form().length)

        viewModel.onIntent(TasksIntent.SelectBlockLength(BlockLength.OPEN_ENDED))
        assertNull(form().until)
        assertEquals(BlockLength.OPEN_ENDED, form().length)
    }

    @Test
    fun blockingSaysSoAndTheTaskShowsItsBlock() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(TasksIntent.OpenBlock("doing"))

        viewModel.onIntent(TasksIntent.SubmitForm)

        assertEquals(TasksEffect.Done(TaskAction.BLOCK, 305), viewModel.effects.first())
        assertEquals(BlockDays(day("2026-12-02"), day("2026-12-03")), viewModel.state.value.board.listingOf("doing")?.block?.days)
        assertNull(viewModel.state.value.form)
    }

    @Test
    fun takenNightsStayInTheFormAndTheBlockWaitsForReception() = runTest {
        reservations.nights.value = listOf(RoomNight(roomId = "r-305", date = day("2026-12-02"), reservationId = "r-ana", arrival = true))
        val viewModel = viewModel()
        viewModel.onIntent(TasksIntent.OpenBlock("doing"))

        viewModel.onIntent(TasksIntent.SubmitForm)

        assertEquals(TasksEffect.BlockRequested, viewModel.effects.first())
        val form = viewModel.state.value.form as TaskForm.Block
        assertEquals(listOf(day("2026-12-02")), form.taken.map { it.date })
        assertEquals(Stay(day("2026-12-02"), day("2026-12-03")), tasks.tasks.value.first { it.id == "doing" }.blockRequest)
    }

    @Test
    fun theFinishFormAsksToCleanTheRoomAndCanBeUnchecked() {
        val viewModel = viewModel()
        viewModel.onIntent(TasksIntent.OpenFinish("doing"))
        assertTrue((viewModel.state.value.form as TaskForm.Finish).roomNeedsCleaning)

        viewModel.onIntent(TasksIntent.RoomCleaningChange(false))

        assertFalse((viewModel.state.value.form as TaskForm.Finish).roomNeedsCleaning)
    }

    @Test
    fun anExtendedBlockAndALiftedOneSaySo() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(TasksIntent.OpenBlock("doing"))
        viewModel.onIntent(TasksIntent.SubmitForm)
        viewModel.effects.first()

        viewModel.onIntent(TasksIntent.OpenExtendBlock("doing"))
        viewModel.onIntent(TasksIntent.ExtraNightsChange(2))
        viewModel.onIntent(TasksIntent.SubmitForm)
        assertEquals(TasksEffect.Done(TaskAction.EXTEND_BLOCK, 305), viewModel.effects.first())
        assertEquals(day("2026-12-05"), viewModel.state.value.board.listingOf("doing")?.block?.days?.until)

        viewModel.onIntent(TasksIntent.OpenUnblock("doing"))
        viewModel.onIntent(TasksIntent.SubmitForm)
        assertEquals(TasksEffect.Done(TaskAction.UNBLOCK, 305), viewModel.effects.first())
        assertNull(viewModel.state.value.board.listingOf("doing")?.block)
    }

    @Test
    fun thePhotoOfTheOpenTaskIsReadWhenItsDetailOpens() {
        tasks.photos.value = mapOf("p1" to Photo("p1", "doing", byteArrayOf(1, 2), "ana"))
        tasks.tasks.value = tasks.tasks.value.map { if (it.id == "doing") it.copy(photoId = "p1") else it }
        val viewModel = viewModel()

        viewModel.onIntent(TasksIntent.OpenTask("doing"))

        assertContentEquals(byteArrayOf(1, 2), viewModel.state.value.loadedPhoto)
        viewModel.onIntent(TasksIntent.ViewPhoto)
        assertTrue(viewModel.state.value.isViewingPhoto)
        viewModel.onIntent(TasksIntent.ClosePhoto)
        assertFalse(viewModel.state.value.isViewingPhoto)
    }

    @Test
    fun aPhotoThatCannotBeReadOffersToTryAgain() {
        tasks.photoFailure = IllegalStateException("offline")
        tasks.tasks.value = tasks.tasks.value.map { if (it.id == "doing") it.copy(photoId = "p1") else it }
        val viewModel = viewModel()

        viewModel.onIntent(TasksIntent.OpenTask("doing"))
        assertEquals(PhotoLoad.Failed("p1"), viewModel.state.value.photo)

        tasks.photoFailure = null
        tasks.photos.value = mapOf("p1" to Photo("p1", "doing", byteArrayOf(3), "ana"))
        viewModel.onIntent(TasksIntent.RetryPhoto)
        assertContentEquals(byteArrayOf(3), viewModel.state.value.loadedPhoto)
    }

    @Test
    fun aPhotoAddedIsCompressedSavedAndShown() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(TasksIntent.OpenTask("doing"))

        viewModel.onIntent(TasksIntent.PhotoPicked("doing", ByteArray(500_000) { 7 }))

        assertEquals(TasksEffect.Done(TaskAction.ATTACH_PHOTO, 305), viewModel.effects.first())
        assertEquals(listOf(HotelSettings.DEFAULT_MAX_PHOTO_KILOBYTES * 1_024), compressor.sizes)
        assertEquals(HotelSettings.DEFAULT_MAX_PHOTO_KILOBYTES * 1_024, viewModel.state.value.loadedPhoto?.size)
        assertFalse(viewModel.state.value.isPreparingPhoto)
    }

    @Test
    fun aPhotoThatCannotBePreparedIsTold() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(TasksIntent.OpenTask("doing"))

        viewModel.onIntent(TasksIntent.PhotoPicked("doing", ByteArray(0)))

        assertEquals(TasksEffect.PhotoFailed(PhotoError.Unreadable), viewModel.effects.first())
        assertNull(tasks.tasks.value.first { it.id == "doing" }.photoId)
    }

    @Test
    fun openingTheTasksCleansTheExpiredPhotos() {
        tasks.photos.value = mapOf("old" to Photo("old", "gone", byteArrayOf(1), "ana", ownerClosedAt = Instant.parse("2026-01-01T00:00:00Z")))

        viewModel()

        assertTrue(tasks.photos.value.isEmpty())
    }

    @Test
    fun openingTheTasksCreatesThePreventiveOnesThatAreDue() {
        plans.plans.value = listOf(plan("filters", startDate = CalendarDate(2026, 11, 2), everyDays = 30))

        val viewModel = viewModel()

        assertEquals(setOf("r-305_2026-12-02_filters", "r-204_2026-12-02_filters"), plans.created.map { it.id }.toSet())
        assertEquals(TaskGroup.UNASSIGNED to 3, viewModel.state.value.board.groups.last().let { it.first to it.second.size })
    }

    @Test
    fun theDetailOfAPreventiveTaskShowsTheFreeDaysOfItsRoom() {
        reservations.nights.value = listOf(RoomNight("r-305", CalendarDate(2026, 12, 3), "res-1"), RoomNight("r-204", CalendarDate(2026, 12, 4), "res-2"))
        tasks.tasks.value += damageTask("prev").copy(type = TaskType.PREVENTIVE, category = null, planId = "filters", dueDate = CalendarDate(2026, 12, 2))
        val viewModel = viewModel()

        viewModel.onIntent(TasksIntent.OpenTask("prev"))

        val load = viewModel.state.value.freeDays as FreeDaysLoad.Loaded
        assertEquals(13, load.days.size)
        assertTrue(CalendarDate(2026, 12, 3) !in load.days)
        viewModel.onIntent(TasksIntent.CloseTask)
        assertNull(viewModel.state.value.freeDays)
    }

    @Test
    fun aDamageDoesNotLookForFreeDays() {
        val viewModel = viewModel()

        viewModel.onIntent(TasksIntent.OpenTask("doing"))

        assertNull(viewModel.state.value.freeDays)
    }

    @Test
    fun freeDaysThatCannotBeReadOfferToTryAgain() {
        reservations.readFailure = IllegalStateException("offline")
        tasks.tasks.value += damageTask("prev").copy(type = TaskType.PREVENTIVE, category = null, planId = "filters")
        val viewModel = viewModel()

        viewModel.onIntent(TasksIntent.OpenTask("prev"))
        assertEquals(FreeDaysLoad.Failed("prev"), viewModel.state.value.freeDays)

        reservations.readFailure = null
        viewModel.onIntent(TasksIntent.RetryFreeDays)
        assertEquals(14, (viewModel.state.value.freeDays as FreeDaysLoad.Loaded).days.size)
    }

    // ---- M15: cleaning

    @Test
    fun openingTheTasksCreatesTheCleaningsOfTheDay() {
        rooms.rooms.value += room("r-401", 401).copy(occupancy = Occupancy.OCCUPIED, expectedCheckOutDate = CalendarDate(2026, 12, 5))

        val viewModel = viewModel("lina")

        assertEquals(setOf(CalendarDate(2026, 12, 2)), cleanings.days.value)
        assertEquals(listOf("r-401_2026-12-02_stayover"), viewModel.state.value.board.tasks.map { it.task.id })
    }

    @Test
    fun aCleaningFinishesWithOneTouch() = runTest {
        tasks.tasks.value = listOf(cleaning("c1", state = TaskState.IN_PROGRESS, assignedTo = "lina"))
        val viewModel = viewModel("lina")
        viewModel.onIntent(TasksIntent.OpenTask("c1"))

        viewModel.onIntent(TasksIntent.OpenFinish("c1"))

        assertEquals(TasksEffect.Done(TaskAction.FINISH, 305), viewModel.effects.first())
        assertNull(viewModel.state.value.form)
        assertEquals(TaskState.DONE, tasks.tasks.value.single().state)
    }

    @Test
    fun aCleaningNotDoneSaysWhyAndShowsAgainAfterTheHoursOfDoNotDisturb() = runTest {
        tasks.tasks.value = listOf(cleaning("c1", assignedTo = "lina"))
        val clockTicks = MutableStateFlow(Instant.parse("2026-12-02T15:30:00Z"))
        val viewModel = viewModel("lina", clockTicks)

        viewModel.onIntent(TasksIntent.OpenNotDone("c1"))
        viewModel.onIntent(TasksIntent.SubmitForm)
        assertEquals(TaskError.BlankReason, viewModel.state.value.form?.error)
        viewModel.onIntent(TasksIntent.SelectNotDoneReason(NotDoneReason.DO_NOT_DISTURB))
        viewModel.onIntent(TasksIntent.SubmitForm)

        assertEquals(TasksEffect.Done(TaskAction.NOT_DONE, 305), viewModel.effects.first())
        assertTrue(viewModel.state.value.groups.isEmpty())
        clockTicks.value = Instant.parse("2026-12-02T17:01:00Z")
        assertEquals(TaskGroup.RETRY to listOf("c1"), viewModel.state.value.groups.single().let { it.first to it.second.map { listing -> listing.task.id } })

        viewModel.onIntent(TasksIntent.Start("c1"))
        assertEquals(TaskState.IN_PROGRESS, tasks.tasks.value.single().state)
    }

    @Test
    fun receptionPutsACleaningFirstAndFiltersByKind() = runTest {
        tasks.tasks.value += cleaning("c1")
        val viewModel = viewModel("rita")
        assertEquals(listOf(TaskKind.CLEANING, TaskKind.MAINTENANCE), viewModel.state.value.kinds)

        viewModel.onIntent(TasksIntent.SelectKind(TaskKind.CLEANING))
        assertEquals(listOf("c1"), viewModel.state.value.groups.flatMap { it.second }.map { it.task.id })
        viewModel.onIntent(TasksIntent.Prioritize("c1"))

        assertEquals(TasksEffect.Done(TaskAction.PRIORITIZE, 305), viewModel.effects.first())
        assertEquals(TaskPriority.URGENT, tasks.tasks.value.first { it.id == "c1" }.priority)
    }

    @Test
    fun aDamageFoundWhileCleaningIsReportedWithItsRoom() {
        tasks.tasks.value = listOf(cleaning("c1", assignedTo = "lina"))
        val viewModel = viewModel("lina")

        viewModel.onIntent(TasksIntent.ReportDamage(roomNumber = 305))
        assertTrue(viewModel.state.value.isReporting)
        assertEquals(305, viewModel.state.value.reportRoomNumber)

        viewModel.onIntent(TasksIntent.CloseReport)
        assertNull(viewModel.state.value.reportRoomNumber)
    }

    @Test
    fun whoHasTheCleaningChecksItsListAndFinishesOnceTheRequiredOnesAreChecked() = runTest {
        val list = listOf(TaskChecklistItem("Tender la cama", required = true), TaskChecklistItem("Reponer amenities", required = false))
        tasks.tasks.value = listOf(cleaning("c1", state = TaskState.IN_PROGRESS, assignedTo = "lina").copy(checklist = list))
        val viewModel = viewModel("lina")
        viewModel.onIntent(TasksIntent.OpenTask("c1"))

        viewModel.onIntent(TasksIntent.OpenFinish("c1"))
        assertEquals(TasksEffect.Failed(TaskError.ChecklistIncomplete), viewModel.effects.first())

        viewModel.onIntent(TasksIntent.ToggleChecklistItem("c1", 0))
        assertEquals(listOf(true, false), tasks.tasks.value.single().checklist.map { it.done })
        viewModel.onIntent(TasksIntent.OpenFinish("c1"))
        assertEquals(TasksEffect.Done(TaskAction.FINISH, 305), viewModel.effects.first())
    }

    @Test
    fun aFreeCleaningIsDoneInFourTouches() = runTest {
        val list = List(8) { TaskChecklistItem("Punto $it", required = it != 7) }
        tasks.tasks.value = listOf(cleaning("c1").copy(checklist = list))
        val viewModel = viewModel("lina")

        viewModel.onIntent(TasksIntent.OpenTask("c1"))
        viewModel.onIntent(TasksIntent.Begin("c1"))
        assertEquals(TasksEffect.Done(TaskAction.START, 305), viewModel.effects.first())
        assertEquals("lina" to TaskState.IN_PROGRESS, viewModel.state.value.openTask?.task?.let { it.assignedTo to it.state })
        viewModel.onIntent(TasksIntent.CheckAllItems("c1"))
        assertTrue(tasks.tasks.value.single().checklist.all { it.done })
        viewModel.onIntent(TasksIntent.OpenFinish("c1"))

        assertEquals(TasksEffect.Done(TaskAction.FINISH, 305), viewModel.effects.first())
        assertEquals(TaskState.DONE, tasks.tasks.value.single().state)
    }

    @Test
    fun aPointCanBeUncheckedAfterCheckingThemAll() {
        val list = List(3) { TaskChecklistItem("Punto $it", required = true) }
        tasks.tasks.value = listOf(cleaning("c1", state = TaskState.IN_PROGRESS, assignedTo = "lina").copy(checklist = list))
        val viewModel = viewModel("lina")

        viewModel.onIntent(TasksIntent.CheckAllItems("c1"))
        viewModel.onIntent(TasksIntent.ToggleChecklistItem("c1", 1))

        assertEquals(listOf(true, false, true), tasks.tasks.value.single().checklist.map { it.done })
    }

    @Test
    fun anObjectFoundWhileCleaningIsRegisteredWithItsRoom() {
        tasks.tasks.value = listOf(cleaning("c1", assignedTo = "lina"))
        val viewModel = viewModel("lina")
        viewModel.onIntent(TasksIntent.OpenTask("c1"))

        viewModel.onIntent(TasksIntent.RegisterLostItem(305))
        assertEquals(305, viewModel.state.value.lostItemRoomNumber)
        assertNull(viewModel.state.value.openTaskId)

        viewModel.onIntent(TasksIntent.CloseLostItem)
        assertNull(viewModel.state.value.lostItemRoomNumber)
    }
}
