package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.repository.EmployeeDirectoryRepository
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_BLOCK_NIGHTS
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenanceReport
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenanceReportData
import com.peakdevcol.project.hotelmanagement.domain.model.ROOM_HISTORY_PAGE_SIZE
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.RoomHistoryEntry
import com.peakdevcol.project.hotelmanagement.domain.model.RoomHistoryPage
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.firstCostMonth
import com.peakdevcol.project.hotelmanagement.domain.model.maintenanceReport
import com.peakdevcol.project.hotelmanagement.domain.model.operationalDateOf
import com.peakdevcol.project.hotelmanagement.domain.model.startOfOperationalDay
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomBlockRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomHistoryRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTaskRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TaskReportRepository
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

/**
 * RF-TAR-08 with decision 5A of the fifth PR of M14: the tasks of a room from the newest, twenty at a
 * time, with who reported each one and who had it. [after] is the last task already shown.
 */
class LoadRoomHistoryUseCase(
    private val roomHistoryRepository: RoomHistoryRepository,
    private val employeeDirectoryRepository: EmployeeDirectoryRepository,
) {
    suspend operator fun invoke(roomId: String, after: RoomTask? = null): Result<RoomHistoryPage> {
        // One more than a page, to know whether older tasks remain without reading them all.
        val tasks = roomHistoryRepository.tasksOfRoom(roomId, after, ROOM_HISTORY_PAGE_SIZE + 1).getOrElse { return Result.failure(it) }
        val names = employeeDirectoryRepository.observeDirectory().first().associate { it.id to it.fullName }
        val entries = tasks.take(ROOM_HISTORY_PAGE_SIZE).map { task ->
            RoomHistoryEntry(task, names[task.createdBy], task.assignedTo?.let(names::get))
        }
        return Result.success(RoomHistoryPage(entries, hasMore = tasks.size > ROOM_HISTORY_PAGE_SIZE))
    }
}

/** The month of today, where the report opens (decision 4A of the fifth PR of M14). */
class CurrentReportMonthUseCase(
    private val settingsRepository: SettingsRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(): ReportMonth =
        ReportMonth.of(operationalDateOf(clock.now(), settingsRepository.observeSettings().first().operationalDayStartMinutes))
}

/**
 * RF-TAR-09 for maintenance with decision 4A of the fifth PR of M14: the open tasks now, and of
 * [month] the share that started in time, the nights blocked by room and the costs of the month and
 * the five before. It reads only those months.
 */
class LoadMaintenanceReportUseCase(
    private val taskReportRepository: TaskReportRepository,
    private val roomTaskRepository: RoomTaskRepository,
    private val roomBlockRepository: RoomBlockRepository,
    private val roomRepository: RoomRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(month: ReportMonth): Result<MaintenanceReport> {
        val settings = settingsRepository.observeSettings().first()
        val dayStart = settings.operationalDayStartMinutes
        val monthStart = startOfOperationalDay(month.firstDay, dayStart)
        val monthEnd = startOfOperationalDay(month.endDay, dayStart)
        val created = taskReportRepository.tasksCreatedBetween(TaskKind.MAINTENANCE, monthStart, monthEnd).getOrElse { return Result.failure(it) }
        val costsStart = startOfOperationalDay(month.firstCostMonth().firstDay, dayStart)
        val finished = taskReportRepository.tasksFinishedBetween(TaskKind.MAINTENANCE, costsStart, monthEnd).getOrElse { return Result.failure(it) }
        val data = MaintenanceReportData(
            openTasks = roomTaskRepository.observeOpenTasks().first().filter { it.kind == TaskKind.MAINTENANCE },
            createdInMonth = created,
            finishedInCostMonths = finished,
            // A block lasts at most 30 nights, so one that reaches the month started at most that long before it.
            blocks = roomBlockRepository.observeBlocksStartingBetween(month.firstDay.plusDays(-MAX_BLOCK_NIGHTS.toLong()), month.endDay).first(),
            rooms = roomRepository.observeRooms().first(),
        )
        return Result.success(maintenanceReport(month, data, settings, clock.now()))
    }
}
