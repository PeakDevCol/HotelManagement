package com.peakdevcol.project.hotelmanagement.domain.repository

import com.peakdevcol.project.hotelmanagement.domain.model.LostItem
import com.peakdevcol.project.hotelmanagement.domain.model.Photo
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/** RF-LIM-07: the forgotten objects at `LostItems`. */
interface LostItemRepository {
    /** RNF-12: only the stored ones, live: few. */
    fun observeStored(): Flow<List<LostItem>>

    /** Decision 2A of the third PR of M15: the ones returned or discarded between [from] and [until], read from the server. */
    suspend fun closedBetween(from: Instant, until: Instant): Result<List<LostItem>>

    /** RNF-04: saved on the device at once, with its [photo] if any, and sent when there is connection. */
    suspend fun register(item: LostItem, photo: Photo? = null): Result<Unit>

    /**
     * Returns or discards [item], as [closed] says, and starts the days of its photo. Saved on the
     * device at once; the rules reject it if the object was closed meanwhile on another device.
     */
    suspend fun close(item: LostItem, closed: LostItem): Result<Unit>
}
