package com.peakdevcol.project.hotelmanagement.ui

import com.peakdevcol.project.hotelmanagement.domain.model.DamageCategory
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReportDamageUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TaskStepRunner
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.ui.tasks.ReportDamageEffect
import com.peakdevcol.project.hotelmanagement.ui.tasks.ReportDamageIntent
import com.peakdevcol.project.hotelmanagement.ui.tasks.ReportDamageViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.usecase.PreparePhotoUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakePhotoCompressor
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoError
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRoomsToReportUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.roomType
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPicker
import com.peakdevcol.project.hotelmanagement.ui.reservations.RoomPickerIntent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** RF-MAN-01 with decisions 3A and 4A of M14, and the room chosen from a list (decision of 2026-12-12). */
class ReportDamageViewModelTest : MainDispatcherTest() {
    private val tasks = FakeRoomTaskRepository()
    private val users = FakeUserRepository(employee("ana", "Ana Rojas"))
    private val compressor = FakePhotoCompressor()
    private val rooms = FakeRoomRepository(room("r-305", 305), room("r-101", 101, roomTypeId = "suite"), room("r-999", 999).copy(active = false))
    private val viewModel by lazy {
        ReportDamageViewModel(
            ReportDamageUseCase(TaskStepRunner(FakeAuthRepository(userId = "ana"), users, tasks), rooms, tasks),
            PreparePhotoUseCase(compressor, FakeSettingsRepository(HotelSettings(maxPhotoKilobytes = 100))),
            ObserveRoomsToReportUseCase(rooms, FakeRoomTypeRepository(roomType("double", "Doble"), roomType("suite", "Suite"))),
        ).also { it.state.shown() }
    }

    @Test
    fun fromTheBoardTheRoomComesChosenAndCannotBeChanged() {
        viewModel.onIntent(ReportDamageIntent.Begin(305))

        viewModel.onIntent(ReportDamageIntent.RoomPickerChange(RoomPickerIntent.Open))
        viewModel.onIntent(ReportDamageIntent.SelectRoom("r-101"))

        assertEquals(305, viewModel.state.value.roomNumber)
        assertTrue(viewModel.state.value.roomFixed)
        assertNull(viewModel.state.value.roomPicker)
        assertNull(viewModel.state.value.rooms, "with the room given, nothing is listened to")
    }

    @Test
    fun theRoomIsChosenAmongTheActiveOnesByNumber() {
        viewModel.onIntent(ReportDamageIntent.Begin(null))

        assertEquals(listOf(101, 305), viewModel.state.value.rooms?.map { it.number })
        assertEquals("Suite", viewModel.state.value.rooms?.first()?.typeName)

        viewModel.onIntent(ReportDamageIntent.RoomPickerChange(RoomPickerIntent.Open))
        viewModel.onIntent(ReportDamageIntent.RoomPickerChange(RoomPickerIntent.QueryChange("30")))
        assertEquals(RoomPicker(query = "30"), viewModel.state.value.roomPicker)

        viewModel.onIntent(ReportDamageIntent.SelectRoom("r-305"))

        assertEquals(305, viewModel.state.value.roomNumber)
        assertEquals("r-305", viewModel.state.value.chosenRoom?.roomId)
        assertNull(viewModel.state.value.roomPicker, "choosing a room goes back to the form")
    }

    @Test
    fun aRoomThatIsNotInTheListIsNotTaken() {
        viewModel.onIntent(ReportDamageIntent.Begin(null))
        viewModel.onIntent(ReportDamageIntent.RoomPickerChange(RoomPickerIntent.Open))

        viewModel.onIntent(ReportDamageIntent.SelectRoom("r-999"))

        assertNull(viewModel.state.value.roomNumber)
    }

    @Test
    fun theCategorySuggestsThePriorityUntilItIsChosenByHand() {
        viewModel.onIntent(ReportDamageIntent.Begin(null))

        viewModel.onIntent(ReportDamageIntent.SelectCategory(DamageCategory.PLUMBING))
        assertEquals(TaskPriority.URGENT, viewModel.state.value.priority)

        viewModel.onIntent(ReportDamageIntent.SelectPriority(TaskPriority.LOW))
        viewModel.onIntent(ReportDamageIntent.SelectCategory(DamageCategory.AIR_CONDITIONING))
        assertEquals(TaskPriority.LOW, viewModel.state.value.priority)
    }

    @Test
    fun aMissingFieldStaysInTheFormWithItsError() {
        viewModel.onIntent(ReportDamageIntent.Begin(null))

        viewModel.onIntent(ReportDamageIntent.Submit)

        assertEquals(TaskError.MissingRoom, viewModel.state.value.error)
        viewModel.onIntent(ReportDamageIntent.SelectRoom("r-305"))
        assertNull(viewModel.state.value.error)
        assertTrue(tasks.reported.isEmpty())
    }

    @Test
    fun aCompleteReportIsSavedAndSaysWhere() = runTest {
        viewModel.onIntent(ReportDamageIntent.Begin(305))
        viewModel.onIntent(ReportDamageIntent.SelectCategory(DamageCategory.LOCKSMITH))
        viewModel.onIntent(ReportDamageIntent.DescriptionChange("La chapa no cierra"))

        viewModel.onIntent(ReportDamageIntent.Submit)

        assertEquals(ReportDamageEffect.Reported(305), viewModel.effects.first())
        assertEquals(TaskPriority.URGENT, tasks.reported.single().priority)
        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun aFailureThatIsNotAFieldIsTold() = runTest {
        tasks.reportFailure = TaskError.Unknown
        viewModel.onIntent(ReportDamageIntent.Begin(305))
        viewModel.onIntent(ReportDamageIntent.SelectCategory(DamageCategory.OTHER))
        viewModel.onIntent(ReportDamageIntent.DescriptionChange("La cortina se cayó"))

        viewModel.onIntent(ReportDamageIntent.Submit)

        assertEquals(ReportDamageEffect.Failed(TaskError.Unknown), viewModel.effects.first())
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun beginningAgainStartsAnEmptyReport() {
        viewModel.onIntent(ReportDamageIntent.Begin(305))
        viewModel.onIntent(ReportDamageIntent.DescriptionChange("La chapa no cierra"))

        viewModel.onIntent(ReportDamageIntent.Begin(null))

        assertEquals("", viewModel.state.value.description)
        assertFalse(viewModel.state.value.roomFixed)
    }

    @Test
    fun aPhotoIsPreparedToTheSizeOfTheParameterAndGoesWithTheReport() = runTest {
        viewModel.onIntent(ReportDamageIntent.Begin(305))
        viewModel.onIntent(ReportDamageIntent.SelectCategory(DamageCategory.TV_OR_INTERNET))
        viewModel.onIntent(ReportDamageIntent.DescriptionChange("El TV no enciende"))

        viewModel.onIntent(ReportDamageIntent.PhotoPicked(ByteArray(300_000) { 1 }))
        assertEquals(100 * 1_024, viewModel.state.value.photo?.size)
        viewModel.onIntent(ReportDamageIntent.ViewPhoto)
        assertTrue(viewModel.state.value.isViewingPhoto)

        viewModel.onIntent(ReportDamageIntent.Submit)

        assertEquals(ReportDamageEffect.Reported(305), viewModel.effects.first())
        assertEquals(100 * 1_024, tasks.photos.value.values.single().sizeBytes)
    }

    @Test
    fun aPhotoCanBeRemovedAndOneThatCannotBeReadIsTold() = runTest {
        viewModel.onIntent(ReportDamageIntent.Begin(305))
        viewModel.onIntent(ReportDamageIntent.PhotoPicked(byteArrayOf(1)))
        viewModel.onIntent(ReportDamageIntent.RemovePhoto)
        assertNull(viewModel.state.value.photo)

        viewModel.onIntent(ReportDamageIntent.PhotoPicked(ByteArray(0)))

        assertEquals(ReportDamageEffect.PhotoFailed(PhotoError.Unreadable), viewModel.effects.first())
        assertNull(viewModel.state.value.photo)
    }
}
