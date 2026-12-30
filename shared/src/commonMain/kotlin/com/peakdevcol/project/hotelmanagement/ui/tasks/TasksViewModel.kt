package com.peakdevcol.project.hotelmanagement.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_PROVIDER_NAME_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_MINUTES
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_TEXT_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_WORK_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.PROVIDER_PHONE_DIGITS
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoError
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.model.operationalDateOf
import com.peakdevcol.project.hotelmanagement.domain.usecase.AssignChoice
import com.peakdevcol.project.hotelmanagement.domain.usecase.AssignTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.AttachPhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.BeginCleaningUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.BlockRoomUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CancelTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckAllItemsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckItemUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CreateDailyCleaningTasksUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CreateDuePreventiveTasksUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.DeleteExpiredPhotosUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ExtendBlockUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishCleaningUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishDetails
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadFreeDaysUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadPhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.MarkNotDoneUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveAssigneesUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskBoardUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskHistoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.PreparePhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.PrioritizeTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReturnTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.StartTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TakeTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.UnblockRoomUseCase
import com.peakdevcol.project.hotelmanagement.ui.ScreenListeners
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
    private val finishCleaning: FinishCleaningUseCase,
    private val markNotDone: MarkNotDoneUseCase,
    private val prioritizeTask: PrioritizeTaskUseCase,
    createDailyCleaningTasks: CreateDailyCleaningTasksUseCase,
    private val checkItem: CheckItemUseCase,
    private val beginCleaning: BeginCleaningUseCase,
    private val checkAllItems: CheckAllItemsUseCase,
    minuteTicks: Flow<Instant> = everyMinute(),
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val _state = MutableStateFlow(TasksState())
    val state: StateFlow<TasksState> = _state.asStateFlow()
    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)

    private val _effects = Channel<TasksEffect>(Channel.BUFFERED)
    val effects: Flow<TasksEffect> = _effects.receiveAsFlow()

    private var photoJob: Job? = null
    private var freeDaysJob: Job? = null

    /** What another screen asked to open and the list, not read yet or from a while ago, does not have. */
    private var waitingRequest: TasksRequest? = null

    /** The kind of tasks whose possible assignees are being read. */
    private var followedKind: TaskKind? = null

    init {
        // Decision 10A of M14 and decision 3A of its fifth PR: whoever opens the tasks cleans the
        // expired photos and creates the preventive tasks that are due; failing is fine, the next one will.
        viewModelScope.launch { deleteExpiredPhotos() }
        viewModelScope.launch { createDuePreventiveTasks() }
        // RF-LIM-01 with decision 3A of M15: the first one of the operational day creates its cleanings.
        viewModelScope.launch { createDailyCleaningTasks() }
        listenToBoard()
        listeners.listen("minuteTicks") {
            minuteTicks.collect { now -> _state.update { it.copy(now = now) } }
        }
    }

    fun onIntent(intent: TasksIntent) {
        // The window says where the detail goes on its own: nobody asked for anything else.
        if (intent !is TasksIntent.PlaceDetail) waitingRequest = null
        when (intent) {
            is TasksIntent.PlaceDetail -> placeDetail(intent.beside)
            is TasksIntent.Open -> open(intent.request)
            is TasksIntent.OpenTask -> openTask(intent.taskId)
            TasksIntent.CloseTask -> closeTask()
            is TasksIntent.Take -> act(intent.taskId, TaskAction.TAKE) { takeTask(it) }
            is TasksIntent.Start -> act(intent.taskId, TaskAction.START) { startTask(it) }
            is TasksIntent.Begin -> act(intent.taskId, TaskAction.TAKE, done = TaskAction.START) { beginCleaning(it) }
            is TasksIntent.OpenReturn -> openForm(intent.taskId, TaskAction.RETURN) { TaskForm.Return(it.id) }
            is TasksIntent.OpenFinish -> openFinish(intent.taskId)
            is TasksIntent.OpenCancel -> openForm(intent.taskId, TaskAction.CANCEL) { TaskForm.Cancel(it.id) }
            is TasksIntent.NoteChange -> editForm { (it as? TaskForm.Return)?.copy(note = intent.text.take(MAX_TASK_TEXT_LENGTH), error = null) }
            is TasksIntent.WorkChange -> editFinish { it.copy(work = intent.text.take(MAX_TASK_WORK_LENGTH)) }
            is TasksIntent.MaterialsChange -> editFinish { it.copy(materials = intent.text.take(MAX_TASK_TEXT_LENGTH)) }
            is TasksIntent.CostChange -> editFinish { it.copy(costDigits = intent.digits.filter(Char::isDigit)) }
            is TasksIntent.MinutesChange -> editFinish { it.copy(minutesText = intent.text.filter(Char::isDigit).take(MAX_MINUTES_DIGITS)) }
            is TasksIntent.ReasonChange -> editForm { (it as? TaskForm.Cancel)?.copy(reason = intent.text.take(MAX_TASK_TEXT_LENGTH), error = null) }
            is TasksIntent.OpenAssign -> openForm(intent.taskId, TaskAction.ASSIGN) { TaskForm.Assign(it.id) }
            is TasksIntent.AssignTo -> act(intent.taskId, TaskAction.ASSIGN) { assignTask(it, AssignChoice.Employee(intent.employeeId)) }
            is TasksIntent.LeaveUnassigned -> act(intent.taskId, TaskAction.ASSIGN) { assignTask(it, AssignChoice.Nobody) }
            is TasksIntent.OpenProvider -> openForm(intent.taskId, TaskAction.ASSIGN) { TaskForm.Provider(it.id, name = it.provider?.name.orEmpty(), phone = it.provider?.phone.orEmpty()) }
            is TasksIntent.ProviderNameChange -> editProvider { it.copy(name = intent.text.take(MAX_PROVIDER_NAME_LENGTH)) }
            is TasksIntent.ProviderPhoneChange -> editProvider { it.copy(phone = intent.text.filter(Char::isDigit).take(PROVIDER_PHONE_DIGITS.last)) }
            is TasksIntent.OpenBlock -> openBlock(intent.taskId)
            is TasksIntent.OpenExtendBlock -> openForm(intent.taskId, TaskAction.EXTEND_BLOCK) { TaskForm.ExtendBlock(it.id) }
            is TasksIntent.OpenUnblock -> openForm(intent.taskId, TaskAction.UNBLOCK) { TaskForm.Unblock(it.id) }
            is TasksIntent.PickBlockDay -> pickBlockDay(intent.day)
            is TasksIntent.BlockDayChosen -> chooseBlockDay(CalendarDate.fromEpochDay(intent.epochDay))
            TasksIntent.DismissBlockDay -> _state.update { it.copy(pickingBlockDay = null) }
            is TasksIntent.SelectBlockLength -> editBlock { it.copy(until = intent.length.nights?.let { nights -> it.from.plusDays(nights.toLong()) }) }
            is TasksIntent.ExtraNightsChange -> editForm { (it as? TaskForm.ExtendBlock)?.copy(extraNights = intent.nights, taken = emptyList(), error = null) }
            is TasksIntent.RoomCleaningChange -> editFinish { it.copy(roomNeedsCleaning = intent.needsCleaning) }
            is TasksIntent.PhotoPicked -> addPhoto(intent.taskId, intent.image)
            TasksIntent.ViewPhoto -> _state.update { it.copy(isViewingPhoto = it.loadedPhoto != null) }
            TasksIntent.ClosePhoto -> _state.update { it.copy(isViewingPhoto = false) }
            TasksIntent.RetryPhoto -> _state.value.openTask?.task?.photoId?.let(::showPhoto)
            TasksIntent.RetryFreeDays -> _state.value.openTask?.task?.let(::showFreeDays)
            is TasksIntent.OpenNotDone -> openForm(intent.taskId, TaskAction.NOT_DONE) { TaskForm.NotDone(it.id) }
            is TasksIntent.SelectNotDoneReason -> editForm { (it as? TaskForm.NotDone)?.copy(reason = intent.reason, error = null) }
            is TasksIntent.Prioritize -> act(intent.taskId, TaskAction.PRIORITIZE) { prioritizeTask(it) }
            is TasksIntent.SelectKind -> _state.update { it.copy(kindFilter = intent.kind, urgentOnly = false) }
            TasksIntent.SelectUrgent -> showOnlyUrgent()
            is TasksIntent.ToggleChecklistItem -> saveChecklist(intent.taskId) { checkItem(it, intent.index) }
            is TasksIntent.CheckAllItems -> saveChecklist(intent.taskId) { checkAllItems(it) }
            is TasksIntent.RegisterLostItem -> _state.update { it.leavingDetail().copy(lostItemRoomNumber = intent.roomNumber, form = null) }
            TasksIntent.CloseLostItem -> _state.update { it.copy(lostItemRoomNumber = null) }
            TasksIntent.SubmitForm -> submitForm()
            TasksIntent.DismissForm -> closeForm()
            is TasksIntent.ReportDamage -> if (_state.value.canReport) {
                _state.update { it.leavingDetail().copy(isReporting = true, reportRoomNumber = intent.roomNumber, form = null) }
            }
            TasksIntent.CloseReport -> _state.update { it.copy(isReporting = false, reportRoomNumber = null) }
            TasksIntent.Retry -> listenToBoard()
        }
        followAssignees()
    }

    // Beside the list, the detail stays; over it, it makes room for the form.
    private fun TasksState.leavingDetail(): TasksState = if (detailBeside) this else copy(openTaskId = null)

    private fun placeDetail(beside: Boolean) {
        _state.update { it.copy(detailBeside = beside) }
        // Another screen may ask to assign before the window is measured.
        val state = _state.value
        val listing = (state.form as? TaskForm.Assign)?.let { state.board.listingOf(it.taskId) } ?: return
        if (state.assignsBeside(listing)) {
            _state.update { it.copy(form = null) }
            openTask(listing.task.id)
        }
    }

    // Who is on shift comes live, so the list follows whoever marks their entry meanwhile. It is read
    // only while a task can be assigned (RNF-12).
    private fun followAssignees() {
        val kind = _state.value.assigningKind
        if (kind == followedKind) return
        followedKind = kind
        _state.update { it.copy(assignees = null) }
        if (kind == null) {
            listeners.stop("assignees")
        } else {
            listeners.listen("assignees") {
                observeAssignees(kind)
                    .catch { emit(emptyList()) }
                    .collect { options -> _state.update { it.copy(assignees = options) } }
            }
        }
    }

    private fun listenToBoard() {
        _state.update { it.copy(isLoading = true, loadFailed = false) }
        listeners.listen("board") {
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
                            urgentOnly = state.urgentOnly && board.urgentNotStarted.isNotEmpty(),
                        )
                    }
                    if (_state.value.openTaskId == null) listeners.stop("history")
                    followPhotoOfOpenTask()
                    waitingRequest?.let(::open)
                    followAssignees()
                }
        }
    }

    private fun open(request: TasksRequest) {
        val board = _state.value.board
        val isThere = when (request) {
            TasksRequest.Urgent -> board.urgentNotStarted.isNotEmpty()
            is TasksRequest.Detail -> board.listingOf(request.taskId) != null
            is TasksRequest.Assign -> board.listingOf(request.taskId) != null
        }
        waitingRequest = request.takeUnless { isThere }
        if (!isThere) return
        closeTask()
        when (request) {
            TasksRequest.Urgent -> showOnlyUrgent()
            is TasksRequest.Detail -> openTask(request.taskId)
            is TasksRequest.Assign -> openAssignment(request.taskId)
        }
    }

    private fun showOnlyUrgent() {
        _state.update { it.copy(kindFilter = null, urgentOnly = it.offersUrgent) }
    }

    private fun openTask(taskId: String) {
        if (_state.value.board.listingOf(taskId) == null) return
        _state.update { it.copy(openTaskId = taskId, history = null, photo = null, isViewingPhoto = false, freeDays = null) }
        followPhotoOfOpenTask()
        _state.value.openTask?.task?.takeIf { it.type == TaskType.PREVENTIVE }?.let(::showFreeDays)
        // The detail works without its history, which shows up once it can be read.
        listeners.listen("history") {
            observeTaskHistory(taskId)
                .catch { }
                .collect { history -> _state.update { state -> if (state.openTaskId == taskId) state.copy(history = history) else state } }
        }
    }

    private fun closeTask() {
        listeners.stop("history")
        photoJob?.cancel()
        freeDaysJob?.cancel()
        _state.update { it.copy(openTaskId = null, history = null, form = null, photo = null, isViewingPhoto = false, freeDays = null) }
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

    // Decision 4A of the second PR of M15: saved at once and silently; the list shows it from the task itself.
    private fun saveChecklist(taskId: String, save: suspend (RoomTask) -> Result<Unit>) {
        val task = _state.value.board.listingOf(taskId)?.task ?: return
        viewModelScope.launch {
            save(task).onFailure { error -> _effects.send(TasksEffect.Failed(error as? TaskError ?: TaskError.Unknown)) }
        }
    }

    // Decision 3A of the first PR of M15: a cleaning finishes with one touch; a maintenance asks what was done.
    private fun openFinish(taskId: String) {
        val task = _state.value.board.listingOf(taskId)?.task ?: return
        if (task.kind == TaskKind.CLEANING) {
            act(taskId, TaskAction.FINISH) { finishCleaning(it) }
        } else {
            openForm(taskId, TaskAction.FINISH) { TaskForm.Finish(it.id, minutesText = minutesSince(it)) }
        }
    }

    private fun closeForm() = _state.update { it.copy(form = null, pickingBlockDay = null) }

    // Beside the list, a free task is assigned from its detail.
    private fun openAssignment(taskId: String) {
        val listing = _state.value.board.listingOf(taskId) ?: return
        if (_state.value.assignsBeside(listing)) openTask(taskId) else openForm(taskId, TaskAction.ASSIGN) { TaskForm.Assign(it.id) }
    }

    // RF-MAN-03: it starts on the days reception was asked for, or on tonight.
    private fun openBlock(taskId: String) {
        val today = operationalDateOf(clock.now(), _state.value.board.settings.operationalDayStartMinutes)
        openForm(taskId, TaskAction.BLOCK) { task ->
            val stay = task.blockRequest?.takeIf { it.checkIn >= today } ?: Stay(today, today.plusDays(1))
            TaskForm.Block(task.id, from = stay.checkIn, until = stay.checkOut)
        }
        if (_state.value.form is TaskForm.Block) _state.update { it.copy(today = today) }
    }

    private fun pickBlockDay(day: BlockDay) {
        if (_state.value.form is TaskForm.Block) _state.update { it.copy(pickingBlockDay = day) }
    }

    // A new first night keeps the length chosen, so a shortcut still means the same; the end is
    // always after the first night and at most 30 nights later.
    private fun chooseBlockDay(day: CalendarDate) {
        val picking = _state.value.pickingBlockDay
        _state.update { it.copy(pickingBlockDay = null) }
        editBlock { form ->
            when (picking) {
                BlockDay.FROM -> form.copy(from = day, until = form.until?.let { day.plusDays(it.epochDay - form.from.epochDay) })
                BlockDay.UNTIL -> form.copy(until = day)
                null -> form
            }
        }
    }

    private fun editBlock(change: (TaskForm.Block) -> TaskForm.Block) = _state.update { state ->
        val form = state.form as? TaskForm.Block ?: return@update state
        state.copy(form = change(form).copy(taken = emptyList(), error = null))
    }

    private fun editProvider(change: (TaskForm.Provider) -> TaskForm.Provider) =
        editForm { form -> (form as? TaskForm.Provider)?.let(change)?.copy(error = null) }

    // [action] is what the task must allow now; [done], what the message says was done.
    private fun act(taskId: String, action: TaskAction, done: TaskAction = action, change: suspend (RoomTask) -> Result<Unit>) {
        val state = _state.value
        if (state.workingTaskId != null) return
        val listing = state.board.listingOf(taskId) ?: return
        if (action !in state.actionsOf(listing)) return
        _state.update { it.copy(workingTaskId = taskId) }
        viewModelScope.launch {
            val error = change(listing.task).exceptionOrNull()?.let { it as? TaskError ?: TaskError.Unknown }
            _state.update { state -> state.copy(workingTaskId = null, form = state.form.takeUnless { it is TaskForm.Assign && it.taskId == taskId }) }
            followAssignees()
            _effects.send(if (error == null) TasksEffect.Done(done, listing.roomNumber) else TasksEffect.Failed(error))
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
            is TaskForm.Provider -> TaskAction.ASSIGN
            is TaskForm.Assign -> return
            is TaskForm.Block -> TaskAction.BLOCK
            is TaskForm.ExtendBlock -> TaskAction.EXTEND_BLOCK
            is TaskForm.Unblock -> TaskAction.UNBLOCK
            is TaskForm.NotDone -> TaskAction.NOT_DONE
        }
        _state.update { it.copy(workingTaskId = form.taskId) }
        viewModelScope.launch {
            val result = when (form) {
                is TaskForm.Return -> returnTask(listing.task, form.note)
                is TaskForm.Finish -> finishTask(listing.task, form.details(), listing.block, listing.room)
                is TaskForm.Cancel -> cancelTask(listing.task, form.reason, listing.block)
                is TaskForm.Provider -> assignTask(listing.task, AssignChoice.Provider(form.name, form.phone))
                is TaskForm.Assign -> return@launch
                is TaskForm.Block -> blockRoom(listing.task, form.days)
                is TaskForm.ExtendBlock -> listing.block?.let { extendBlock(listing.task, it, form.extraNights) } ?: Result.failure(TaskError.Changed)
                is TaskForm.Unblock -> listing.block?.let { unblockRoom(listing.task, it) } ?: Result.failure(TaskError.Changed)
                is TaskForm.NotDone -> form.reason?.let { markNotDone(listing.task, it) } ?: Result.failure(TaskError.BlankReason)
            }
            val error = result.exceptionOrNull()?.let { it as? TaskError ?: TaskError.Unknown }
            // Decision 3A of the third PR of M14: the taken nights stay in sight, in the form.
            val fieldError = error?.takeIf { it in FIELD_ERRORS || it is TaskError.NightsTaken }
            _state.update { current ->
                current.copy(
                    workingTaskId = null,
                    form = fieldError?.let { form.withError(it) },
                )
            }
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
        is TaskForm.Assign -> this
        is TaskForm.Provider -> copy(error = error)
        is TaskForm.Block -> copy(error = error, taken = (error as? TaskError.NightsTaken)?.nights.orEmpty())
        is TaskForm.ExtendBlock -> copy(error = error, taken = (error as? TaskError.NightsTaken)?.nights.orEmpty())
        is TaskForm.Unblock -> copy(error = error)
        is TaskForm.NotDone -> copy(error = error)
    }

    private companion object {
        const val MAX_MINUTES_DIGITS = 5
        val FIELD_ERRORS = setOf(
            TaskError.BlankNote,
            TaskError.BlankWork,
            TaskError.InvalidMinutes,
            TaskError.BlankReason,
            TaskError.BlankProviderName,
            TaskError.InvalidProviderPhone,
            TaskError.InvalidBlockDates,
        )
    }
}
