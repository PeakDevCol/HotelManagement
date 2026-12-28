package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.MaintenancePlanDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewPreventiveDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toPlan
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toSavedDto
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenancePlan
import com.peakdevcol.project.hotelmanagement.domain.model.PlanError
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.repository.MaintenancePlanRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.PreventiveTaskRepository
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

internal const val PLAN_ACTIVE_FIELD = "active"
internal const val PLAN_CREATED_THROUGH_FIELD = "createdThrough"

internal class FirestoreMaintenancePlanRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = 3.seconds,
    private val transactionWait: Duration = 15.seconds,
) : MaintenancePlanRepository, PreventiveTaskRepository {

    private val plans get() = firestore.value.collection(FirestorePaths.MAINTENANCE_PLANS)
    private val tasks get() = firestore.value.collection(FirestorePaths.ROOM_TASKS)

    override fun observePlans(): Flow<List<MaintenancePlan>> =
        plans.snapshots.mapInBackground { snapshot -> snapshot.documents.mapNotNull { it.data<MaintenancePlanDto>(ServerTimestampBehavior.ESTIMATE).toPlan(it.id) } }

    override suspend fun activePlans(): Result<List<MaintenancePlan>> = try {
        withTimeoutOrNull(transactionWait) { plans.where { PLAN_ACTIVE_FIELD equalTo true }.get() }
            ?.let { snapshot -> Result.success(convertInBackground { snapshot.documents.mapNotNull { it.data<MaintenancePlanDto>().toPlan(it.id) } }) }
            ?: Result.failure(TaskError.NoConnection)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(TaskError.Unknown)
    }

    // Merged, so a change never erases the last day whose tasks were already created. Like the
    // other settings, it is saved on the device and sent when there is connection.
    override suspend fun save(plan: MaintenancePlan, updatedBy: String): Result<Unit> = try {
        withTimeoutOrNull(serverWait) { plans.document(plan.id).set(plan.toSavedDto(updatedBy), merge = true) }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(PlanError.Unknown)
    }

    // A transaction, so two devices that open "Tareas" at once never create the tasks twice: the
    // second one finds the day already marked and creates nothing.
    override suspend fun createDue(plan: MaintenancePlan, dueDate: CalendarDate, tasks: List<RoomTask>): Result<Int> = try {
        withTimeoutOrNull(transactionWait) {
            firestore.value.runTransaction { createIn(this, plan, dueDate, tasks) }
        }?.let { Result.success(it) } ?: Result.failure(TaskError.NoConnection)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(if ((e as? FirebaseFirestoreException)?.code == FirestoreExceptionCode.UNAVAILABLE) TaskError.NoConnection else TaskError.Unknown)
    }

    private suspend fun createIn(transaction: Transaction, plan: MaintenancePlan, dueDate: CalendarDate, newTasks: List<RoomTask>): Int {
        val reference = plans.document(plan.id)
        val snapshot = transaction.get(reference)
        val saved = if (snapshot.exists) snapshot.data<MaintenancePlanDto>(ServerTimestampBehavior.ESTIMATE).toPlan(snapshot.id) else null
        // A plan changed meanwhile is left for the next time, with its new days.
        if (saved == null || saved.withoutSignature() != plan.withoutSignature()) return 0
        newTasks.forEach { task -> transaction.set(tasks.document(task.id), task.toNewPreventiveDto()) }
        transaction.update(reference, PLAN_CREATED_THROUGH_FIELD to dueDate.isoText)
        return newTasks.size
    }

    private fun MaintenancePlan.withoutSignature() = copy(updatedBy = null, updatedAt = null)
}
