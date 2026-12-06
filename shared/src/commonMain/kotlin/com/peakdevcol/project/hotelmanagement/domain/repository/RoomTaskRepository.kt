package com.peakdevcol.project.hotelmanagement.domain.repository

import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEvent
import com.peakdevcol.project.hotelmanagement.domain.model.TaskStep
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/** The tasks of the rooms at `RoomTasks` (section 6.11). */
interface RoomTaskRepository {
    /** RNF-12: only the open tasks, pending or in progress, and their changes. */
    fun observeOpenTasks(): Flow<List<RoomTask>>

    /** Decision 8A of M15: the cleanings left for "no molestar" since [since], to show them again. */
    fun observeWaitingTasks(since: Instant): Flow<List<RoomTask>>

    /** The history of one task, from the oldest change. */
    fun observeEvents(taskId: String): Flow<List<TaskEvent>>

    /** RF-MAN-01 and RF-TAR-05: saved on the device at once, with its [photo] if any, and sent when there is connection. */
    suspend fun report(task: RoomTask, photo: Photo? = null): Result<Unit>
}

/** The changes of section 6.11, each with its event in the history (RNF-11). */
interface TaskProgressRepository {
    /**
     * Applies [step] to the task [taskId]. Taking needs connection and fails with
     * `TaskError.Changed` if someone took it first (RF-TAR-03); the other steps are saved on the
     * device and sent when there is connection (RF-TAR-05).
     */
    suspend fun apply(taskId: String, step: TaskStep): Result<Unit>
}
