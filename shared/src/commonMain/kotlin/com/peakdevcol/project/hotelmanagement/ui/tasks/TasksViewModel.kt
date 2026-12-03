package com.peakdevcol.project.hotelmanagement.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_MINUTES
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_TEXT_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_WORK_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskBoard
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskHistory
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.usecase.CancelTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishDetails
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskBoardUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskHistoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReturnTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.StartTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TakeTaskUseCase
import com.peakdevcol.project.hotelmanagement.ui.currentorders.everyMinute
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

/** A change of a task that asks for something before it is made. [error] is what the last attempt found wrong. */
sealed interface TaskForm {
    val taskId: String
    val error: TaskError?

    /** Decision 5A: why it goes back to pending. */
    data class Return(override val taskId: String, val note: String = "", override val error: TaskError? = null) : TaskForm

    /** RF-MAN-05: the minutes start with the time since the task was started. */
    data class Finish(
        override val taskId: String,
        val work: String = "",
        val materials: String = "",
        val costDigits: String = "",
        val minutesText: String = "",
        override val error: TaskError? = null,
    ) : TaskForm

    /** RF-TAR-06. */
    data class Cancel(override val taskId: String, val reason: String = "", override val error: TaskError? = null) : TaskForm
}

data class TasksState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val board: TaskBoard = TaskBoard(),
    val now: Instant = Instant.DISTANT_PAST,
    /** The task whose detail is open. It closes by itself once the task is finished or cancelled. */
    val openTaskId: String? = null,
    val history: TaskHistory? = null,
    val form: TaskForm? = null,
    /** The task with a change on its way, so its buttons wait for the answer and are not touched twice. */
    val workingTaskId: String? = null,
    /** RF-MAN-01: the form to report a damage is open. */
    val isReporting: Boolean = false,
) {
    val openTask: TaskListing? get() = openTaskId?.let(board::listingOf)

    val canReport: Boolean get() = board.user != null

    fun actionsOf(listing: TaskListing): List<TaskAction> = board.actionsOf(listing.task)
}

sealed interface TasksIntent {
    data class OpenTask(val taskId: String) : TasksIntent
    data object CloseTask : TasksIntent
    data class Take(val taskId: String) : TasksIntent
    data class Start(val taskId: String) : TasksIntent
    data class OpenReturn(val taskId: String) : TasksIntent
    data class OpenFinish(val taskId: String) : TasksIntent
    data class OpenCancel(val taskId: String) : TasksIntent
    data class NoteChange(val text: String) : TasksIntent
    data class WorkChange(val text: String) : TasksIntent
    data class MaterialsChange(val text: String) : TasksIntent
    data class CostChange(val digits: String) : TasksIntent
    data class MinutesChange(val text: String) : TasksIntent
    data class ReasonChange(val text: String) : TasksIntent
    data object SubmitForm : TasksIntent
    data object DismissForm : TasksIntent
    data object ReportDamage : TasksIntent
    data object CloseReport : TasksIntent
    data object Retry : TasksIntent
}

sealed interface TasksEffect {
    data class Done(val action: TaskAction, val roomNumber: Int?) : TasksEffect
    data class Failed(val error: TaskError) : TasksEffect
}

/** RF-TAR-01, RF-TAR-03, RF-TAR-05, RF-TAR-06 and RF-MAN-05: the tasks of the rooms and what each employee does with them. */
class TasksViewModel(
    private val observeTaskBoard: ObserveTaskBoardUseCase,
    private val observeTaskHistory: ObserveTaskHistoryUseCase,
    private val takeTask: TakeTaskUseCase,
    private val startTask: StartTaskUseCase,
    private val returnTask: ReturnTaskUseCase,
    private val finishTask: FinishTaskUseCase,
    private val cancelTask: CancelTaskUseCase,
    minuteTicks: Flow<Instant> = everyMinute(),
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val _state = MutableStateFlow(TasksState())
    val state: StateFlow<TasksState> = _state.asStateFlow()

    private val _effects = Channel<TasksEffect>(Channel.BUFFERED)
    val effects: Flow<TasksEffect> = _effects.receiveAsFlow()

    private var boardJob: Job? = null
    private var historyJob: Job? = null

    init {
        listenToBoard()
        viewModelScope.launch {
            minuteTicks.collect { now -> _state.update { it.copy(now = now) } }
        }
    }

    fun onIntent(intent: TasksIntent) {
        when (intent) {
            is TasksIntent.OpenTask -> openTask(intent.taskId)
            TasksIntent.CloseTask -> closeTask()
            is TasksIntent.Take -> act(intent.taskId, TaskAction.TAKE) { takeTask(it) }
            is TasksIntent.Start -> act(intent.taskId, TaskAction.START) { startTask(it) }
            is TasksIntent.OpenReturn -> openForm(intent.taskId, TaskAction.RETURN) { TaskForm.Return(it.id) }
            is TasksIntent.OpenFinish -> openForm(intent.taskId, TaskAction.FINISH) { TaskForm.Finish(it.id, minutesText = minutesSince(it)) }
            is TasksIntent.OpenCancel -> openForm(intent.taskId, TaskAction.CANCEL) { TaskForm.Cancel(it.id) }
            is TasksIntent.NoteChange -> editForm { (it as? TaskForm.Return)?.copy(note = intent.text.take(MAX_TASK_TEXT_LENGTH), error = null) }
            is TasksIntent.WorkChange -> editFinish { it.copy(work = intent.text.take(MAX_TASK_WORK_LENGTH)) }
            is TasksIntent.MaterialsChange -> editFinish { it.copy(materials = intent.text.take(MAX_TASK_TEXT_LENGTH)) }
            is TasksIntent.CostChange -> editFinish { it.copy(costDigits = intent.digits.filter(Char::isDigit)) }
            is TasksIntent.MinutesChange -> editFinish { it.copy(minutesText = intent.text.filter(Char::isDigit).take(MAX_MINUTES_DIGITS)) }
            is TasksIntent.ReasonChange -> editForm { (it as? TaskForm.Cancel)?.copy(reason = intent.text.take(MAX_TASK_TEXT_LENGTH), error = null) }
            TasksIntent.SubmitForm -> submitForm()
            TasksIntent.DismissForm -> _state.update { it.copy(form = null) }
            TasksIntent.ReportDamage -> if (_state.value.canReport) _state.update { it.copy(isReporting = true, openTaskId = null, form = null) }
            TasksIntent.CloseReport -> _state.update { it.copy(isReporting = false) }
            TasksIntent.Retry -> listenToBoard()
        }
    }

    private fun listenToBoard() {
        boardJob?.cancel()
        _state.update { it.copy(isLoading = true, loadFailed = false) }
        boardJob = viewModelScope.launch {
            observeTaskBoard()
                .catch { _state.update { it.copy(isLoading = false, loadFailed = true) } }
                .collect { board ->
                    _state.update { state ->
                        // A task that left the list, finished or cancelled, takes its detail and its form with it.
                        val stillOpen = state.openTaskId?.takeIf { board.listingOf(it) != null }
                        state.copy(
                            isLoading = false,
                            board = board,
                            openTaskId = stillOpen,
                            history = state.history.takeIf { stillOpen != null },
                            form = state.form?.takeIf { board.listingOf(it.taskId) != null },
                        )
                    }
                    if (_state.value.openTaskId == null) historyJob?.cancel()
                }
        }
    }

    private fun openTask(taskId: String) {
        if (_state.value.board.listingOf(taskId) == null) return
        _state.update { it.copy(openTaskId = taskId, history = null) }
        historyJob?.cancel()
        // The detail works without its history, which shows up once it can be read.
        historyJob = viewModelScope.launch {
            observeTaskHistory(taskId)
                .catch { }
                .collect { history -> _state.update { state -> if (state.openTaskId == taskId) state.copy(history = history) else state } }
        }
    }

    private fun closeTask() {
        historyJob?.cancel()
        _state.update { it.copy(openTaskId = null, history = null, form = null) }
    }

    private fun act(taskId: String, action: TaskAction, change: suspend (RoomTask) -> Result<Unit>) {
        val state = _state.value
        if (state.workingTaskId != null) return
        val listing = state.board.listingOf(taskId) ?: return
        if (action !in state.actionsOf(listing)) return
        _state.update { it.copy(workingTaskId = taskId) }
        viewModelScope.launch {
            val error = change(listing.task).exceptionOrNull()?.let { it as? TaskError ?: TaskError.Unknown }
            _state.update { it.copy(workingTaskId = null) }
            _effects.send(if (error == null) TasksEffect.Done(action, listing.roomNumber) else TasksEffect.Failed(error))
        }
    }

    private fun openForm(taskId: String, action: TaskAction, form: (RoomTask) -> TaskForm) {
        val listing = _state.value.board.listingOf(taskId) ?: return
        if (action !in _state.value.actionsOf(listing)) return
        _state.update { it.copy(form = form(listing.task)) }
    }

    private fun editForm(change: (TaskForm) -> TaskForm?) = _state.update { state ->
        state.copy(form = state.form?.let { form -> change(form) ?: form })
    }

    private fun editFinish(change: (TaskForm.Finish) -> TaskForm.Finish) =
        editForm { form -> (form as? TaskForm.Finish)?.let(change)?.copy(error = null) }

    // A wrong field keeps the form open with its error; anything else closes it with a message.
    private fun submitForm() {
        val state = _state.value
        val form = state.form ?: return
        if (state.workingTaskId != null) return
        val listing = state.board.listingOf(form.taskId) ?: return
        val action = when (form) {
            is TaskForm.Return -> TaskAction.RETURN
            is TaskForm.Finish -> TaskAction.FINISH
            is TaskForm.Cancel -> TaskAction.CANCEL
        }
        _state.update { it.copy(workingTaskId = form.taskId) }
        viewModelScope.launch {
            val result = when (form) {
                is TaskForm.Return -> returnTask(listing.task, form.note)
                is TaskForm.Finish -> finishTask(listing.task, form.details())
                is TaskForm.Cancel -> cancelTask(listing.task, form.reason)
            }
            val error = result.exceptionOrNull()?.let { it as? TaskError ?: TaskError.Unknown }
            val fieldError = error?.takeIf { it in FIELD_ERRORS }
            _state.update { current ->
                current.copy(
                    workingTaskId = null,
                    form = fieldError?.let { form.withError(it) },
                )
            }
            when {
                error == null -> _effects.send(TasksEffect.Done(action, listing.roomNumber))
                fieldError == null -> _effects.send(TasksEffect.Failed(error))
            }
        }
    }

    private fun minutesSince(task: RoomTask): String {
        val startedAt = task.startedAt ?: return ""
        val minutes = (clock.now() - startedAt).inWholeMinutes.coerceIn(1, MAX_TASK_MINUTES.toLong())
        return minutes.toString()
    }

    private fun TaskForm.Finish.details() = FinishDetails(
        work = work,
        materials = materials,
        cost = costDigits.toLongOrNull(),
        minutes = minutesText.toIntOrNull(),
    )

    private fun TaskForm.withError(error: TaskError): TaskForm = when (this) {
        is TaskForm.Return -> copy(error = error)
        is TaskForm.Finish -> copy(error = error)
        is TaskForm.Cancel -> copy(error = error)
    }

    private companion object {
        const val MAX_MINUTES_DIGITS = 5
        val FIELD_ERRORS = setOf(TaskError.BlankNote, TaskError.BlankWork, TaskError.InvalidMinutes, TaskError.BlankReason)
    }
}
