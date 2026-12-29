package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.RoomTaskDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toRoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomHistoryRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TaskReportRepository
import dev.gitlive.firebase.firestore.Direction
import dev.gitlive.firebase.firestore.FieldPath
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.Query
import dev.gitlive.firebase.firestore.QuerySnapshot
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import dev.gitlive.firebase.firestore.Source
import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * RF-TAR-08 and RF-TAR-09: the tasks the administrators read once, closed ones included. Each query
 * has its composite index in `firestore.indexes.json`.
 */
internal class FirestoreTaskQueryRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = 15.seconds,
) : RoomHistoryRepository, TaskReportRepository {

    private val tasks get() = firestore.value.collection(FirestorePaths.ROOM_TASKS)

    // By the id too, so two tasks of the same moment never hide each other between pages.
    override suspend fun tasksOfRoom(roomId: String, after: RoomTask?, limit: Int): Result<List<RoomTask>> {
        val newestFirst = tasks
            .where { ROOM_ID_FIELD equalTo roomId }
            .orderBy(CREATED_AT_FIELD, Direction.DESCENDING)
            .orderBy(FieldPath.documentId, Direction.DESCENDING)
        val createdAt = after?.createdAt
        val page = if (after != null && createdAt != null) newestFirst.startAfter(createdAt.toTimestamp(), after.id) else newestFirst
        return read(page.limit(limit))
    }

    override suspend fun tasksCreatedBetween(kind: TaskKind, from: Instant, until: Instant): Result<List<RoomTask>> =
        read(between(kind, CREATED_AT_FIELD, from, until))

    override suspend fun tasksFinishedBetween(kind: TaskKind, from: Instant, until: Instant): Result<List<RoomTask>> =
        read(between(kind, FINISHED_AT_FIELD, from, until))

    private fun between(kind: TaskKind, field: String, from: Instant, until: Instant): Query =
        tasks.where {
            all(
                KIND_FIELD equalTo kind.code(),
                field greaterThanOrEqualTo from.toTimestamp(),
                field lessThan until.toTimestamp(),
            )
        }

    private suspend fun read(query: Query): Result<List<RoomTask>> = try {
        withTimeoutOrNull(serverWait) { query.get(Source.SERVER) }
            ?.let { snapshot -> Result.success(convertInBackground { snapshot.toTasks() }) }
            ?: Result.failure(TaskError.NoConnection)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(TaskError.Unknown)
    }

    private fun QuerySnapshot.toTasks(): List<RoomTask> =
        documents.mapNotNull { it.data<RoomTaskDto>(ServerTimestampBehavior.ESTIMATE).toRoomTask(it.id) }

    private fun Instant.toTimestamp() = Timestamp(epochSeconds, nanosecondsOfSecond)

    private companion object {
        const val ROOM_ID_FIELD = "roomId"
        const val KIND_FIELD = "kind"
        const val CREATED_AT_FIELD = "createdAt"
        const val FINISHED_AT_FIELD = "finishedAt"
    }
}
