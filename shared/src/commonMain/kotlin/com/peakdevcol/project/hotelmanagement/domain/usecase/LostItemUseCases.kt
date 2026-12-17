package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.repository.EmployeeDirectoryRepository
import com.peakdevcol.project.hotelmanagement.domain.model.LostItem
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemBoard
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemError
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemListing
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemState
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_LOST_ITEM_DESCRIPTION_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_LOST_ITEM_PLACE_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_RECEIVER_CONTACT_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_RECEIVER_NAME_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_TASK_TEXT_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoOwner
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.Room
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.isReceptionOrAdmin
import com.peakdevcol.project.hotelmanagement.domain.model.isDueToDiscard
import com.peakdevcol.project.hotelmanagement.domain.model.newId
import com.peakdevcol.project.hotelmanagement.domain.model.startOfOperationalDay
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.LostItemRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

/** The employee with the session, active, for the forgotten objects. */
class LostItemEmployee(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) {
    suspend fun current(): Result<User> {
        val userId = authRepository.currentUserId() ?: return Result.failure(LostItemError.NoSession)
        val user = userRepository.observeUser(userId).first() ?: return Result.failure(LostItemError.NoSession)
        return if (user.active) Result.success(user) else Result.failure(LostItemError.NotAllowed)
    }

    /** Section 3: only reception and the administrators return or discard objects. */
    suspend fun closer(): Result<User> {
        val user = current().getOrElse { return Result.failure(it) }
        return if (user.isReceptionOrAdmin) Result.success(user) else Result.failure(LostItemError.NotAllowed)
    }
}

/** What an employee registers (RF-LIM-07). The room goes by its number, the one everybody knows. */
data class LostItemDraft(
    val roomNumber: Int?,
    val description: String,
    val place: String,
    /** The photo, already compressed to the size of the parameter. */
    val photo: ByteArray? = null,
)

/**
 * RF-LIM-07 with decision 1A of the third PR of M15: any employee registers what was found in an
 * active room, where it is kept and an optional photo, in their name. It works without connection.
 */
class RegisterLostItemUseCase(
    private val employee: LostItemEmployee,
    private val roomRepository: RoomRepository,
    private val lostItemRepository: LostItemRepository,
) {
    suspend operator fun invoke(draft: LostItemDraft): Result<LostItem> {
        val user = employee.current().getOrElse { return Result.failure(it) }
        val room = draft.roomNumber?.let { number -> roomRepository.observeRooms().first().firstOrNull { it.number == number && it.active } }
            ?: return Result.failure(LostItemError.MissingRoom)
        val description = draft.description.trim().take(MAX_LOST_ITEM_DESCRIPTION_LENGTH)
        if (description.isEmpty()) return Result.failure(LostItemError.BlankDescription)
        val place = draft.place.trim().take(MAX_LOST_ITEM_PLACE_LENGTH)
        if (place.isEmpty()) return Result.failure(LostItemError.BlankPlace)
        val itemId = newId()
        val photo = draft.photo?.takeIf { it.isNotEmpty() }?.let { Photo(id = newId(), ownerId = itemId, jpeg = it, createdBy = user.id, owner = PhotoOwner.LOST_ITEM) }
        val item = LostItem(id = itemId, description = description, roomId = room.id, foundBy = user.id, storedAt = place, photoId = photo?.id)
        return lostItemRepository.register(item, photo).map { item }
    }
}

/** RF-LIM-07: the objects stored now, with the number of their room and who found each one. */
class ObserveLostItemsUseCase(
    private val lostItemRepository: LostItemRepository,
    private val roomRepository: RoomRepository,
    private val employeeDirectoryRepository: EmployeeDirectoryRepository,
    private val settingsRepository: SettingsRepository,
) {
    operator fun invoke(): Flow<LostItemBoard> = combine(
        lostItemRepository.observeStored(),
        roomRepository.observeRooms(),
        employeeDirectoryRepository.observeDirectory(),
        settingsRepository.observeSettings(),
    ) { items, rooms, employees, settings ->
        val names = employees.associate { it.id to it.fullName }
        val listings = items.map { listingOf(it, rooms, names) }.sortedByDescending { it.item.foundAt }
        LostItemBoard(stored = listings, settings = settings)
    }
}

/** Decision 2A of the third PR of M15: the objects returned or discarded in a month, newest first. */
class LoadClosedLostItemsUseCase(
    private val lostItemRepository: LostItemRepository,
    private val roomRepository: RoomRepository,
    private val employeeDirectoryRepository: EmployeeDirectoryRepository,
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(month: ReportMonth): Result<List<LostItemListing>> {
        val dayStart = settingsRepository.observeSettings().first().operationalDayStartMinutes
        val items = lostItemRepository.closedBetween(startOfOperationalDay(month.firstDay, dayStart), startOfOperationalDay(month.endDay, dayStart))
            .getOrElse { return Result.failure(it) }
        val rooms = roomRepository.observeRooms().first()
        val names = employeeDirectoryRepository.observeDirectory().first().associate { it.id to it.fullName }
        return Result.success(items.map { listingOf(it, rooms, names) }.sortedByDescending { it.item.closedAt })
    }
}

private fun listingOf(item: LostItem, rooms: List<Room>, names: Map<String, String>) = LostItemListing(
    item = item,
    roomNumber = rooms.firstOrNull { it.id == item.roomId }?.number,
    foundByName = names[item.foundBy],
    closedByName = item.closedBy?.let(names::get),
)

/** RF-LIM-07 with decision 4A of the third PR of M15: reception or an administrator returns a stored object to who receives it. */
class ReturnLostItemUseCase(
    private val employee: LostItemEmployee,
    private val lostItemRepository: LostItemRepository,
) {
    suspend operator fun invoke(item: LostItem, receiver: String, contact: String): Result<Unit> {
        val user = employee.closer().getOrElse { return Result.failure(it) }
        if (item.state != LostItemState.STORED) return Result.failure(LostItemError.Changed)
        val name = receiver.trim().take(MAX_RECEIVER_NAME_LENGTH)
        if (name.isEmpty()) return Result.failure(LostItemError.BlankReceiver)
        val returned = item.copy(
            state = LostItemState.RETURNED,
            closedBy = user.id,
            returnedTo = name,
            returnedContact = contact.trim().take(MAX_RECEIVER_CONTACT_LENGTH).ifEmpty { null },
        )
        return lostItemRepository.close(item, returned)
    }
}

/**
 * RF-LIM-07 with decision 5A of the third PR of M15: reception or an administrator discards a stored
 * object. Once its days pass it is one touch; before, it needs a reason.
 */
class DiscardLostItemUseCase(
    private val employee: LostItemEmployee,
    private val lostItemRepository: LostItemRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(item: LostItem, reason: String = ""): Result<Unit> {
        val user = employee.closer().getOrElse { return Result.failure(it) }
        if (item.state != LostItemState.STORED) return Result.failure(LostItemError.Changed)
        val due = item.isDueToDiscard(clock.now(), settingsRepository.observeSettings().first())
        val cleanReason = reason.trim().take(MAX_TASK_TEXT_LENGTH)
        if (!due && cleanReason.isEmpty()) return Result.failure(LostItemError.BlankReason)
        val discarded = item.copy(state = LostItemState.DISCARDED, closedBy = user.id, discardReason = cleanReason.ifEmpty { null })
        return lostItemRepository.close(item, discarded)
    }
}

/** Decision 3A of the third PR of M15: the place of the object stored last, to suggest it; none when it cannot be read. */
class SuggestLostItemPlaceUseCase(private val lostItemRepository: LostItemRepository) {
    suspend operator fun invoke(): String? =
        runCatching { lostItemRepository.observeStored().first() }.getOrNull()?.maxByOrNull { it.foundAt ?: kotlin.time.Instant.DISTANT_PAST }?.storedAt
}
