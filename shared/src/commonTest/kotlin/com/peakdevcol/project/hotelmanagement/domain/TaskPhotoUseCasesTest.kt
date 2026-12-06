package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.fakes.FakeChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCleaningRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.DepartureCleaningPlanner
import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoError
import com.peakdevcol.project.hotelmanagement.domain.model.SettingsError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskEventType
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.AttachPhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CancelTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.DamageReport
import com.peakdevcol.project.hotelmanagement.domain.usecase.DeleteExpiredPhotosUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishDetails
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.HotelToday
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadPhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.PreparePhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReportDamageUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SavePhotoSettingsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TaskStepRunner
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakePhotoCompressor
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.technician
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** RF-TAR-07 with decisions 9A and 10A of M14 and 1A to 4A of its fourth PR. */
class TaskPhotoUseCasesTest {
    private val users = FakeUserRepository(
        employee("ana", "Ana Rojas"),
        technician("carlos", "Carlos Pérez"),
        technician("mario", "Mario Díaz"),
        employee("rita", "Rita Gómez", UserType.RECEPTION).copy(area = UserArea.RECEPTION),
        employee("admin", "Laura Méndez", UserType.ADMIN).copy(area = UserArea.MANAGEMENT),
    )
    private val tasks = FakeRoomTaskRepository(damageTask("doing", createdBy = "ana", assignedTo = "carlos", state = TaskState.IN_PROGRESS))
    private val settings = FakeSettingsRepository(HotelSettings(maxPhotoKilobytes = 150, photoRetentionDays = 30))
    private val clock = clockAt("2026-12-02T15:00:00Z")

    private fun runner(userId: String) = TaskStepRunner(FakeAuthRepository(userId = userId), users, tasks)

    private fun task() = tasks.tasks.value.first { it.id == "doing" }

    private val jpeg = ByteArray(300_000) { 1 }

    @Test
    fun aPhotoIsCompressedToTheSizeOfTheParameter() = runTest {
        val compressor = FakePhotoCompressor()
        val prepare = PreparePhotoUseCase(compressor, settings)

        assertEquals(150 * 1_024, prepare(jpeg).getOrThrow().size)
        assertEquals(listOf(150 * 1_024), compressor.sizes)
        assertEquals(PhotoError.Unreadable, prepare(ByteArray(0)).exceptionOrNull())
    }

    @Test
    fun aDamageIsReportedWithItsPhoto() = runTest {
        val report = ReportDamageUseCase(runner("ana"), FakeRoomRepository(room("r-305", 305)), tasks)

        val task = report(DamageReport(305, DamageCategory.AIR_CONDITIONING, TaskPriority.HIGH, "Gotea", photo = byteArrayOf(1, 2, 3))).getOrThrow()

        val photo = tasks.photos.value.getValue(assertNotNull(task.photoId))
        assertEquals(task.id, photo.ownerId)
        assertEquals("ana", photo.createdBy)
        assertContentEquals(byteArrayOf(1, 2, 3), photo.jpeg)
    }

    @Test
    fun whoReportedItWhoHasItReceptionAndTheAdministratorsAddThePhoto() = runTest {
        listOf("ana", "carlos", "rita", "admin").forEach { userId ->
            AttachPhotoUseCase(runner(userId)).invoke(task(), jpeg).getOrThrow()
        }

        assertEquals(TaskError.Changed, AttachPhotoUseCase(runner("mario")).invoke(task(), jpeg).exceptionOrNull())
        assertEquals(listOf(TaskEventType.PHOTO_ADDED), tasks.events.value.getValue("doing").map { it.type }.distinct())
    }

    @Test
    fun aNewPhotoTakesThePlaceOfTheOldOne() = runTest {
        AttachPhotoUseCase(runner("carlos")).invoke(task(), jpeg).getOrThrow()
        val first = task().photoId

        AttachPhotoUseCase(runner("carlos")).invoke(task(), byteArrayOf(9)).getOrThrow()

        assertEquals(setOf(task().photoId), tasks.photos.value.keys)
        assertTrue(first !in tasks.photos.value)
        assertContentEquals(byteArrayOf(9), LoadPhotoUseCase(tasks).invoke(task().photoId!!).getOrThrow()?.jpeg)
    }

    @Test
    fun aClosedTaskTakesNoPhoto() = runTest {
        tasks.tasks.value = listOf(task().copy(state = TaskState.DONE))

        assertEquals(TaskError.Changed, AttachPhotoUseCase(runner("carlos")).invoke(task(), jpeg).exceptionOrNull())
    }

    @Test
    fun finishingOrCancellingStartsTheDaysOfThePhoto() = runTest {
        AttachPhotoUseCase(runner("carlos")).invoke(task(), jpeg).getOrThrow()
        val photoId = task().photoId!!

        FinishTaskUseCase(runner("carlos"), HotelToday(settings, clock), FakeCleaningRepository(tasks), FakeChecklistTemplateRepository()).invoke(task(), FinishDetails("Listo", "", null, 10)).getOrThrow()

        assertNotNull(tasks.photos.value.getValue(photoId).ownerClosedAt)

        tasks.tasks.value += damageTask("other").copy(photoId = "p-other")
        tasks.photos.value += "p-other" to Photo("p-other", "other", jpeg, "ana")
        CancelTaskUseCase(runner("admin"), HotelToday(settings, clock)).invoke(tasks.tasks.value.first { it.id == "other" }, "Duplicada").getOrThrow()
        assertNotNull(tasks.photos.value.getValue("p-other").ownerClosedAt)
    }

    @Test
    fun thePhotosOfTasksClosedLongerThanTheDaysOfTheParameterAreDeleted() = runTest {
        tasks.photos.value = mapOf(
            "old" to Photo("old", "t1", jpeg, "ana", ownerClosedAt = Instant.parse("2026-10-01T15:00:00Z")),
            "recent" to Photo("recent", "t2", jpeg, "ana", ownerClosedAt = Instant.parse("2026-11-20T15:00:00Z")),
            "open" to Photo("open", "t3", jpeg, "ana"),
        )

        val deleted = DeleteExpiredPhotosUseCase(tasks, settings, clock).invoke().getOrThrow()

        assertEquals(1, deleted)
        assertEquals(setOf("recent", "open"), tasks.photos.value.keys)
    }

    @Test
    fun aPhotoThatIsGoneReadsAsNone() = runTest {
        assertNull(LoadPhotoUseCase(tasks).invoke("gone").getOrThrow())
    }

    @Test
    fun anAdministratorChangesTheSizeAndTheDaysOfThePhotos() = runTest {
        val save = SavePhotoSettingsUseCase(FakeAuthRepository(userId = "admin"), settings)

        assertEquals(SettingsError.InvalidPhotoSettings, save(99, 180).exceptionOrNull())
        assertEquals(SettingsError.InvalidPhotoSettings, save(200, 366).exceptionOrNull())
        assertEquals(SettingsError.InvalidPhotoSettings, save(null, 180).exceptionOrNull())
        save(500, 365).getOrThrow()

        val saved = settings.observeSettings().first()
        assertEquals(500 to 365, saved.maxPhotoKilobytes to saved.photoRetentionDays)
    }
}
