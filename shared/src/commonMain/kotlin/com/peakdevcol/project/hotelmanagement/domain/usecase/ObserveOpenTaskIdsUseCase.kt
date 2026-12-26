package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * RNF-12 with the decision of 2026-12-24 (second PR): which tasks of a kind are open, to tell
 * whether a report read before is out of date. A task finished, cancelled or created changes it.
 */
class ObserveOpenTaskIdsUseCase(private val roomTaskRepository: RoomTaskRepository) {
    operator fun invoke(kind: TaskKind): Flow<Set<String>> =
        roomTaskRepository.observeOpenTasks()
            .map { tasks -> tasks.filter { it.kind == kind }.mapTo(mutableSetOf()) { it.id } }
            .distinctUntilChanged()
}
