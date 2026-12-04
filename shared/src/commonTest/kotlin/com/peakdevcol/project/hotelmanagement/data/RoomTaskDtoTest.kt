package com.peakdevcol.project.hotelmanagement.data

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.RoomTaskDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.TaskEventDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.TaskResolutionDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toEvent
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toFirestoreMap
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toRoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEvent
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEventType
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskResolution
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import dev.gitlive.firebase.firestore.Timestamp
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.SettingsDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.TaskProviderDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toSettings
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.TaskProvider
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.PhotoDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toPhoto
import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import kotlin.test.assertContentEquals
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The fields and values of section 8 of the PRD, which the rules check (M14). */
class RoomTaskDtoTest {
    @Test
    fun aReportCarriesOnlyWhatTheRulesLetItHaveWithTheServerDate() {
        val task = damageTask("t", priority = TaskPriority.URGENT, category = DamageCategory.TV_OR_INTERNET)

        val dto = task.toNewDto()

        assertEquals("r-305", dto.roomId)
        assertEquals("maintenance", dto.kind)
        assertEquals("corrective", dto.type)
        assertEquals("urgent", dto.priority)
        assertEquals("tv_internet", dto.category)
        assertEquals("pending", dto.state)
        assertEquals("ana", dto.createdBy)
        assertEquals(Timestamp.ServerTimestamp, dto.createdAt)
    }

    @Test
    fun aStoredTaskIsReadWithWhoHasItAndWhatWasDone() {
        val dto = RoomTaskDto(
            roomId = "r-305",
            kind = "maintenance",
            type = "corrective",
            priority = "high",
            category = "air_conditioning",
            description = "Gotea",
            state = "done",
            assignedTo = "carlos",
            notes = "Falta un repuesto",
            resolution = TaskResolutionDto(work = "Cambié el empaque", materials = "", cost = 35_000, minutes = 45),
            createdBy = "ana",
        )

        val task = dto.toRoomTask("t", isPendingToSend = true)!!

        assertEquals(TaskState.DONE, task.state)
        assertEquals(DamageCategory.AIR_CONDITIONING, task.category)
        assertEquals("carlos", task.assignedTo)
        assertEquals(TaskResolution(work = "Cambié el empaque", cost = 35_000, minutes = 45), task.resolution)
        assertEquals(true, task.isPendingToSend)
    }

    @Test
    fun aTaskWithACodeTheAppDoesNotKnowIsLeftOut() {
        val known = RoomTaskDto(roomId = "r", kind = "maintenance", type = "corrective", priority = "normal", state = "pending")

        assertEquals("t", known.toRoomTask("t")?.id)
        assertNull(known.copy(type = "departure").toRoomTask("t"))
        assertNull(known.copy(state = "not_done").toRoomTask("t"))
        assertNull(known.copy(priority = "critical").toRoomTask("t"))
    }

    @Test
    fun theResolutionLeavesTheCostOutWhenThereWasNone() {
        assertEquals(
            mapOf("work" to "Ajusté la puerta", "materials" to "", "minutes" to 10),
            TaskResolution(work = "Ajusté la puerta", minutes = 10).toFirestoreMap(),
        )
        assertEquals(20_000L, TaskResolution(work = "Cambié la chapa", cost = 20_000, minutes = 30).toFirestoreMap()["cost"])
    }

    @Test
    fun anEventIsSignedWithTheServerDateAndKeepsItsNote() {
        val dto = TaskEvent(id = "e", type = TaskEventType.RETURNED, by = "carlos", note = "Falta un repuesto").toNewDto()

        assertEquals(TaskEventDto(type = "returned", by = "carlos", at = Timestamp.ServerTimestamp, note = "Falta un repuesto"), dto)
        assertEquals(TaskEventType.RETURNED, dto.copy(at = null).toEvent("e")?.type)
        assertNull(dto.copy(type = "inspected").toEvent("e"))
    }

    @Test
    fun theCodesAreTheOnesOfTheRules() {
        assertEquals(listOf("urgent", "high", "normal", "low"), TaskPriority.entries.map { it.code() })
        assertEquals(listOf("pending", "in_progress", "done", "cancelled"), TaskState.entries.map { it.code() })
        assertEquals(
            listOf("electricity", "plumbing", "air_conditioning", "tv_internet", "locksmith", "furniture", "other"),
            DamageCategory.entries.map { it.code() },
        )
        assertEquals(
            listOf("taken", "started", "returned", "finished", "cancelled", "assigned", "blocked", "block_extended", "unblocked", "block_requested", "photo_added"),
            TaskEventType.entries.map { it.code() },
        )
    }

    @Test
    fun aTaskWithAProviderIsReadWithItsNameAndPhone() {
        val dto = RoomTaskDto(
            roomId = "r",
            kind = "maintenance",
            type = "corrective",
            priority = "urgent",
            state = "pending",
            provider = TaskProviderDto(name = "Refrigeración Andina", phone = "3001234567"),
        )

        assertEquals(TaskProvider("Refrigeración Andina", "3001234567"), dto.toRoomTask("t")?.provider)
        assertEquals(mapOf("name" to "Refrigeración Andina", "phone" to "3001234567"), TaskProvider("Refrigeración Andina", "3001234567").toFirestoreMap())
    }

    @Test
    fun anAssignmentSaysWhoGotTheTask() {
        val dto = TaskEvent(id = "e", type = TaskEventType.ASSIGNED, by = "rita", assignedTo = "mario").toNewDto()

        assertEquals("assigned", dto.type)
        assertEquals("mario", dto.assignedTo)
        assertNull(dto.providerName)
        assertEquals("mario", dto.toEvent("e")?.assignedTo)
    }

    @Test
    fun theTimesToStartAMaintenanceGoWithTheSettings() {
        val settings = HotelSettings(maintenanceUrgentHours = 2, maintenanceNormalDays = 5)

        val dto = settings.toDto(updatedBy = "admin")

        assertEquals(2 to 5, dto.maintenanceUrgentHours to dto.maintenanceNormalDays)
        assertEquals(HotelSettings.DEFAULT_MAINTENANCE_URGENT_HOURS, SettingsDto().toSettings().maintenanceUrgentHours)
        assertEquals(HotelSettings.DEFAULT_MAINTENANCE_NORMAL_DAYS, SettingsDto().toSettings().maintenanceNormalDays)
    }

    @Test
    fun aPhotoIsStoredInBase64WithItsSizeAndOwner() {
        val photo = Photo("p", "t", byteArrayOf(-1, -40, 0, 1, 2), "ana")

        val dto = photo.toNewDto()

        assertEquals("task", dto.ownerType)
        assertEquals(5, dto.sizeBytes)
        assertEquals(Timestamp.ServerTimestamp, dto.createdAt)
        val read = PhotoDto(data = dto.data, sizeBytes = dto.sizeBytes, ownerType = dto.ownerType, ownerId = dto.ownerId, createdBy = dto.createdBy).toPhoto("p")
        assertContentEquals(photo.jpeg, read?.jpeg)
        assertNull(PhotoDto(data = "%%%").toPhoto("p"))
    }

    @Test
    fun aReportWithAPhotoPointsToIt() {
        assertEquals("p", damageTask("t").copy(photoId = "p").toNewDto().photoId)
        assertNull(damageTask("t").toNewDto().photoId)
    }
}
