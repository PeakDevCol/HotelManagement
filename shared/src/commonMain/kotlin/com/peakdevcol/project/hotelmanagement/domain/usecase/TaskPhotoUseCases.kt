package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoError
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.SettingsError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskStep
import com.peakdevcol.project.hotelmanagement.domain.model.newId
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.PhotoCompressor
import com.peakdevcol.project.hotelmanagement.domain.repository.PhotoRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

private const val BYTES_PER_KILOBYTE = 1_024

/** V7 and RF-TAR-07: a photo just taken or chosen, compressed to the size of the parameter. */
class PreparePhotoUseCase(
    private val photoCompressor: PhotoCompressor,
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(image: ByteArray): Result<ByteArray> {
        if (image.isEmpty()) return Result.failure(PhotoError.Unreadable)
        val maxBytes = settingsRepository.observeSettings().first().maxPhotoKilobytes * BYTES_PER_KILOBYTE
        return photoCompressor.compress(image, maxBytes)
    }
}

/**
 * RF-TAR-07 with decisions 1A and 2A of the fourth PR of M14: who reported the task, who has it,
 * reception or an administrator adds its photo or changes it while it is open, also without
 * connection. The photo it replaces is deleted in the same change.
 */
class AttachPhotoUseCase(private val stepRunner: TaskStepRunner) {
    suspend operator fun invoke(task: RoomTask, jpeg: ByteArray): Result<Unit> {
        if (jpeg.isEmpty()) return Result.failure(PhotoError.Unreadable)
        return stepRunner.run(task, TaskAction.ATTACH_PHOTO) { event ->
            TaskStep.AttachPhoto(event, Photo(id = newId(), ownerId = task.id, jpeg = jpeg, createdBy = event.by), replacedPhotoId = task.photoId)
        }
    }
}

/** V7 with decision 4A of the fourth PR of M14: the photo of a task, read when its detail opens. */
class LoadPhotoUseCase(private val photoRepository: PhotoRepository) {
    suspend operator fun invoke(photoId: String): Result<Photo?> = photoRepository.photo(photoId)
}

/**
 * Decision 10A of M14: the photos whose task closed more than the days of the parameter ago are
 * deleted. Without a server, the device that opens "Tareas" does it; the rules only let it delete those.
 */
class DeleteExpiredPhotosUseCase(
    private val photoRepository: PhotoRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(): Result<Int> {
        val retentionDays = settingsRepository.observeSettings().first().photoRetentionDays
        return photoRepository.deleteClosedBefore(clock.now() - retentionDays.days)
    }
}

/** RF-EMP-06 with decision 3A of the fourth PR of M14: an administrator changes the size of the photos and how long they stay. */
class SavePhotoSettingsUseCase(
    private val authRepository: AuthRepository,
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(maxKilobytes: Int?, retentionDays: Int?): Result<Unit> {
        if (maxKilobytes == null || maxKilobytes !in HotelSettings.MAX_PHOTO_KILOBYTES_RANGE ||
            retentionDays == null || retentionDays !in HotelSettings.PHOTO_RETENTION_DAYS_RANGE
        ) {
            return Result.failure(SettingsError.InvalidPhotoSettings)
        }
        val administratorId = authRepository.currentUserId() ?: return Result.failure(SettingsError.NoSession)
        // The other parameters stay as they are: the document is written whole.
        val current = settingsRepository.observeSettings().first()
        return settingsRepository.save(current.copy(maxPhotoKilobytes = maxKilobytes, photoRetentionDays = retentionDays), updatedBy = administratorId)
    }
}
