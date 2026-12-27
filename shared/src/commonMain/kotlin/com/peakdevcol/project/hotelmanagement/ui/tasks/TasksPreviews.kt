package com.peakdevcol.project.hotelmanagement.ui.tasks

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.NotDoneReason
import com.peakdevcol.project.hotelmanagement.domain.model.TaskBoard
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEvent
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEventType
import com.peakdevcol.project.hotelmanagement.domain.model.TaskHistory
import com.peakdevcol.project.hotelmanagement.domain.model.TaskHistoryEntry
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.toEmployee
import com.peakdevcol.project.hotelmanagement.domain.usecase.AssigneeOption
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewTasks
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.SheetPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.previewNow
import com.peakdevcol.project.hotelmanagement.ui.preview.previewPhoto
import com.peakdevcol.project.hotelmanagement.ui.preview.previewToday
import kotlin.time.Duration.Companion.minutes

@PhonePreviews
@Composable
private fun TasksPreview() = ScreenPreview {
    TasksContent(state = tasksState, onIntent = {})
}

@WidePreviews
@Composable
private fun TasksWithDetailPreview() = ScreenPreview {
    TasksContent(state = tasksState.copy(openTaskId = PreviewTasks.urgent.task.id, assignees = assignees, detailBeside = true), onIntent = {})
}

@PhonePreviews
@Composable
private fun TasksEmptyPreview() = ScreenPreview {
    TasksContent(state = TasksState(isLoading = false, board = TaskBoard(user = PreviewPeople.technician)), onIntent = {})
}

@ComponentPreviews
@Composable
private fun DamageDetailPreview() = SheetPreview {
    val listing = PreviewTasks.inProgress.let { it.copy(task = it.task.copy(photoId = "photo")) }
    TaskDetailFields(
        listing = listing,
        state = stateOf(PreviewPeople.technician, listing).copy(photo = PhotoLoad.Loaded("photo", previewPhoto), history = taskHistory),
        onIntent = {},
    )
}

@ComponentPreviews
@Composable
private fun CleaningDetailPreview() = SheetPreview {
    TaskDetailFields(listing = PreviewTasks.cleaning, state = stateOf(PreviewPeople.housekeeper, PreviewTasks.cleaning), onIntent = {})
}

@ComponentPreviews
@Composable
private fun AssignTaskPreview() = SheetPreview {
    TaskFormPreview(TaskForm.Assign("air"))
}

@ComponentPreviews
@Composable
private fun AssignToProviderPreview() = SheetPreview {
    TaskFormPreview(TaskForm.Provider("air", name = "Refrigeración Andina", phone = "3000000000"))
}

@ComponentPreviews
@Composable
private fun FinishTaskPreview() = SheetPreview {
    TaskFormPreview(TaskForm.Finish("tv", work = "Se cambió el cable de corriente", costDigits = "25000", minutesText = "30"))
}

@ComponentPreviews
@Composable
private fun ReturnTaskPreview() = SheetPreview {
    TaskFormPreview(TaskForm.Return("tv"))
}

@ComponentPreviews
@Composable
private fun CancelTaskPreview() = SheetPreview {
    TaskFormPreview(TaskForm.Cancel("air", reason = "Reporte repetido"))
}

@ComponentPreviews
@Composable
private fun BlockRoomPreview() = SheetPreview {
    TaskFormPreview(TaskForm.Block("tv", previewToday, previewToday.plusDays(3)))
}

@ComponentPreviews
@Composable
private fun CleaningNotDonePreview() = SheetPreview {
    TaskFormPreview(TaskForm.NotDone("departure", reason = NotDoneReason.DO_NOT_DISTURB))
}

@Composable
private fun TaskFormPreview(form: TaskForm) = TaskFormFields(form = form, state = tasksState.copy(form = form, assignees = assignees), onIntent = {})

private val tasksState = stateOf(PreviewPeople.admin, *PreviewTasks.listings.toTypedArray())

private val assignees = listOf(
    AssigneeOption(PreviewPeople.technician.toEmployee(), onShift = true),
    AssigneeOption(PreviewPeople.housekeeper.toEmployee(), onShift = false),
)

private val taskHistory = TaskHistory(
    entries = listOf(
        TaskHistoryEntry(TaskEvent("taken", TaskEventType.TAKEN, PreviewPeople.technician.id, at = previewNow - 40.minutes), PreviewPeople.technician.fullName),
        TaskHistoryEntry(TaskEvent("started", TaskEventType.STARTED, PreviewPeople.technician.id, at = previewNow - 30.minutes), PreviewPeople.technician.fullName),
    ),
)

private fun stateOf(user: User, vararg listings: TaskListing) =
    TasksState(isLoading = false, board = TaskBoard(user = user, tasks = listings.toList()), openTaskId = listings.singleOrNull()?.task?.id, now = previewNow)
