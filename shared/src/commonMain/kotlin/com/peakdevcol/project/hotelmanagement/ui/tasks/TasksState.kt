package com.peakdevcol.project.hotelmanagement.ui.tasks

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoError
import com.peakdevcol.project.hotelmanagement.domain.model.BlockDays
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_BLOCK_NIGHTS
import com.peakdevcol.project.hotelmanagement.domain.model.TakenNight
import com.peakdevcol.project.hotelmanagement.domain.model.operationalDateOf
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.TaskGroup
import com.peakdevcol.project.hotelmanagement.domain.model.NotDoneReason
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskBoard
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskHistory
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.usecase.AssigneeOption
import com.peakdevcol.project.hotelmanagement.domain.usecase.RankedAssignee
import com.peakdevcol.project.hotelmanagement.domain.usecase.rankedBy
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

    /**
     * RF-MAN-03: [taken] are the nights other stays hold, when the last attempt found some. Item 8
     * of the review of 2026-12-21: [until] is chosen on a calendar or with a shortcut, and is null
     * for a block with no end date.
     */
    data class Block(
        override val taskId: String,
        val from: CalendarDate,
        val until: CalendarDate?,
        val taken: List<TakenNight> = emptyList(),
        override val error: TaskError? = null,
    ) : TaskForm {
        val days: BlockDays get() = BlockDays(from, until)

        val length: BlockLength? get() = BlockLength.entries.firstOrNull { it.nights?.let { nights -> from.plusDays(nights.toLong()) } == until }
    }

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

    /** RF-LIM-05: "no molestar" or the guest refused the service. */
    data class NotDone(override val taskId: String, val reason: NotDoneReason? = null, override val error: TaskError? = null) : TaskForm

    /** RF-TAR-02: who the task can go to. One touch on someone gives it to them, with nothing to confirm. */
    data class Assign(override val taskId: String) : TaskForm {
        override val error: TaskError? get() = null
    }

    /** RF-MAN-04: the data of the provider the task goes to, starting with the one it has. */
    data class Provider(
        override val taskId: String,
        val name: String = "",
        val phone: String = "",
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

/** What another screen asks "Tareas" to open (RF-MAN-02 and RF-EMP-08). */
sealed interface TasksRequest {
    /** Only the urgent tasks nobody has started. */
    data object Urgent : TasksRequest
    data class Detail(val taskId: String) : TasksRequest
    data class Assign(val taskId: String) : TasksRequest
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
    /** RF-MAN-01: the form to report a damage is open, with its room already chosen when it comes from a cleaning (RF-LIM-06). */
    val isReporting: Boolean = false,
    val reportRoomNumber: Int? = null,
    /** RF-LIM-07: the form to register a forgotten object of a cleaning is open, for this room. */
    val lostItemRoomNumber: Int? = null,
    /** The kind of tasks the list shows, for who sees more than one (reception and the administrators); null shows all. */
    val kindFilter: TaskKind? = null,
    /** RF-MAN-02: the list shows only the urgent tasks nobody has started. It goes away with the last one. */
    val urgentOnly: Boolean = false,
    /** RF-TAR-02: who the task can be given to. Null while it is read, and when nothing offers them. */
    val assignees: List<AssigneeOption>? = null,
    /** RF-MAN-03: the operational day when the block form opened, the first night it can block. */
    val today: CalendarDate? = null,
    val pickingBlockDay: BlockDay? = null,
    val photo: PhotoLoad? = null,
    val isPreparingPhoto: Boolean = false,
    val isViewingPhoto: Boolean = false,
    val freeDays: FreeDaysLoad? = null,
    /** The window has room for the detail beside the list, instead of over it. */
    val detailBeside: Boolean = false,
) {
    val loadedPhoto: ByteArray? get() = (photo as? PhotoLoad.Loaded)?.jpeg

    fun isLate(listing: TaskListing): Boolean = board.isLate(listing.task, now)

    /** The operational day of [now], once the clock has ticked. */
    val operationalToday: CalendarDate?
        get() = now.takeIf { it != Instant.DISTANT_PAST }?.let { operationalDateOf(it, board.settings.operationalDayStartMinutes) }

    /** The kinds of the tasks in the list, cleaning first, to offer the filter only when there is more than one. */
    val kinds: List<TaskKind> get() = ((board.tasks + board.waiting).map { it.task.kind } + listOfNotNull(kindFilter)).distinct().sortedBy { it != TaskKind.CLEANING }

    /**
     * The groups of the list with the filter applied, and at the end the cleanings left for "no
     * molestar" whose hours already passed (decision 8A of M15).
     */
    val groups: List<Pair<TaskGroup, List<TaskListing>>>
        get() {
            fun shown(listings: List<TaskListing>) =
                listings.filter { (kindFilter == null || it.task.kind == kindFilter) && (!urgentOnly || it.task.isUrgentNotStarted) }
            val open = board.groups.mapNotNull { (group, listings) -> shown(listings).takeIf { it.isNotEmpty() }?.let { group to it } }
            val retry = shown(board.retryAt(now))
            return if (retry.isEmpty()) open else open + (TaskGroup.RETRY to retry)
        }

    /** How many tasks the list has of [kind], or of all of them with null, whatever the filter is. */
    fun countOf(kind: TaskKind?): Int = (board.tasks + board.retryAt(now)).count { kind == null || it.task.kind == kind }

    /** Decision of 2026-12-30: offered while there is an urgent one, however the list was opened. */
    val offersUrgent: Boolean get() = board.urgentNotStarted.isNotEmpty()

    /** The kinds to choose from. A single one would show the same as all, unless it is the one chosen. */
    val kindsToFilter: List<TaskKind> get() = kinds.takeIf { it.size > 1 || kindFilter != null }.orEmpty()

    val showsFilter: Boolean get() = offersUrgent || kinds.size > 1

    val openTask: TaskListing? get() = openTaskId?.let(board::listingOf)

    /** RF-TAR-02: who the task can go to, the best one first. */
    val rankedAssignees: List<RankedAssignee>? get() = assignees?.rankedBy(board)

    /** The detail beside the list has room to assign a free task right there. */
    fun assignsBeside(listing: TaskListing): Boolean =
        detailBeside && listing.task.isFree && TaskAction.ASSIGN in actionsOf(listing)

    /** The kind of the task that can be assigned now, in its form or beside the list; null when there is none. */
    val assigningKind: TaskKind?
        get() {
            val listing = (form as? TaskForm.Assign)?.let { board.listingOf(it.taskId) } ?: openTask?.takeIf(::assignsBeside)
            return listing?.task?.kind
        }

    val canReport: Boolean get() = board.user != null

    // Item 8 of the review of 2026-12-21: a block with no end date is lifted, never extended.
    fun actionsOf(listing: TaskListing): List<TaskAction> =
        board.actionsOf(listing.task).filterNot { it == TaskAction.EXTEND_BLOCK && listing.block?.isOpenEnded == true }
}

sealed interface TasksIntent {
    data class PlaceDetail(val beside: Boolean) : TasksIntent
    data class Open(val request: TasksRequest) : TasksIntent
    data class OpenTask(val taskId: String) : TasksIntent
    data object CloseTask : TasksIntent
    data class Take(val taskId: String) : TasksIntent
    data class Start(val taskId: String) : TasksIntent

    /** RF-LIM-03: takes a free cleaning and starts it in one touch. */
    data class Begin(val taskId: String) : TasksIntent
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
    data class AssignTo(val taskId: String, val employeeId: String) : TasksIntent
    data class LeaveUnassigned(val taskId: String) : TasksIntent
    data class OpenProvider(val taskId: String) : TasksIntent
    data class ProviderNameChange(val text: String) : TasksIntent
    data class ProviderPhoneChange(val text: String) : TasksIntent
    data class OpenBlock(val taskId: String) : TasksIntent
    data class OpenExtendBlock(val taskId: String) : TasksIntent
    data class OpenUnblock(val taskId: String) : TasksIntent
    data class PickBlockDay(val day: BlockDay) : TasksIntent
    data class BlockDayChosen(val epochDay: Long) : TasksIntent
    data object DismissBlockDay : TasksIntent
    data class SelectBlockLength(val length: BlockLength) : TasksIntent
    data class ExtraNightsChange(val nights: Int) : TasksIntent
    data class RoomCleaningChange(val needsCleaning: Boolean) : TasksIntent

    /** RF-TAR-07: a photo for the open task, as the camera, the gallery or the file left it. */
    data class PhotoPicked(val taskId: String, val image: ByteArray) : TasksIntent
    data object ViewPhoto : TasksIntent
    data object ClosePhoto : TasksIntent
    data object RetryPhoto : TasksIntent
    data object RetryFreeDays : TasksIntent

    /** RF-LIM-05. */
    data class OpenNotDone(val taskId: String) : TasksIntent
    data class SelectNotDoneReason(val reason: NotDoneReason) : TasksIntent

    /** RF-LIM-02 with decision 7A of M15. */
    data class Prioritize(val taskId: String) : TasksIntent
    data class SelectKind(val kind: TaskKind?) : TasksIntent
    data object SelectUrgent : TasksIntent

    /** RF-LIM-04: checks or unchecks a point of the list of a cleaning in progress. */
    data class ToggleChecklistItem(val taskId: String, val index: Int) : TasksIntent

    /** RF-LIM-04: checks the whole list at once. */
    data class CheckAllItems(val taskId: String) : TasksIntent

    /** RF-LIM-07 with decision 1A of the third PR of M15: what was found while cleaning. */
    data class RegisterLostItem(val roomNumber: Int) : TasksIntent
    data object CloseLostItem : TasksIntent
    data object SubmitForm : TasksIntent
    data object DismissForm : TasksIntent
    /** RF-MAN-01, or RF-LIM-06 from a cleaning, with its room already chosen. */
    data class ReportDamage(val roomNumber: Int? = null) : TasksIntent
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

/** Item 8 of the review of 2026-12-21: the shortcuts of the end of a block; [OPEN_ENDED] has none. */
enum class BlockLength(val nights: Int?) {
    ONE_NIGHT(1),
    ONE_WEEK(7),
    ONE_MONTH(MAX_BLOCK_NIGHTS),
    OPEN_ENDED(null),
}

/** The day of the block being chosen on the calendar. */
enum class BlockDay { FROM, UNTIL }
