package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.repository.EmployeeDirectoryRepository
import com.peakdevcol.project.hotelmanagement.domain.model.CLEANING_REPORT_CARRY_OVER_DAYS
import com.peakdevcol.project.hotelmanagement.domain.model.CleaningReport
import com.peakdevcol.project.hotelmanagement.domain.model.CleaningReportData
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.cleaningReport
import com.peakdevcol.project.hotelmanagement.domain.model.startOfOperationalDay
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTaskRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TaskReportRepository
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

/**
 * RF-TAR-09 for cleaning with decisions 2A to 5A of the fourth PR of M15: a month of cleanings by
 * person and by kind, their average time and what was left at the close of each day. It reads the
 * cleanings created in the month and the week before, and the ones open now.
 */
class LoadCleaningReportUseCase(
    private val taskReportRepository: TaskReportRepository,
    private val roomTaskRepository: RoomTaskRepository,
    private val roomRepository: RoomRepository,
    private val employeeDirectoryRepository: EmployeeDirectoryRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(month: ReportMonth): Result<CleaningReport> = runCatching {
        val settings = settingsRepository.observeSettings().first()
        val dayStart = settings.operationalDayStartMinutes
        val from = startOfOperationalDay(month.firstDay.plusDays(-CLEANING_REPORT_CARRY_OVER_DAYS.toLong()), dayStart)
        val until = startOfOperationalDay(month.endDay, dayStart)
        val created = taskReportRepository.tasksCreatedBetween(TaskKind.CLEANING, from, until).getOrThrow()
        val open = roomTaskRepository.observeOpenTasks().first().filter { it.kind == TaskKind.CLEANING }
        val data = CleaningReportData(
            cleanings = (created + open).distinctBy { it.id },
            rooms = roomRepository.observeRooms().first(),
            names = employeeDirectoryRepository.observeDirectory().first().associate { it.id to it.fullName },
        )
        cleaningReport(month, data, settings, clock.now())
    }
}
