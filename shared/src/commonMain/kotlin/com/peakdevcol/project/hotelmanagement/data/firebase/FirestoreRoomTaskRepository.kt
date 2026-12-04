package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.RoomTaskDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.TaskEventDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toEvent
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toFirestoreMap
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toRoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAssignee
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEvent
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskStep
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTaskRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TaskProgressRepository
import dev.gitlive.firebase.firestore.Direction
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.FirestoreExceptionCode
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import dev.gitlive.firebase.firestore.Transaction
import dev.gitlive.firebase.firestore.code
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal const val TASK_EVENTS = "events"

internal class FirestoreRoomTaskRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = 3.seconds,
    private val transactionWait: Duration = 15.seconds,
) : RoomTaskRepository, TaskProgressRepository {

    private val tasks get() = firestore.value.collection(FirestorePaths.ROOM_TASKS)

    // RNF-12: finished and cancelled tasks leave the query by themselves.
    override fun observeOpenTasks(): Flow<List<RoomTask>> =
        tasks
            .where { STATE_FIELD inArray OPEN_STATES }
            .snapshots(includeMetadataChanges = true)
            .map { snapshot -> snapshot.documents.mapNotNull { it.toRoomTask() } }

    override fun observeEvents(taskId: String): Flow<List<TaskEvent>> =
        tasks.document(taskId)
            .collection(TASK_EVENTS)
            .orderBy("at", Direction.ASCENDING)
            .snapshots
            .map { events -> events.documents.mapNotNull { it.data<TaskEventDto>(ServerTimestampBehavior.ESTIMATE).toEvent(it.id) } }

    override suspend fun report(task: RoomTask): Result<Unit> =
        offlineWrite { tasks.document(task.id).set(task.toNewDto()) }

    override suspend fun apply(taskId: String, step: TaskStep): Result<Unit> = when (step) {
        is TaskStep.Take, is TaskStep.Assign -> onlineChange(taskId, step)
        else -> offlineWrite {
            val batch = firestore.value.batch()
            batch.update(tasks.document(taskId), *step.fields())
            batch.set(tasks.document(taskId).collection(TASK_EVENTS).document(step.event.id), step.event.toNewDto())
            batch.commit()
        }
    }

    // RF-TAR-03 and RF-TAR-05: taking and assigning read the task from the server in a transaction,
    // so two people never take the same one and nobody assigns a task that was just closed. They
    // cannot run without connection.
    private suspend fun onlineChange(taskId: String, step: TaskStep): Result<Unit> = try {
        withTimeoutOrNull(transactionWait) {
            firestore.value.runTransaction { changeIn(this, taskId, step) }
        } ?: Result.failure(TaskError.NoConnection)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.toTaskError())
    }

    private suspend fun changeIn(transaction: Transaction, taskId: String, step: TaskStep): Result<Unit> {
        val reference = tasks.document(taskId)
        val snapshot = transaction.get(reference)
        val task = if (snapshot.exists) snapshot.data<RoomTaskDto>(ServerTimestampBehavior.ESTIMATE).toRoomTask(taskId) else null
        val stillPossible = when (step) {
            is TaskStep.Take -> task?.state == TaskState.PENDING && task.isFree
            else -> task?.isOpen == true
        }
        if (!stillPossible) return Result.failure(TaskError.Changed)
        transaction.update(reference, *step.fields())
        transaction.set(reference.collection(TASK_EVENTS).document(step.event.id), step.event.toNewDto())
        return Result.success(Unit)
    }

    // RF-TAR-05: Firestore applies the change on the device at once and sends it when there is
    // connection. The wait is only there to hear a rejection from the rules, which happens when the
    // task changed meanwhile, for example because an administrator cancelled it.
    private suspend fun offlineWrite(write: suspend () -> Unit): Result<Unit> = try {
        withTimeoutOrNull(serverWait) { write() }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.toTaskError())
    }

    private fun TaskStep.fields(): Array<Pair<String, Any?>> {
        val signature = arrayOf(
            "updatedBy" to event.by,
            "updatedAt" to FieldValue.serverTimestamp,
            "lastEventId" to event.id,
        )
        val change: Array<Pair<String, Any?>> = when (this) {
            is TaskStep.Take -> arrayOf("assignedTo" to event.by, "takenAt" to FieldValue.serverTimestamp)
            is TaskStep.Start -> listOfNotNull(
                STATE_FIELD to TaskState.IN_PROGRESS.code(),
                ("startedAt" to FieldValue.serverTimestamp).takeIf { firstStart },
            ).toTypedArray()
            is TaskStep.Return -> arrayOf(STATE_FIELD to TaskState.PENDING.code(), "notes" to event.note)
            is TaskStep.Finish -> arrayOf(
                STATE_FIELD to TaskState.DONE.code(),
                "finishedAt" to FieldValue.serverTimestamp,
                "resolution" to resolution.toFirestoreMap(),
            )
            is TaskStep.Cancel -> arrayOf(STATE_FIELD to TaskState.CANCELLED.code(), "cancelReason" to event.note)
            is TaskStep.Assign -> assignmentFields(assignee)
        }
        return change + signature
    }

    // Decision 2A of the second PR of M14: the task is pending in its new hands, since whoever had
    // it may have left it half done. Left free, it has nobody and no time it was taken.
    private fun assignmentFields(assignee: TaskAssignee): Array<Pair<String, Any?>> {
        val (assignedTo, provider) = when (assignee) {
            is TaskAssignee.Employee -> assignee.employeeId to null
            is TaskAssignee.Provider -> null to assignee.provider.toFirestoreMap()
            TaskAssignee.Nobody -> null to null
        }
        return arrayOf(
            STATE_FIELD to TaskState.PENDING.code(),
            "assignedTo" to assignedTo,
            "provider" to provider,
            "takenAt" to if (assignee == TaskAssignee.Nobody) null else FieldValue.serverTimestamp,
        )
    }

    private fun Exception.toTaskError(): TaskError = when ((this as? FirebaseFirestoreException)?.code) {
        FirestoreExceptionCode.UNAVAILABLE, FirestoreExceptionCode.DEADLINE_EXCEEDED -> TaskError.NoConnection
        FirestoreExceptionCode.PERMISSION_DENIED, FirestoreExceptionCode.NOT_FOUND -> TaskError.Changed
        else -> TaskError.Unknown
    }

    // A task reported without connection has no server date yet: the estimate of the device keeps it in order.
    private fun DocumentSnapshot.toRoomTask(): RoomTask? =
        data<RoomTaskDto>(ServerTimestampBehavior.ESTIMATE).toRoomTask(id, isPendingToSend = metadata.hasPendingWrites)

    private companion object {
        const val STATE_FIELD = "state"
        val OPEN_STATES = listOf(TaskState.PENDING.code(), TaskState.IN_PROGRESS.code())
    }
}
