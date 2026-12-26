package com.peakdevcol.project.hotelmanagement.fakes

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenancePlan
import com.peakdevcol.project.hotelmanagement.domain.model.PlanScope
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.repository.MaintenancePlanRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.PreventiveTaskRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomHistoryRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TaskReportRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlin.time.Instant

fun plan(
    id: String,
    title: String = "Limpiar los filtros del aire",
    scope: PlanScope = PlanScope.AllRooms,
    everyDays: Int = 30,
    startDate: CalendarDate = CalendarDate(2026, 11, 2),
    active: Boolean = true,
    createdThrough: CalendarDate? = null,
) = MaintenancePlan(id = id, title = title, scope = scope, everyDays = everyDays, startDate = startDate, active = active, createdThrough = createdThrough)

/**
 * The plans and, like the transaction of Firestore, the creation of their tasks: it creates nothing
 * when another device already marked the day. The tasks go to [tasks], where the board reads them.
 */
class FakeMaintenancePlanRepository(
    vararg plans: MaintenancePlan,
    private val tasks: FakeRoomTaskRepository? = null,
) : MaintenancePlanRepository, PreventiveTaskRepository {
    val plans = MutableStateFlow(plans.toList())
    var readFailure: Throwable? = null
    var createFailure: Throwable? = null
    val created = mutableListOf<RoomTask>()

    override fun observePlans(): Flow<List<MaintenancePlan>> = readFailure?.let { error -> flow { throw error } } ?: plans

    override suspend fun activePlans(): Result<List<MaintenancePlan>> {
        readFailure?.let { return Result.failure(it) }
        return Result.success(plans.value.filter { it.active })
    }

    override suspend fun save(plan: MaintenancePlan, updatedBy: String): Result<Unit> {
        plans.value = plans.value.filterNot { it.id == plan.id } + plan.copy(updatedBy = updatedBy)
        return Result.success(Unit)
    }

    override suspend fun createDue(plan: MaintenancePlan, dueDate: CalendarDate, tasks: List<RoomTask>): Result<Int> {
        createFailure?.let { return Result.failure(it) }
        val saved = plans.value.firstOrNull { it.id == plan.id } ?: return Result.success(0)
        if (saved.createdThrough?.let { it >= dueDate } == true) return Result.success(0)
        created += tasks
        this.tasks?.let { repository -> repository.tasks.value += tasks.map { it.copy(createdAt = CREATED_AT) } }
        plans.value = plans.value.map { if (it.id == plan.id) it.copy(createdThrough = dueDate) else it }
        return Result.success(tasks.size)
    }

    private companion object {
        val CREATED_AT: Instant = Instant.parse("2026-12-02T14:00:00Z")
    }
}

/** The tasks the administrators read once: the history of a room, from the newest, and the ranges of the reports. */
class FakeTaskQueryRepository(vararg tasks: RoomTask) : RoomHistoryRepository, TaskReportRepository {
    val tasks = MutableStateFlow(tasks.toList())
    var readFailure: Throwable? = null
    val historyReads = mutableListOf<Pair<String, String?>>()
    /** How many times the tasks of a period were read, as a report does. */
    var reportReads = 0

    override suspend fun tasksOfRoom(roomId: String, after: RoomTask?, limit: Int): Result<List<RoomTask>> {
        readFailure?.let { return Result.failure(it) }
        historyReads += roomId to after?.id
        val newestFirst = tasks.value
            .filter { it.roomId == roomId }
            .sortedWith(compareByDescending<RoomTask> { it.createdAt }.thenByDescending { it.id })
        val start = after?.let { last -> newestFirst.indexOfFirst { it.id == last.id } + 1 } ?: 0
        return Result.success(newestFirst.drop(start).take(limit))
    }

    override suspend fun tasksCreatedBetween(kind: TaskKind, from: Instant, until: Instant): Result<List<RoomTask>> {
        readFailure?.let { return Result.failure(it) }
        reportReads++
        return Result.success(tasks.value.filter { task -> task.kind == kind && task.createdAt?.let { it >= from && it < until } == true })
    }

    override suspend fun tasksFinishedBetween(kind: TaskKind, from: Instant, until: Instant): Result<List<RoomTask>> {
        readFailure?.let { return Result.failure(it) }
        return Result.success(tasks.value.filter { task -> task.kind == kind && task.finishedAt?.let { it >= from && it < until } == true })
    }
}
