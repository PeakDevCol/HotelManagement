package com.peakdevcol.project.hotelmanagement.ui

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
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.technician
import com.peakdevcol.project.hotelmanagement.ui.tasks.TaskForm
import com.peakdevcol.project.hotelmanagement.ui.tasks.TasksEffect
import com.peakdevcol.project.hotelmanagement.ui.tasks.TasksIntent
import com.peakdevcol.project.hotelmanagement.ui.tasks.TasksViewModel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** RF-TAR-01, RF-TAR-03, RF-TAR-06 and RF-MAN-05, with decision 5A of M14. */
class TasksViewModelTest : MainDispatcherTest() {
    private val users = FakeUserRepository(
        technician("carlos", "Carlos Pérez"),
        employee("rita", "Rita Gómez", UserType.RECEPTION).copy(area = UserArea.RECEPTION),
        employee("admin", "Laura Méndez", UserType.ADMIN).copy(area = UserArea.MANAGEMENT),
    )
    private val rooms = FakeRoomRepository(room("r-305", 305), room("r-204", 204))
    private val startedAt = Instant.parse("2026-12-02T14:00:00Z")
    private val tasks = FakeRoomTaskRepository(
        damageTask("free", roomId = "r-204"),
        damageTask("doing", state = TaskState.IN_PROGRESS, assignedTo = "carlos", startedAt = startedAt),
    )

    private val clock = object : Clock {
        override fun now() = Instant.parse("2026-12-02T14:45:30Z")
    }

    private fun viewModel(userId: String = "carlos"): TasksViewModel {
        val runner = TaskStepRunner(FakeAuthRepository(userId = userId), users, tasks)
        return TasksViewModel(
            observeTaskBoard = ObserveTaskBoardUseCase(FakeAuthRepository(userId = userId), users, rooms, tasks),
            observeTaskHistory = ObserveTaskHistoryUseCase(tasks, users),
            takeTask = TakeTaskUseCase(runner),
            startTask = StartTaskUseCase(runner),
            returnTask = ReturnTaskUseCase(runner),
            finishTask = FinishTaskUseCase(runner),
            cancelTask = CancelTaskUseCase(runner),
            minuteTicks = emptyFlow(),
            clock = clock,
        )
    }

    @Test
    fun maintenanceSeesItsTasksFirstAndTheFreeOnesAfter() {
        val state = viewModel().state.value

        assertEquals(listOf(TaskGroup.MINE, TaskGroup.UNASSIGNED), state.board.groups.map { it.first })
        assertTrue(state.canReport)
    }

    @Test
    fun takingAFreeTaskMakesItTheirsAndSaysSo() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(TasksIntent.OpenTask("free"))

        viewModel.onIntent(TasksIntent.Take("free"))

        assertEquals(TasksEffect.Done(TaskAction.TAKE, 204), viewModel.effects.first())
        assertEquals("carlos", viewModel.state.value.openTask?.task?.assignedTo)
        assertEquals(listOf(TaskAction.START), viewModel.state.value.openTask?.let(viewModel.state.value::actionsOf))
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

        viewModel.onIntent(TasksIntent.ReportDamage)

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
            observeTaskBoard = ObserveTaskBoardUseCase(FakeAuthRepository(userId = "carlos"), users, rooms, tasks),
            observeTaskHistory = ObserveTaskHistoryUseCase(tasks, users),
            takeTask = TakeTaskUseCase(runner),
            startTask = StartTaskUseCase(runner),
            returnTask = ReturnTaskUseCase(runner),
            finishTask = FinishTaskUseCase(runner),
            cancelTask = CancelTaskUseCase(runner),
            minuteTicks = flowOf(ticks),
        )

        assertEquals(ticks, viewModel.state.value.now)
    }
}
