package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.RoomBlockDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toRoomBlock
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomBlockRepository
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal const val BLOCK_ACTIVE_FIELD = "active"
internal const val BLOCK_FROM_FIELD = "from"
internal const val BLOCK_UNTIL_FIELD = "until"

internal class FirestoreRoomBlockRepository(private val firestore: Lazy<FirebaseFirestore>) : RoomBlockRepository {

    private val blocks get() = firestore.value.collection(FirestorePaths.ROOM_BLOCKS)

    override fun observeActiveBlocks(): Flow<List<RoomBlock>> =
        blocks.where { BLOCK_ACTIVE_FIELD equalTo true }.snapshots.map { snapshot -> snapshot.documents.mapNotNull { it.toRoomBlock() } }

    // A range on a single field needs no composite index. The days are written as `2026-12-03`, so
    // comparing them as text is comparing them as days.
    override fun observeBlocksStartingBetween(from: CalendarDate, until: CalendarDate): Flow<List<RoomBlock>> =
        blocks
            .where { all(BLOCK_FROM_FIELD greaterThanOrEqualTo from.isoText, BLOCK_FROM_FIELD lessThan until.isoText) }
            .snapshots
            .map { snapshot -> snapshot.documents.mapNotNull { it.toRoomBlock() } }

    private fun DocumentSnapshot.toRoomBlock(): RoomBlock? =
        data<RoomBlockDto>(ServerTimestampBehavior.ESTIMATE).toRoomBlock(id)
}
