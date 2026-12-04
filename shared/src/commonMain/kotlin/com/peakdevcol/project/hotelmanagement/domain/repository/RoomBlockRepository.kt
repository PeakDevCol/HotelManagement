package com.peakdevcol.project.hotelmanagement.domain.repository

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBlock
import kotlinx.coroutines.flow.Flow

/** RF-MAN-03: the blocks of the rooms at `RoomBlocks`. The task that makes each one writes it. */
interface RoomBlockRepository {
    /** The blocks in effect, live: few, so every device listens to them (RNF-12). */
    fun observeActiveBlocks(): Flow<List<RoomBlock>>

    /** RF-RES-04: the blocks whose first night is from [from] until the night before [until], live, lifted or not. */
    fun observeBlocksStartingBetween(from: CalendarDate, until: CalendarDate): Flow<List<RoomBlock>>
}
