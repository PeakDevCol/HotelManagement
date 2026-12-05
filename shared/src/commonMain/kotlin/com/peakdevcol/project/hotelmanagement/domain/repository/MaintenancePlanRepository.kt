package com.peakdevcol.project.hotelmanagement.domain.repository

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenancePlan
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import kotlinx.coroutines.flow.Flow

/** RF-MAN-06: the preventive plans at `MaintenancePlans`. Few, so the administrator listens to all of them. */
interface MaintenancePlanRepository {
    /** Every plan, active or not, and its changes. */
    fun observePlans(): Flow<List<MaintenancePlan>>

    /** The active plans, read once when "Tareas" opens. */
    suspend fun activePlans(): Result<List<MaintenancePlan>>

    /** Creates the plan, or changes it without touching the days already created. */
    suspend fun save(plan: MaintenancePlan, updatedBy: String): Result<Unit>
}

/** Decision 3A of the fifth PR of M14: the first device that opens "Tareas" creates the tasks of the plans. */
interface PreventiveTaskRepository {
    /**
     * Creates [tasks], due on [dueDate], and marks that day of [plan] as created, all at once and
     * only if no other device did it first. It needs connection. Returns how many it created.
     */
    suspend fun createDue(plan: MaintenancePlan, dueDate: CalendarDate, tasks: List<RoomTask>): Result<Int>
}
