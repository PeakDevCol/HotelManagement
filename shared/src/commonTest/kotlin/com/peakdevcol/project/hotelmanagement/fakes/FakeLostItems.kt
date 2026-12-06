package com.peakdevcol.project.hotelmanagement.fakes

import com.peakdevcol.project.hotelmanagement.domain.model.LostItem
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemError
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemState
import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import com.peakdevcol.project.hotelmanagement.domain.repository.LostItemRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

fun lostItem(
    id: String,
    description: String = "Cargador negro",
    roomId: String = "r-305",
    foundBy: String = "lina",
    storedAt: String = "Recepción, cajón 2",
    foundAt: Instant = Instant.parse("2026-12-01T15:00:00Z"),
    state: LostItemState = LostItemState.STORED,
) = LostItem(id = id, description = description, roomId = roomId, foundBy = foundBy, storedAt = storedAt, state = state, foundAt = foundAt)

/**
 * The forgotten objects and their photos. Like Firestore, an object closed meanwhile is not closed
 * again, and closing starts the days of its photo.
 */
class FakeLostItemRepository(
    vararg items: LostItem,
    private val now: Instant = Instant.parse("2026-12-06T15:00:00Z"),
    private val photos: FakeRoomTaskRepository? = null,
) : LostItemRepository {
    val items = MutableStateFlow(items.toList())
    var readFailure: Throwable? = null

    override fun observeStored(): Flow<List<LostItem>> =
        readFailure?.let { error -> flow { throw error } } ?: items.map { all -> all.filter { it.state == LostItemState.STORED } }

    override suspend fun closedBetween(from: Instant, until: Instant): Result<List<LostItem>> {
        readFailure?.let { return Result.failure(it) }
        return Result.success(items.value.filter { item -> item.closedAt?.let { it >= from && it < until } == true })
    }

    override suspend fun register(item: LostItem, photo: Photo?): Result<Unit> {
        items.value += item.copy(foundAt = now)
        photo?.let { stored -> photos?.let { it.photos.value += stored.id to stored.copy(createdAt = now) } }
        return Result.success(Unit)
    }

    override suspend fun close(item: LostItem, closed: LostItem): Result<Unit> {
        if (items.value.firstOrNull { it.id == item.id }?.state != LostItemState.STORED) return Result.failure(LostItemError.Changed)
        items.value = items.value.map { if (it.id == item.id) closed.copy(closedAt = now) else it }
        item.photoId?.let { id -> photos?.let { repository -> repository.photos.value[id]?.let { repository.photos.value += id to it.copy(ownerClosedAt = now) } } }
        return Result.success(Unit)
    }
}
