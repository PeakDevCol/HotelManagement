package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.RoomTaskDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toBlockDaysMap
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toBlockNightDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.TaskEventDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toEvent
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toFirestoreMap
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toRoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.BlockLift
import com.peakdevcol.project.hotelmanagement.domain.model.HousekeepingChange
import com.peakdevcol.project.hotelmanagement.domain.model.NotDoneReason
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import dev.gitlive.firebase.firestore.Timestamp
import kotlin.time.Instant
import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAssignee
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEvent
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskStep
import com.peakdevcol.project.hotelmanagement.domain.model.BlockDays
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTaskRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TaskProgressRepository
import dev.gitlive.firebase.firestore.Direction
import dev.gitlive.firebase.firestore.DocumentReference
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
    private val blocks get() = firestore.value.collection(FirestorePaths.ROOM_BLOCKS)
    private val nights get() = firestore.value.collection(FirestorePaths.ROOM_NIGHTS)
    private val photos get() = firestore.value.collection(FirestorePaths.PHOTOS)
    private val rooms get() = firestore.value.collection(FirestorePaths.ROOMS)

    // RNF-12: finished and cancelled tasks leave the query by themselves.
    override fun observeOpenTasks(): Flow<List<RoomTask>> =
        tasks
            .where { STATE_FIELD inArray OPEN_STATES }
            .snapshots(includeMetadataChanges = true)
            .mapInBackground { snapshot -> snapshot.documents.mapNotNull { it.toRoomTask() } }

    // Decision 8A of M15: only the ones of today, with the composite index of `notDoneReason` and `notDoneAt`.
    override fun observeWaitingTasks(since: Instant): Flow<List<RoomTask>> =
        tasks
            .where {
                all(
                    NOT_DONE_REASON_FIELD equalTo NotDoneReason.DO_NOT_DISTURB.code(),
                    NOT_DONE_AT_FIELD greaterThanOrEqualTo Timestamp(since.epochSeconds, since.nanosecondsOfSecond),
                )
            }
            .snapshots(includeMetadataChanges = true)
            .mapInBackground { snapshot -> snapshot.documents.mapNotNull { it.toRoomTask() } }

    override fun observeEvents(taskId: String): Flow<List<TaskEvent>> =
        tasks.document(taskId)
            .collection(TASK_EVENTS)
            .orderBy("at", Direction.ASCENDING)
            .snapshots
            .mapInBackground { events -> events.documents.mapNotNull { it.data<TaskEventDto>(ServerTimestampBehavior.ESTIMATE).toEvent(it.id) } }

    // RF-TAR-07 with decision 2A of the fourth PR of M14: the photo travels with its report, also without connection.
    override suspend fun report(task: RoomTask, photo: Photo?): Result<Unit> = offlineWrite {
        if (photo == null) {
            tasks.document(task.id).set(task.toNewDto())
        } else {
            val batch = firestore.value.batch()
            batch.set(photos.document(photo.id), photo.toNewDto())
            batch.set(tasks.document(task.id), task.toNewDto())
            batch.commit()
        }
    }

    override suspend fun apply(taskId: String, step: TaskStep): Result<Unit> = when {
        step.needsConnection -> onlineChange(taskId, step)
        else -> offlineWrite {
            val batch = firestore.value.batch()
            batch.update(tasks.document(taskId), *step.fields())
            batch.set(tasks.document(taskId).collection(TASK_EVENTS).document(step.event.id), step.event.toNewDto())
            writePhotos(step, set = { reference, photo -> batch.set(reference, photo.toNewDto()) }, update = batch::update, delete = batch::delete)
            writeRoom(taskId, step, update = batch::update)
            batch.commit()
        }
    }

    // RF-TAR-05 and decision 6A of the third PR of M14: taking, assigning and everything that holds
    // or frees nights of a room. Others may be reserving those nights, so it never waits on a device.
    private val TaskStep.needsConnection: Boolean
        get() = when (this) {
            is TaskStep.Take, is TaskStep.Assign, is TaskStep.Block, is TaskStep.ExtendBlock, is TaskStep.Unblock, is TaskStep.RequestBlock -> true
            is TaskStep.Finish -> lift != null
            is TaskStep.Cancel -> lift != null
            is TaskStep.Start, is TaskStep.Return, is TaskStep.AttachPhoto, is TaskStep.NotDone, is TaskStep.Prioritize -> false
        }

    // These read the task from the server in a transaction, so two people never take the same one
    // and nobody assigns or blocks for a task that was just closed. They cannot run without connection.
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
            is TaskStep.Block -> task?.isOpen == true && task.blockId == null
            is TaskStep.ExtendBlock -> task?.isOpen == true && task.blockId == step.block.id
            is TaskStep.Unblock -> task?.isOpen == true && task.blockId == step.lift.block.id
            is TaskStep.Finish -> task?.isOpen == true && task.blockId == step.lift?.block?.id
            is TaskStep.Cancel -> task?.isOpen == true && task.blockId == step.lift?.block?.id
            else -> task?.isOpen == true
        }
        if (!stillPossible) return Result.failure(TaskError.Changed)
        transaction.update(reference, *step.fields())
        transaction.set(reference.collection(TASK_EVENTS).document(step.event.id), step.event.toNewDto())
        writeNights(transaction, step)
        writePhotos(step, set = { reference, photo -> transaction.set(reference, photo.toNewDto()) }, update = transaction::update, delete = transaction::delete)
        writeRoom(taskId, step, update = transaction::update)
        return Result.success(Unit)
    }

    // RF-TAR-07: a new photo and the one it replaces change with their task; a task that closes
    // starts the days of its photo (decision 10A of M14), with the time of the server.
    private fun writePhotos(
        step: TaskStep,
        set: (DocumentReference, Photo) -> Unit,
        update: (DocumentReference, Array<out Pair<String, Any?>>) -> Unit,
        delete: (DocumentReference) -> Unit,
    ) {
        val closing = when (step) {
            is TaskStep.Finish -> step.photoId
            is TaskStep.Cancel -> step.photoId
            else -> null
        }
        closing?.let { update(photos.document(it), arrayOf(PHOTO_OWNER_CLOSED_AT_FIELD to FieldValue.serverTimestamp)) }
        if (step is TaskStep.AttachPhoto) {
            set(photos.document(step.photo.id), step.photo)
            step.replacedPhotoId?.let { delete(photos.document(it)) }
        }
    }

    // RF-LIM-03: a cleaning moves its room in the same write, signed with the task so the rules check
    // that the room changed with it.
    private fun writeRoom(taskId: String, step: TaskStep, update: (DocumentReference, Array<out Pair<String, Any?>>) -> Unit) {
        val change = step.housekeeping ?: return
        val fields = listOfNotNull(
            HOUSEKEEPING_FIELD to change.housekeeping.code(),
            HOUSEKEEPING_CHANGED_BY_FIELD to step.event.by,
            HOUSEKEEPING_CHANGED_AT_FIELD to FieldValue.serverTimestamp,
            HOUSEKEEPING_TASK_FIELD to taskId,
            change.deepCleanedOn?.let { DEEP_CLEANING_SINCE_FIELD to it.isoText },
            change.sheetsChangedOn?.let { SHEETS_CHANGED_ON_FIELD to it.isoText },
        )
        update(rooms.document(change.roomId), fields.toTypedArray())
    }

    private val TaskStep.housekeeping: HousekeepingChange?
        get() = when (this) {
            is TaskStep.Start -> room
            is TaskStep.Return -> room
            is TaskStep.Finish -> room
            is TaskStep.Cancel -> room
            is TaskStep.NotDone -> room
            else -> null
        }

    // RF-MAN-03: the block and its nights change in the same transaction as the task, so a night is
    // never held by a block that does not exist, nor freed while the block still holds it.
    private fun writeNights(transaction: Transaction, step: TaskStep) {
        val signature: Array<Pair<String, Any?>> = arrayOf("updatedBy" to step.event.by, "updatedAt" to FieldValue.serverTimestamp)
        when (step) {
            is TaskStep.Block -> {
                transaction.set(blocks.document(step.block.id), step.block.toNewDto())
                step.block.roomNights.forEach { night -> transaction.set(nights.document(night.id), night.toBlockNightDto()) }
                if (step.block.isOpenEnded) markOpenBlock(transaction, step.block)
            }
            is TaskStep.ExtendBlock -> {
                val extension: Array<Pair<String, Any?>> = arrayOf(BLOCK_UNTIL_FIELD to step.until.isoText)
                transaction.update(blocks.document(step.block.id), *(extension + signature))
                val addedNights = BlockDays(step.block.days.until ?: step.until, step.until)
                step.block.copy(days = addedNights).roomNights
                    .forEach { night -> transaction.set(nights.document(night.id), night.toBlockNightDto()) }
            }
            is TaskStep.Unblock -> lift(transaction, step.lift, signature)
            is TaskStep.Finish -> step.lift?.let { lift(transaction, it, signature) }
            is TaskStep.Cancel -> step.lift?.let { lift(transaction, it, signature) }
            else -> Unit
        }
    }

    // The nights already gone stay held, so the calendar keeps showing when the room was out of service.
    private fun lift(transaction: Transaction, lift: BlockLift, signature: Array<Pair<String, Any?>>) {
        val ended: Array<Pair<String, Any?>> = arrayOf(BLOCK_ACTIVE_FIELD to false, BLOCK_UNTIL_FIELD to lift.from.isoText)
        transaction.update(blocks.document(lift.block.id), *(ended + signature))
        lift.freedNights.forEach { night -> transaction.delete(nights.document(night.id)) }
        if (lift.block.isOpenEnded) {
            transaction.update(rooms.document(lift.block.roomId), BLOCKED_SINCE_FIELD to FieldValue.delete, OPEN_BLOCK_ID_FIELD to FieldValue.delete)
        }
    }

    // Item 8 of the review of 2026-12-21: a block with no end date holds no nights, so its room
    // says from which day it is blocked, and the rules refuse every night from then on.
    private fun markOpenBlock(transaction: Transaction, block: RoomBlock) {
        transaction.update(rooms.document(block.roomId), BLOCKED_SINCE_FIELD to block.days.from.isoText, OPEN_BLOCK_ID_FIELD to block.id)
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
                // Decision 4A of the fourth PR of M15: the time of the cleaning counts from here.
                ("restartedAt" to FieldValue.serverTimestamp).takeIf { retry },
                (NOT_DONE_REASON_FIELD to null).takeIf { retry },
                (NOT_DONE_AT_FIELD to null).takeIf { retry },
            ).toTypedArray()
            is TaskStep.Return -> arrayOf(STATE_FIELD to TaskState.PENDING.code(), "notes" to event.note)
            is TaskStep.Finish -> listOfNotNull<Pair<String, Any?>>(
                STATE_FIELD to TaskState.DONE.code(),
                "finishedAt" to FieldValue.serverTimestamp,
                resolution?.let { "resolution" to it.toFirestoreMap() },
            ).toTypedArray() + liftField(lift)
            is TaskStep.NotDone -> arrayOf(
                STATE_FIELD to TaskState.NOT_DONE.code(),
                NOT_DONE_REASON_FIELD to reason.code(),
                NOT_DONE_AT_FIELD to FieldValue.serverTimestamp,
            )
            is TaskStep.Prioritize -> arrayOf("priority" to TaskPriority.URGENT.code())
            is TaskStep.Cancel -> arrayOf<Pair<String, Any?>>(STATE_FIELD to TaskState.CANCELLED.code(), "cancelReason" to event.note) + liftField(lift)
            is TaskStep.Assign -> assignmentFields(assignee)
            is TaskStep.Block -> arrayOf(BLOCK_ID_FIELD to block.id, BLOCK_REQUEST_FIELD to null)
            is TaskStep.ExtendBlock -> emptyArray()
            is TaskStep.Unblock -> arrayOf(BLOCK_ID_FIELD to null)
            is TaskStep.RequestBlock -> arrayOf(BLOCK_REQUEST_FIELD to stay.toBlockDaysMap())
            is TaskStep.AttachPhoto -> arrayOf(PHOTO_ID_FIELD to photo.id)
        }
        return change + signature
    }

    private fun liftField(lift: BlockLift?): Array<Pair<String, Any?>> = if (lift != null) arrayOf(BLOCK_ID_FIELD to null) else emptyArray()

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
        const val BLOCK_ID_FIELD = "blockId"
        const val BLOCK_REQUEST_FIELD = "blockRequest"
        const val PHOTO_ID_FIELD = "photoId"
        const val NOT_DONE_REASON_FIELD = "notDoneReason"
        const val NOT_DONE_AT_FIELD = "notDoneAt"
        val OPEN_STATES = listOf(TaskState.PENDING.code(), TaskState.IN_PROGRESS.code())
    }
}
