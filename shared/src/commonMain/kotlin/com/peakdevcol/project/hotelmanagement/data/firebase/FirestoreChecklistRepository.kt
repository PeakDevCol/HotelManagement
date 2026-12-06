package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toDto
import com.peakdevcol.project.hotelmanagement.domain.model.ChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.model.SettingsError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskChecklistItem
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.domain.repository.ChecklistProgressRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ChecklistTemplateRepository
import dev.gitlive.firebase.firestore.BaseTimestamp
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** A point of the list of a kind of cleaning, at `ChecklistTemplates/{type}`. */
@Serializable
internal data class ChecklistItemDto(val text: String = "", val required: Boolean = false)

@Serializable
internal data class ChecklistTemplateDto(
    val items: List<ChecklistItemDto> = emptyList(),
    val updatedBy: String? = null,
    val updatedAt: BaseTimestamp? = null,
)

/** RF-LIM-04: the lists of the cleanings and the points checked in each one. Few documents, so every device listens to them. */
internal class FirestoreChecklistRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = 3.seconds,
) : ChecklistTemplateRepository, ChecklistProgressRepository {

    private val templates get() = firestore.value.collection(FirestorePaths.CHECKLIST_TEMPLATES)
    private val tasks get() = firestore.value.collection(FirestorePaths.ROOM_TASKS)

    override fun observeTemplates(): Flow<Map<TaskType, List<ChecklistItem>>> =
        templates.snapshots.map { snapshot ->
            snapshot.documents.mapNotNull { document ->
                val type = TaskType.entries.firstOrNull { it.code() == document.id } ?: return@mapNotNull null
                type to document.data<ChecklistTemplateDto>().items.map { ChecklistItem(it.text, it.required) }
            }.toMap()
        }

    // Saved on the device at once and sent when there is connection, like the other settings.
    override suspend fun save(type: TaskType, items: List<ChecklistItem>, updatedBy: String): Result<Unit> = guardedWrite(SettingsError.Network) {
        val dto = ChecklistTemplateDto(items.map { ChecklistItemDto(it.text, it.required) }, updatedBy, Timestamp.ServerTimestamp)
        templates.document(type.code()).set(dto)
    }

    // Decision 4A of the second PR of M15: each point checked, at once and also without connection.
    override suspend fun saveChecklist(taskId: String, checklist: List<TaskChecklistItem>): Result<Unit> = guardedWrite(TaskError.Unknown) {
        tasks.document(taskId).update(CHECKLIST_FIELD to checklist.map { it.toDto() })
    }

    private suspend fun guardedWrite(failure: Throwable, write: suspend () -> Unit): Result<Unit> = try {
        withTimeoutOrNull(serverWait) { write() }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(failure)
    }

    private companion object {
        const val CHECKLIST_FIELD = "checklist"
    }
}
