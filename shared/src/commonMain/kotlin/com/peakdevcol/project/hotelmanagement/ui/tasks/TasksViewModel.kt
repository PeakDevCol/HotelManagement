package com.peakdevcol.project.hotelmanagement.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_PROVIDER_NAME_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoError
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.TakenNight
import com.peakdevcol.project.hotelmanagement.domain.model.operationalDateOf
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_MINUTES
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_TEXT_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_WORK_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.PROVIDER_PHONE_DIGITS
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAssignee
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.usecase.CreateDuePreventiveTasksUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadFreeDaysUseCase
import com.peakdevcol.project.hotelmanagement.domain.model.assignee
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskBoard
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskHistory
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.usecase.AssignChoice
import com.peakdevcol.project.hotelmanagement.domain.usecase.AssignTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.AssigneeOption
import com.peakdevcol.project.hotelmanagement.domain.usecase.AttachPhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.BlockRoomUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.DeleteExpiredPhotosUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadPhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.PreparePhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CancelTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ExtendBlockUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.UnblockRoomUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveAssigneesUseCase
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
        /** Decision 5B of the third PR of M14: checked unless unchecked by hand. */
        val roomNeedsCleaning: Boolean = true,
        override val error: TaskError? = null,
    ) : TaskForm

    /** RF-MAN-03: [taken] are the nights other stays hold, when the last attempt found some. */
    data class Block(
        override val taskId: String,
        val stay: Stay,
        val taken: List<TakenNight> = emptyList(),
        override val error: TaskError? = null,
    ) : TaskForm

    /** Decision 4A of the third PR of M14. */
    data class ExtendBlock(
        override val taskId: String,
        val extraNights: Int = 1,
        val taken: List<TakenNight> = emptyList(),
        override val error: TaskError? = null,
    ) : TaskForm

    /** Decision 4A of the third PR of M14: what lifting means, before doing it. */
    data class Unblock(override val taskId: String, override val error: TaskError? = null) : TaskForm

    /** RF-TAR-06. */
    data class Cancel(override val taskId: String, val reason: String = "", override val error: TaskError? = null) : TaskForm

    /** RF-TAR-02 and RF-MAN-04: it starts on who has the task now. */
    data class Assign(
        override val taskId: String,
        val target: AssignTarget,
        val providerName: String = "",
        val providerPhone: String = "",
        override val error: TaskError? = null,
    ) : TaskForm
}

/** RF-TAR-07 with decision 4A of the fourth PR of M14: the photo of the open task, read when its detail opens. */
sealed interface PhotoLoad {
    val photoId: String

    data class Loading(override val photoId: String) : PhotoLoad
    data class Loaded(override val photoId: String, val jpeg: ByteArray) : PhotoLoad
    data class Missing(override val photoId: String) : PhotoLoad
    data class Failed(override val photoId: String) : PhotoLoad
}

/** Decision 3A of the fifth PR of M14: the free days of the room of the open preventive task, read when its detail opens. */
sealed interface FreeDaysLoad {
    val taskId: String

    data class Loading(override val taskId: String) : FreeDaysLoad
    data class Loaded(override val taskId: String, val days: List<CalendarDate>) : FreeDaysLoad
    data class Failed(override val taskId: String) : FreeDaysLoad
}

/** Who the assignment form gives the task to. */
sealed interface AssignTarget {
    data class Employee(val employeeId: String) : AssignTarget
    data object Provider : AssignTarget
    data object Nobody : AssignTarget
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
    /** RF-TAR-02: who the open assignment form offers, the ones on shift first. Null while it is read. */
    val assignees: List<AssigneeOption>? = null,
    /** RF-MAN-03: the operational day when the block form opened, the first night it can block. */
    val today: CalendarDate? = null,
    val isPickingBlockDates: Boolean = false,
    val photo: PhotoLoad? = null,
    val isPreparingPhoto: Boolean = false,
    val isViewingPhoto: Boolean = false,
    val freeDays: FreeDaysLoad? = null,
) {
    val loadedPhoto: ByteArray? get() = (photo as? PhotoLoad.Loaded)?.jpeg

    fun isLate(listing: TaskListing): Boolean = board.isLate(listing.task, now)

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
    data class OpenAssign(val taskId: String) : TasksIntent
    data class SelectAssignTarget(val target: AssignTarget) : TasksIntent
    data class ProviderNameChange(val text: String) : TasksIntent
    data class ProviderPhoneChange(val text: String) : TasksIntent
    data class OpenBlock(val taskId: String) : TasksIntent
    data class OpenExtendBlock(val taskId: String) : TasksIntent
    data class OpenUnblock(val taskId: String) : TasksIntent
    data object PickBlockDates : TasksIntent
    data class BlockDatesChosen(val firstEpochDay: Long, val lastEpochDay: Long) : TasksIntent
    data object DismissBlockDates : TasksIntent
    data class ExtraNightsChange(val nights: Int) : TasksIntent
    data class RoomCleaningChange(val needsCleaning: Boolean) : TasksIntent

    /** RF-TAR-07: a photo for the open task, as the camera, the gallery or the file left it. */
    data class PhotoPicked(val taskId: String, val image: ByteArray) : TasksIntent
    data object ViewPhoto : TasksIntent
    data object ClosePhoto : TasksIntent
    data object RetryPhoto : TasksIntent
    data object RetryFreeDays : TasksIntent
    data object SubmitForm : TasksIntent
    data object DismissForm : TasksIntent
    data object ReportDamage : TasksIntent
    data object CloseReport : TasksIntent
    data object Retry : TasksIntent
}

sealed interface TasksEffect {
    data class Done(val action: TaskAction, val roomNumber: Int?) : TasksEffect
    data class Failed(val error: TaskError) : TasksEffect

    /** Decision 3A of the third PR of M14: the nights were taken, so the block waits for reception. */
    data object BlockRequested : TasksEffect
    data class PhotoFailed(val error: PhotoError) : TasksEffect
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
    private val assignTask: AssignTaskUseCase,
    private val observeAssignees: ObserveAssigneesUseCase,
    private val blockRoom: BlockRoomUseCase,
    private val extendBlock: ExtendBlockUseCase,
    private val unblockRoom: UnblockRoomUseCase,
    private val loadPhoto: LoadPhotoUseCase,
    private val preparePhoto: PreparePhotoUseCase,
    private val attachPhoto: AttachPhotoUseCase,
    deleteExpiredPhotos: DeleteExpiredPhotosUseCase,
    createDuePreventiveTasks: CreateDuePreventiveTasksUseCase,
    private val loadFreeDays: LoadFreeDaysUseCase,
    minuteTicks: Flow<Instant> = everyMinute(),
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val _state = MutableStateFlow(TasksState())
    val state: StateFlow<TasksState> = _state.asStateFlow()

    private val _effects = Channel<TasksEffect>(Channel.BUFFERED)
    val effects: Flow<TasksEffect> = _effects.receiveAsFlow()

    private var boardJob: Job? = null
    private var historyJob: Job? = null
    private var assigneesJob: Job? = null
    private var photoJob: Job? = null
    private var freeDaysJob: Job? = null

    init {
        // Decision 10A of M14 and decision 3A of its fifth PR: whoever opens the tasks cleans the
        // expired photos and creates the preventive tasks that are due; failing is fine, the next one will.
        viewModelScope.launch { deleteExpiredPhotos() }
        viewModelScope.launch { createDuePreventiveTasks() }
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
            is TasksIntent.OpenAssign -> openAssign(intent.taskId)
            is TasksIntent.SelectAssignTarget -> editAssign { it.copy(target = intent.target) }
            is TasksIntent.ProviderNameChange -> editAssign { it.copy(providerName = intent.text.take(MAX_PROVIDER_NAME_LENGTH)) }
            is TasksIntent.ProviderPhoneChange -> editAssign { it.copy(providerPhone = intent.text.filter(Char::isDigit).take(PROVIDER_PHONE_DIGITS.last)) }
            is TasksIntent.OpenBlock -> openBlock(intent.taskId)
            is TasksIntent.OpenExtendBlock -> openForm(intent.taskId, TaskAction.EXTEND_BLOCK) { TaskForm.ExtendBlock(it.id) }
            is TasksIntent.OpenUnblock -> openForm(intent.taskId, TaskAction.UNBLOCK) { TaskForm.Unblock(it.id) }
            TasksIntent.PickBlockDates -> if (_state.value.form is TaskForm.Block) _state.update { it.copy(isPickingBlockDates = true) }
            is TasksIntent.BlockDatesChosen -> chooseBlockDates(intent.firstEpochDay, intent.lastEpochDay)
            TasksIntent.DismissBlockDates -> _state.update { it.copy(isPickingBlockDates = false) }
            is TasksIntent.ExtraNightsChange -> editForm { (it as? TaskForm.ExtendBlock)?.copy(extraNights = intent.nights, taken = emptyList(), error = null) }
            is TasksIntent.RoomCleaningChange -> editFinish { it.copy(roomNeedsCleaning = intent.needsCleaning) }
            is TasksIntent.PhotoPicked -> addPhoto(intent.taskId, intent.image)
            TasksIntent.ViewPhoto -> _state.update { it.copy(isViewingPhoto = it.loadedPhoto != null) }
            TasksIntent.ClosePhoto -> _state.update { it.copy(isViewingPhoto = false) }
            TasksIntent.RetryPhoto -> _state.value.openTask?.task?.photoId?.let(::showPhoto)
            TasksIntent.RetryFreeDays -> _state.value.openTask?.task?.let(::showFreeDays)
            TasksIntent.SubmitForm -> submitForm()
            TasksIntent.DismissForm -> closeForm()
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
                    followPhotoOfOpenTask()
                }
        }
    }

    private fun openTask(taskId: String) {
        if (_state.value.board.listingOf(taskId) == null) return
        _state.update { it.copy(openTaskId = taskId, history = null, photo = null, isViewingPhoto = false, freeDays = null) }
        followPhotoOfOpenTask()
        _state.value.openTask?.task?.takeIf { it.type == TaskType.PREVENTIVE }?.let(::showFreeDays)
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
        assigneesJob?.cancel()
        photoJob?.cancel()
        freeDaysJob?.cancel()
        _state.update { it.copy(openTaskId = null, history = null, form = null, assignees = null, photo = null, isViewingPhoto = false, freeDays = null) }
    }

    // V7: the photo is read only when the detail is open, and again when the task gets another one.
    private fun followPhotoOfOpenTask() {
        val photoId = _state.value.openTask?.task?.photoId
        if (photoId == _state.value.photo?.photoId) return
        if (photoId == null) {
            photoJob?.cancel()
            _state.update { it.copy(photo = null, isViewingPhoto = false) }
        } else {
            showPhoto(photoId)
        }
    }

    private fun showPhoto(photoId: String) {
        photoJob?.cancel()
        _state.update { it.copy(photo = PhotoLoad.Loading(photoId)) }
        photoJob = viewModelScope.launch {
            val result = loadPhoto(photoId)
            val load = result.fold(
                onSuccess = { photo -> photo?.let { PhotoLoad.Loaded(photoId, it.jpeg) } ?: PhotoLoad.Missing(photoId) },
                onFailure = { PhotoLoad.Failed(photoId) },
            )
            _state.update { state -> if (state.photo?.photoId == photoId) state.copy(photo = load) else state }
        }
    }

    private fun showFreeDays(task: RoomTask) {
        freeDaysJob?.cancel()
        _state.update { it.copy(freeDays = FreeDaysLoad.Loading(task.id)) }
        freeDaysJob = viewModelScope.launch {
            val load = loadFreeDays(task.roomId).fold(
                onSuccess = { days -> FreeDaysLoad.Loaded(task.id, days) },
                onFailure = { FreeDaysLoad.Failed(task.id) },
            )
            _state.update { state -> if (state.openTaskId == task.id) state.copy(freeDays = load) else state }
        }
    }

    // RF-TAR-07: compressed first, so what is saved never passes the size of the parameter.
    private fun addPhoto(taskId: String, image: ByteArray) {
        val state = _state.value
        if (state.isPreparingPhoto || state.workingTaskId != null) return
        val listing = state.board.listingOf(taskId) ?: return
        if (TaskAction.ATTACH_PHOTO !in state.actionsOf(listing)) return
        _state.update { it.copy(isPreparingPhoto = true) }
        viewModelScope.launch {
            val jpeg = preparePhoto(image).getOrElse { error ->
                _state.update { it.copy(isPreparingPhoto = false) }
                _effects.send(TasksEffect.PhotoFailed(error as? PhotoError ?: PhotoError.Unknown))
                return@launch
            }
            val error = attachPhoto(listing.task, jpeg).exceptionOrNull()?.let { it as? TaskError ?: TaskError.Unknown }
            _state.update { it.copy(isPreparingPhoto = false) }
            _effects.send(if (error == null) TasksEffect.Done(TaskAction.ATTACH_PHOTO, listing.roomNumber) else TasksEffect.Failed(error))
        }
    }

    private fun closeForm() {
        assigneesJob?.cancel()
        _state.update { it.copy(form = null, assignees = null, isPickingBlockDates = false) }
    }

    // Who is on shift comes live, so the form follows whoever marks their entry meanwhile.
    private fun openAssign(taskId: String) {
        val listing = _state.value.board.listingOf(taskId) ?: return
        openForm(taskId, TaskAction.ASSIGN) { task ->
            TaskForm.Assign(task.id, target = task.assignee.toTarget(), providerName = task.provider?.name.orEmpty(), providerPhone = task.provider?.phone.orEmpty())
        }
        if (_state.value.form !is TaskForm.Assign) return
        assigneesJob?.cancel()
        _state.update { it.copy(assignees = null) }
        assigneesJob = viewModelScope.launch {
            observeAssignees(listing.task.kind)
                .catch { emit(emptyList()) }
                .collect { options -> _state.update { it.copy(assignees = options) } }
        }
    }

    // RF-MAN-03: it starts on the days reception was asked for, or on tonight.
    private fun openBlock(taskId: String) {
        val today = operationalDateOf(clock.now(), _state.value.board.settings.operationalDayStartMinutes)
        openForm(taskId, TaskAction.BLOCK) { task -> TaskForm.Block(task.id, stay = task.blockRequest?.takeIf { it.checkIn >= today } ?: Stay(today, today.plusDays(1))) }
        if (_state.value.form is TaskForm.Block) _state.update { it.copy(today = today) }
    }

    private fun chooseBlockDates(firstEpochDay: Long, lastEpochDay: Long) {
        val stay = Stay(CalendarDate.fromEpochDay(firstEpochDay), CalendarDate.fromEpochDay(lastEpochDay))
        _state.update { state ->
            state.copy(isPickingBlockDates = false, form = (state.form as? TaskForm.Block)?.copy(stay = stay, taken = emptyList(), error = null) ?: state.form)
        }
    }

    private fun editAssign(change: (TaskForm.Assign) -> TaskForm.Assign) =
        editForm { form -> (form as? TaskForm.Assign)?.let(change)?.copy(error = null) }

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
            is TaskForm.Assign -> TaskAction.ASSIGN
            is TaskForm.Block -> TaskAction.BLOCK
            is TaskForm.ExtendBlock -> TaskAction.EXTEND_BLOCK
            is TaskForm.Unblock -> TaskAction.UNBLOCK
        }
        // Giving a pending task to who already has it changes nothing.
        if (form is TaskForm.Assign && listing.task.state == TaskState.PENDING && form.target == listing.task.assignee.toTarget() && form.target != AssignTarget.Provider) {
            closeForm()
            return
        }
        _state.update { it.copy(workingTaskId = form.taskId) }
        viewModelScope.launch {
            val result = when (form) {
                is TaskForm.Return -> returnTask(listing.task, form.note)
                is TaskForm.Finish -> finishTask(listing.task, form.details(), listing.block, listing.room)
                is TaskForm.Cancel -> cancelTask(listing.task, form.reason, listing.block)
                is TaskForm.Assign -> assignTask(listing.task, form.choice())
                is TaskForm.Block -> blockRoom(listing.task, form.stay)
                is TaskForm.ExtendBlock -> listing.block?.let { extendBlock(listing.task, it, form.extraNights) } ?: Result.failure(TaskError.Changed)
                is TaskForm.Unblock -> listing.block?.let { unblockRoom(listing.task, it) } ?: Result.failure(TaskError.Changed)
            }
            val error = result.exceptionOrNull()?.let { it as? TaskError ?: TaskError.Unknown }
            // Decision 3A of the third PR of M14: the taken nights stay in sight, in the form.
            val fieldError = error?.takeIf { it in FIELD_ERRORS || it is TaskError.NightsTaken }
            _state.update { current ->
                current.copy(
                    workingTaskId = null,
                    form = fieldError?.let { form.withError(it) },
                    assignees = current.assignees.takeIf { fieldError != null },
                )
            }
            if (fieldError == null) assigneesJob?.cancel()
            when {
                error == null -> _effects.send(TasksEffect.Done(action, listing.roomNumber))
                error is TaskError.NightsTaken && error.requested -> _effects.send(TasksEffect.BlockRequested)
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
        roomNeedsCleaning = roomNeedsCleaning,
    )

    private fun TaskForm.withError(error: TaskError): TaskForm = when (this) {
        is TaskForm.Return -> copy(error = error)
        is TaskForm.Finish -> copy(error = error)
        is TaskForm.Cancel -> copy(error = error)
        is TaskForm.Assign -> copy(error = error)
        is TaskForm.Block -> copy(error = error, taken = (error as? TaskError.NightsTaken)?.nights.orEmpty())
        is TaskForm.ExtendBlock -> copy(error = error, taken = (error as? TaskError.NightsTaken)?.nights.orEmpty())
        is TaskForm.Unblock -> copy(error = error)
    }

    private fun TaskForm.Assign.choice(): AssignChoice = when (target) {
        is AssignTarget.Employee -> AssignChoice.Employee(target.employeeId)
        AssignTarget.Provider -> AssignChoice.Provider(providerName, providerPhone)
        AssignTarget.Nobody -> AssignChoice.Nobody
    }

    private fun TaskAssignee.toTarget(): AssignTarget = when (this) {
        is TaskAssignee.Employee -> AssignTarget.Employee(employeeId)
        is TaskAssignee.Provider -> AssignTarget.Provider
        TaskAssignee.Nobody -> AssignTarget.Nobody
    }

    private companion object {
        const val MAX_MINUTES_DIGITS = 5
        val FIELD_ERRORS = setOf(
            TaskError.BlankNote,
            TaskError.BlankWork,
            TaskError.InvalidMinutes,
            TaskError.BlankReason,
            TaskError.InvalidAssignee,
            TaskError.BlankProviderName,
            TaskError.InvalidProviderPhone,
            TaskError.InvalidBlockDates,
        )
    }
}
