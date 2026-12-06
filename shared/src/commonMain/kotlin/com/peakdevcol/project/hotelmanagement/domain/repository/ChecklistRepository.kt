package com.peakdevcol.project.hotelmanagement.domain.repository

import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.model.TaskChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import kotlinx.coroutines.flow.Flow

/** RF-LIM-04: the lists an administrator saved, at `ChecklistTemplates/{type}`. A kind without one uses the basic list. */
interface ChecklistTemplateRepository {
    fun observeTemplates(): Flow<Map<TaskType, List<ChecklistItem>>>

    suspend fun save(type: TaskType, items: List<ChecklistItem>, updatedBy: String): Result<Unit>
}

/** Decision 4A of the second PR of M15: each point checked is saved at once, also without connection. */
interface ChecklistProgressRepository {
    suspend fun saveChecklist(taskId: String, checklist: List<TaskChecklistItem>): Result<Unit>
}
