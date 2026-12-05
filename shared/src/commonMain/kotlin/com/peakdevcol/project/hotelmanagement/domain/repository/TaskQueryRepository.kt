package com.peakdevcol.project.hotelmanagement.domain.repository

import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import kotlin.time.Instant

/** RF-TAR-08: every task of a room, open or closed. Only the administrators see it (P37). */
interface RoomHistoryRepository {
    /** Up to [limit] tasks of [roomId] from the newest, older than [after] when given, read from the server. */
    suspend fun tasksOfRoom(roomId: String, after: RoomTask?, limit: Int): Result<List<RoomTask>>
}

/** RF-TAR-09: the tasks of a month for the reports, read from the server only for the range chosen (RNF-12). */
interface TaskReportRepository {
    suspend fun tasksCreatedBetween(kind: TaskKind, from: Instant, until: Instant): Result<List<RoomTask>>

    suspend fun tasksFinishedBetween(kind: TaskKind, from: Instant, until: Instant): Result<List<RoomTask>>
}
