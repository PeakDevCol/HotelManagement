package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewDailyCleaningDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewTouchUpDto
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.DailyCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.repository.CleaningDayRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TouchUpRepository
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.FirestoreExceptionCode
import dev.gitlive.firebase.firestore.Source
import dev.gitlive.firebase.firestore.BaseTimestamp
import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable
import dev.gitlive.firebase.firestore.code
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The mark of a day whose cleanings were created, at `CleaningDays/{date}`. */
@Serializable
internal data class CleaningDayDto(val createdBy: String, val createdAt: BaseTimestamp)

/**
 * RF-LIM-01: the cleanings the app creates by itself. The day is marked at `CleaningDays/{date}` in
 * the same transaction as its tasks, so two devices that open "Tareas" at once never create them twice.
 */
internal class FirestoreCleaningRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = 3.seconds,
    private val transactionWait: Duration = 15.seconds,
) : CleaningDayRepository, TouchUpRepository {

    private val days get() = firestore.value.collection(FirestorePaths.CLEANING_DAYS)
    private val tasks get() = firestore.value.collection(FirestorePaths.ROOM_TASKS)
    private val rooms get() = firestore.value.collection(FirestorePaths.ROOMS)

    // From the server: a mark only on this device would hide the day from the others.
    override suspend fun isCreated(date: CalendarDate): Result<Boolean> = guardedCleaning {
        withTimeoutOrNull(transactionWait) { days.document(date.isoText).get(Source.SERVER) }
            ?.let { Result.success(it.exists) }
            ?: Result.failure(TaskError.NoConnection)
    }

    override suspend fun create(day: DailyCleaning): Result<Int> = guardedCleaning {
        withTimeoutOrNull(transactionWait) {
            firestore.value.runTransaction {
                val mark = days.document(day.date.isoText)
                if (get(mark).exists) return@runTransaction Result.success(0)
                day.tasks.forEach { task -> set(tasks.document(task.id), task.toNewDailyCleaningDto()) }
                day.startingToCount.forEach { start ->
                    val fields = listOfNotNull(
                        (DEEP_CLEANING_SINCE_FIELD to day.date.isoText).takeIf { start.deepCleaning },
                        (SHEETS_CHANGED_ON_FIELD to day.date.isoText).takeIf { start.sheets },
                    )
                    update(rooms.document(start.roomId), *fields.toTypedArray())
                }
                set(mark, CleaningDayDto(createdBy = day.createdBy, createdAt = Timestamp.ServerTimestamp))
                Result.success(day.tasks.size)
            }
        } ?: Result.failure(TaskError.NoConnection)
    }

    // RF-TAR-05: saved on the device at once and sent when there is connection.
    override suspend fun createTouchUp(task: RoomTask): Result<Unit> = guardedCleaning {
        withTimeoutOrNull(serverWait) {
            val batch = firestore.value.batch()
            batch.set(tasks.document(task.id), task.toNewTouchUpDto())
            batch.update(
                rooms.document(task.roomId),
                HOUSEKEEPING_FIELD to Housekeeping.DIRTY.code(),
                HOUSEKEEPING_CHANGED_BY_FIELD to task.createdBy,
                HOUSEKEEPING_CHANGED_AT_FIELD to FieldValue.serverTimestamp,
                HOUSEKEEPING_TASK_FIELD to task.id,
            )
            batch.commit()
        }
        Result.success(Unit)
    }

    private inline fun <T> guardedCleaning(block: () -> Result<T>): Result<T> = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(if ((e as? FirebaseFirestoreException)?.code == FirestoreExceptionCode.UNAVAILABLE) TaskError.NoConnection else TaskError.Unknown)
    }
}
