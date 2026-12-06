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
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.MaintenancePlanDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewPreventiveDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toPlan
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toSavedDto
import com.peakdevcol.project.hotelmanagement.domain.model.PlanScope
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.TaskType
import com.peakdevcol.project.hotelmanagement.fakes.plan
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.NotDoneReason
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewDailyCleaningDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewDepartureDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewTouchUpDto
import com.peakdevcol.project.hotelmanagement.fakes.cleaning
import com.peakdevcol.project.hotelmanagement.domain.model.TaskChecklistItem
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.LostItemDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toLostItem
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoOwner
import com.peakdevcol.project.hotelmanagement.fakes.lostItem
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
        assertNull(known.copy(type = "laundry").toRoomTask("t"))
        assertNull(known.copy(state = "lost").toRoomTask("t"))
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
        assertEquals(listOf("pending", "in_progress", "done", "not_done", "cancelled"), TaskState.entries.map { it.code() })
        assertEquals(listOf("corrective", "preventive", "departure", "deep", "touch_up", "stayover"), TaskType.entries.map { it.code() })
        assertEquals(listOf("maintenance", "cleaning"), TaskKind.entries.map { it.code() })
        assertEquals(listOf("do_not_disturb", "refused", "guest_left"), NotDoneReason.entries.map { it.code() })
        assertEquals(
            listOf("electricity", "plumbing", "air_conditioning", "tv_internet", "locksmith", "furniture", "other"),
            DamageCategory.entries.map { it.code() },
        )
        assertEquals(
            listOf("taken", "started", "returned", "finished", "cancelled", "assigned", "blocked", "block_extended", "unblocked", "block_requested", "photo_added", "not_done", "prioritized"),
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

    @Test
    fun aPreventiveTaskKeepsItsPlanAndItsDay() {
        val task = damageTask("r-305_2026-12-02_filters").copy(type = TaskType.PREVENTIVE, category = null, planId = "filters", dueDate = CalendarDate(2026, 12, 2))

        val dto = task.toNewPreventiveDto()

        assertEquals("preventive" to "normal", dto.type to dto.priority)
        assertEquals("filters" to "2026-12-02", dto.planId to dto.dueDate)
        val read = RoomTaskDto(roomId = dto.roomId, kind = dto.kind, type = dto.type, priority = dto.priority, description = dto.description, state = dto.state, planId = dto.planId, dueDate = dto.dueDate)
            .toRoomTask(task.id)
        assertEquals(TaskType.PREVENTIVE, read?.type)
        assertEquals(CalendarDate(2026, 12, 2), read?.dueDate)
        assertNull(read?.category)
    }

    @Test
    fun aPlanIsStoredWithItsScopeAndReadBack() {
        val plans = listOf(
            plan("all"),
            plan("type", scope = PlanScope.OfType("suite")),
            plan("rooms", scope = PlanScope.SomeRooms(setOf("r-401", "r-305"))),
        )

        plans.forEach { plan ->
            val saved = plan.toSavedDto(updatedBy = "admin")
            val read = MaintenancePlanDto(
                title = saved.title, scope = saved.scope, roomTypeId = saved.roomTypeId, roomIds = saved.roomIds, everyDays = saved.everyDays,
                startDate = saved.startDate, active = saved.active, createdThrough = "2026-12-02",
            ).toPlan(plan.id)
            assertEquals(plan.copy(createdThrough = CalendarDate(2026, 12, 2)), read)
        }
        assertEquals(listOf("r-305", "r-401"), plans.last().toSavedDto("admin").roomIds)
        assertNull(MaintenancePlanDto(scope = "galaxy", everyDays = 30, startDate = "2026-12-02").toPlan("x"))
        assertNull(MaintenancePlanDto(scope = "all", everyDays = 0, startDate = "2026-12-02").toPlan("x"))
    }

    @Test
    fun eachCleaningIsStoredWithOnlyWhatItsRuleTakes() {
        val stayover = cleaning("r-305_2026-12-02_stayover", TaskType.STAYOVER, dueDate = CalendarDate(2026, 12, 2))
        val departure = cleaning("r-305_res-1_departure").copy(reservationId = "res-1")
        val touchUp = cleaning("d1_touch_up", TaskType.TOUCH_UP).copy(sourceTaskId = "d1")

        assertEquals(listOf("cleaning", "stayover", "normal", "", "2026-12-02"), stayover.toNewDailyCleaningDto().let { listOf(it.kind, it.type, it.priority, it.description, it.dueDate) })
        assertEquals("departure" to "res-1", departure.toNewDepartureDto().let { it.type to it.reservationId })
        assertEquals("touch_up" to "d1", touchUp.toNewTouchUpDto().let { it.type to it.sourceTaskId })
    }

    @Test
    fun aCleaningNotDoneIsReadWithItsReasonAndItsEventKeepsItInTheNote() {
        val read = RoomTaskDto(roomId = "r", kind = "cleaning", type = "stayover", priority = "normal", state = "not_done", notDoneReason = "do_not_disturb", dueDate = "2026-12-02")
            .toRoomTask("t")
        val event = TaskEvent("e", TaskEventType.NOT_DONE, "lina", notDoneReason = NotDoneReason.REFUSED)

        assertEquals(TaskState.NOT_DONE to NotDoneReason.DO_NOT_DISTURB, read?.state to read?.notDoneReason)
        assertEquals("refused", event.toNewDto().note)
        assertEquals(NotDoneReason.REFUSED, event.toNewDto().toEvent("e")?.notDoneReason)
        assertNull(event.toNewDto().toEvent("e")?.note)
    }

    @Test
    fun aCleaningKeepsItsListWithWhatWasChecked() {
        val list = listOf(TaskChecklistItem("Tender la cama", required = true, done = true), TaskChecklistItem("Reponer amenities", required = false))
        val departure = cleaning("r-305_res-1_departure").copy(reservationId = "res-1", checklist = list)

        val dto = departure.toNewDepartureDto()
        val read = RoomTaskDto(roomId = "r-305", kind = "cleaning", type = "departure", priority = "normal", state = "pending", checklist = dto.checklist).toRoomTask("t")

        assertEquals(list, read?.checklist)
    }

    @Test
    fun aForgottenObjectAndItsPhotoAreStoredWithTheirOwner() {
        val item = lostItem("i1").copy(photoId = "p1")
        val dto = item.toNewDto()
        val read = LostItemDto(description = dto.description, roomId = dto.roomId, foundBy = dto.foundBy, storedAt = dto.storedAt, state = dto.state, photoId = dto.photoId, returnedTo = "Pedro")
            .toLostItem("i1")
        val photo = Photo("p1", "i1", byteArrayOf(1), "lina", owner = PhotoOwner.LOST_ITEM).toNewDto()

        assertEquals("stored", dto.state)
        assertEquals(item.copy(foundAt = null, returnedTo = "Pedro"), read)
        assertNull(LostItemDto(state = "lost").toLostItem("x"))
        assertEquals("lost_item", photo.ownerType)
        assertEquals(PhotoOwner.LOST_ITEM, PhotoDto(data = photo.data, ownerType = photo.ownerType, ownerId = "i1").toPhoto("p1")?.owner)
    }
}
