package com.peakdevcol.project.hotelmanagement.domain.repository

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.DailyCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask

/** RF-LIM-01 with decision 3A of M15: the cleanings that the first device of the day creates. */
interface CleaningDayRepository {
    /** Whether the cleanings of [date] were already created, so the rest of the day reads nothing else. */
    suspend fun isCreated(date: CalendarDate): Result<Boolean>

    /**
     * Creates the tasks of [day], starts counting the deep cleaning of its rooms and marks the day,
     * all at once and only if no other device did it first. It needs connection. Returns how many it created.
     */
    suspend fun create(day: DailyCleaning): Result<Int>
}

/** RF-MAN-05 with decision 7A of M14: the touch-up a maintenance leaves. */
interface TouchUpRepository {
    /** Creates [task] and leaves its room to be cleaned in the same write. It works without connection (RNF-04). */
    suspend fun createTouchUp(task: RoomTask): Result<Unit>
}
