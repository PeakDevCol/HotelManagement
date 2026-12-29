package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.RoomTaskDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewManualCleaningDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toRoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.CancelledCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.HousekeepingMark
import com.peakdevcol.project.hotelmanagement.domain.model.RoomError
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.repository.HousekeepingRepository
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.QuerySnapshot
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import dev.gitlive.firebase.firestore.Source
import dev.gitlive.firebase.firestore.WriteBatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration

internal class FirestoreHousekeepingRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = INVENTORY_SERVER_WAIT,
) : HousekeepingRepository {

    private val rooms get() = firestore.value.collection(FirestorePaths.ROOMS)
    private val tasks get() = firestore.value.collection(FirestorePaths.ROOM_TASKS)

    // RNF-12: the open tasks of the hotel are a few dozen, and the board of tasks already keeps
    // them on the device, so they are read whole instead of adding an index by room.
    override suspend fun openCleanings(roomId: String): Result<List<RoomTask>> = try {
        val openTasks = tasks.where { STATE_FIELD inArray OPEN_STATES }
        val snapshot = fromServer { openTasks.get(Source.SERVER) } ?: openTasks.get(Source.CACHE)
        Result.success(convertInBackground { snapshot.toTasks().filter { it.roomId == roomId && it.kind == TaskKind.CLEANING } })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(RoomError.Unknown)
    }

    // The rules reject a room that is no longer as the employee saw it: occupied, or already marked
    // by someone else. An employee with the app open is active, so that is the reason they give.
    override suspend fun mark(mark: HousekeepingMark): Result<Unit> =
        roomWrite(serverWait, deniedAs = RoomError.Changed) {
            val batch = firestore.value.batch()
            markRoom(batch, mark)
            mark.newCleaning?.let { batch.set(tasks.document(it.id), it.toNewManualCleaningDto()) }
            mark.cancelledCleanings.forEach { cancel(batch, it) }
            batch.commit()
        }

    // The room points to the cleaning it gets, so the rules create that one only with this mark.
    private fun markRoom(batch: WriteBatch, mark: HousekeepingMark) {
        val fields = listOfNotNull(
            HOUSEKEEPING_FIELD to mark.housekeeping.code(),
            HOUSEKEEPING_CHANGED_BY_FIELD to mark.markedBy,
            HOUSEKEEPING_CHANGED_AT_FIELD to FieldValue.serverTimestamp,
            mark.newCleaning?.let { HOUSEKEEPING_TASK_FIELD to it.id },
        )
        batch.update(rooms.document(mark.roomId), *fields.toTypedArray())
    }

    private fun cancel(batch: WriteBatch, cancelled: CancelledCleaning) {
        val reference = tasks.document(cancelled.task.id)
        val event = cancelled.event
        batch.update(
            reference,
            STATE_FIELD to TaskState.CANCELLED.code(),
            CANCEL_REASON_FIELD to event.note,
            "updatedBy" to event.by,
            "updatedAt" to FieldValue.serverTimestamp,
            "lastEventId" to event.id,
        )
        batch.set(reference.collection(TASK_EVENTS).document(event.id), event.toNewDto())
    }

    // Without connection the server never answers, so the tasks come from the device.
    private suspend fun fromServer(read: suspend () -> QuerySnapshot): QuerySnapshot? = try {
        withTimeoutOrNull(serverWait) { read() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private fun QuerySnapshot.toTasks(): List<RoomTask> =
        documents.mapNotNull { it.data<RoomTaskDto>(ServerTimestampBehavior.ESTIMATE).toRoomTask(it.id) }

    private companion object {
        const val STATE_FIELD = "state"
        const val CANCEL_REASON_FIELD = "cancelReason"
        val OPEN_STATES = listOf(TaskState.PENDING.code(), TaskState.IN_PROGRESS.code())
    }
}
