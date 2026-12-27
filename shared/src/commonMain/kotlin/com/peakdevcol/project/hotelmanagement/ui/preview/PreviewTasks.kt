package com.peakdevcol.project.hotelmanagement.ui.preview

import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.ui.attendancereview.description
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** Made-up damages and cleanings, in the states a list of tasks mixes. */
internal object PreviewTasks {
    val urgent = TaskListing(
        damage("air", 304, DamageCategory.AIR_CONDITIONING, TaskPriority.URGENT, "El aire acondicionado gotea sobre la cama"),
        roomNumber = 304,
        assignedToName = null,
        reportedByName = PreviewPeople.housekeeper.fullName,
    )
    val inProgress = TaskListing(
        damage("tv", 201, DamageCategory.TV_OR_INTERNET, TaskPriority.HIGH, "El televisor no enciende")
            .copy(state = TaskState.IN_PROGRESS, assignedTo = PreviewPeople.technician.id, startedAt = previewNow - 30.minutes),
        roomNumber = 201,
        assignedToName = PreviewPeople.technician.fullName,
        reportedByName = PreviewPeople.receptionist.fullName,
    )
    val cleaning = TaskListing(
        cleaning("departure", 203, TaskType.DEPARTURE).copy(
            state = TaskState.IN_PROGRESS,
            assignedTo = PreviewPeople.housekeeper.id,
            startedAt = previewNow - 15.minutes,
            checklist = listOf(
                TaskChecklistItem("Cambiar sábanas y toallas", required = true, done = true),
                TaskChecklistItem("Limpiar el baño", required = true),
                TaskChecklistItem("Reponer amenities", required = false),
            ),
        ),
        roomNumber = 203,
        assignedToName = PreviewPeople.housekeeper.fullName,
    )
    val listings = listOf(urgent, inProgress, cleaning, TaskListing(cleaning("stayover", 301, TaskType.STAYOVER), roomNumber = 301, assignedToName = null))

    fun damage(id: String, room: Int, category: DamageCategory, priority: TaskPriority, description: String) = RoomTask(
        id = id,
        roomId = "r-$room",
        type = TaskType.CORRECTIVE,
        priority = priority,
        category = category,
        description = description,
        state = TaskState.PENDING,
        createdBy = PreviewPeople.housekeeper.id,
        createdAt = previewNow - 1.hours,
    )

    private fun cleaning(id: String, room: Int, type: TaskType) = RoomTask(
        id = id,
        roomId = "r-$room",
        type = type,
        priority = TaskPriority.NORMAL,
        category = null,
        description = "",
        state = TaskState.PENDING,
        createdBy = PreviewPeople.receptionist.id,
        createdAt = previewNow - 2.hours,
        dueDate = previewToday,
    )
}
