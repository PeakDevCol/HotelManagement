package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_PLAN_TITLE_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenancePlan
import com.peakdevcol.project.hotelmanagement.domain.model.PLAN_EVERY_DAYS_RANGE
import com.peakdevcol.project.hotelmanagement.domain.model.PlanBoard
import com.peakdevcol.project.hotelmanagement.domain.model.PlanError
import com.peakdevcol.project.hotelmanagement.domain.model.PlanScope
import com.peakdevcol.project.hotelmanagement.domain.model.FREE_DAYS_AHEAD
import com.peakdevcol.project.hotelmanagement.domain.model.freeDays
import com.peakdevcol.project.hotelmanagement.domain.model.newId
import com.peakdevcol.project.hotelmanagement.domain.model.operationalDateOf
import com.peakdevcol.project.hotelmanagement.domain.model.pendingDueDate
import com.peakdevcol.project.hotelmanagement.domain.model.tasksDueOn
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.MaintenancePlanRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.PreventiveTaskRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomNightRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTaskRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTypeRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

/** RF-MAN-06: the plans, the active rooms and their types, and the operational day of today. */
class ObserveMaintenancePlansUseCase(
    private val planRepository: MaintenancePlanRepository,
    private val roomRepository: RoomRepository,
    private val roomTypeRepository: RoomTypeRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock = Clock.System,
) {
    operator fun invoke(): Flow<PlanBoard> = combine(
        planRepository.observePlans(),
        roomRepository.observeRooms(),
        roomTypeRepository.observeRoomTypes(),
        settingsRepository.observeSettings(),
    ) { plans, rooms, roomTypes, settings ->
        PlanBoard(
            plans = plans.sortedWith(compareByDescending<MaintenancePlan> { it.active }.thenBy { it.title.lowercase() }),
            rooms = rooms.filter { it.active }.sortedBy { it.number },
            roomTypes = roomTypes.filter { it.active }.sortedBy { it.name.lowercase() },
            today = operationalDateOf(clock.now(), settings.operationalDayStartMinutes),
        )
    }
}

/** What the administrator writes of a plan. A null [id] creates it. */
data class PlanDraft(
    val id: String?,
    val title: String,
    val scope: PlanScope,
    val everyDays: Int?,
    val startDate: CalendarDate?,
    val active: Boolean = true,
)

/**
 * RF-MAN-06: an administrator creates or changes a plan. It starts today or later, so no task is
 * created for a day that already passed; a plan already saved keeps its start.
 */
class SaveMaintenancePlanUseCase(
    private val authRepository: AuthRepository,
    private val planRepository: MaintenancePlanRepository,
    private val hotelToday: HotelToday,
) {
    suspend operator fun invoke(draft: PlanDraft): Result<MaintenancePlan> {
        val userId = authRepository.currentUserId() ?: return Result.failure(PlanError.NoSession)
        val title = draft.title.trim().take(MAX_PLAN_TITLE_LENGTH)
        if (title.isEmpty()) return Result.failure(PlanError.BlankTitle)
        val everyDays = draft.everyDays?.takeIf { it in PLAN_EVERY_DAYS_RANGE } ?: return Result.failure(PlanError.InvalidEveryDays)
        if (!draft.scope.hasRooms()) return Result.failure(PlanError.NoRooms)
        val saved = draft.id?.let { id -> planRepository.observePlans().first().firstOrNull { it.id == id } }
        val start = draft.startDate ?: return Result.failure(PlanError.InvalidStart)
        if (start != saved?.startDate && start < hotelToday.date()) return Result.failure(PlanError.InvalidStart)
        val plan = MaintenancePlan(
            id = saved?.id ?: newId(),
            title = title,
            scope = draft.scope,
            everyDays = everyDays,
            startDate = start,
            active = draft.active,
            createdThrough = saved?.createdThrough,
        )
        return planRepository.save(plan, updatedBy = userId).map { plan }
    }

    private fun PlanScope.hasRooms(): Boolean = when (this) {
        PlanScope.AllRooms -> true
        is PlanScope.OfType -> roomTypeId.isNotBlank()
        is PlanScope.SomeRooms -> roomIds.isNotEmpty()
    }
}

/**
 * RF-MAN-06 with decisions 2A and 3A of the fifth PR of M14: on the day a plan is due, the first
 * device that opens "Tareas" creates its tasks (section 7). Without connection it waits for the
 * next time. Returns how many it created.
 */
class CreateDuePreventiveTasksUseCase(
    private val authRepository: AuthRepository,
    private val planRepository: MaintenancePlanRepository,
    private val preventiveTaskRepository: PreventiveTaskRepository,
    private val roomRepository: RoomRepository,
    private val roomTaskRepository: RoomTaskRepository,
    private val hotelToday: HotelToday,
) {
    suspend operator fun invoke(): Result<Int> {
        val userId = authRepository.currentUserId() ?: return Result.failure(PlanError.NoSession)
        val today = hotelToday.date()
        val due = planRepository.activePlans().getOrElse { return Result.failure(it) }
            .mapNotNull { plan -> plan.pendingDueDate(today)?.let { plan to it } }
        if (due.isEmpty()) return Result.success(0)
        val rooms = roomRepository.observeRooms().first()
        val openTasks = roomTaskRepository.observeOpenTasks().first()
        var created = 0
        for ((plan, dueDate) in due) {
            val tasks = plan.tasksDueOn(dueDate, rooms, openTasks, createdBy = userId)
            created += preventiveTaskRepository.createDue(plan, dueDate, tasks).getOrElse { return Result.failure(it) }
        }
        return Result.success(created)
    }
}

/** Decision 3A of the fifth PR of M14: the days of the next two weeks when the room of a preventive task is free. */
class LoadFreeDaysUseCase(
    private val roomNightRepository: RoomNightRepository,
    private val hotelToday: HotelToday,
) {
    suspend operator fun invoke(roomId: String): Result<List<CalendarDate>> {
        val today = hotelToday.date()
        return roomNightRepository.nightsOfRoomBetween(roomId, today, today.plusDays(FREE_DAYS_AHEAD.toLong())).map { freeDays(today, it) }
    }
}
