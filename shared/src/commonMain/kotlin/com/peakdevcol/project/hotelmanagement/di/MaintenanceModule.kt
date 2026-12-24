package com.peakdevcol.project.hotelmanagement.di

import com.peakdevcol.project.hotelmanagement.data.firebase.FirestoreMaintenancePlanRepository
import com.peakdevcol.project.hotelmanagement.data.firebase.FirestoreTaskQueryRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.MaintenancePlanRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.PreventiveTaskRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomHistoryRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TaskReportRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.CreateDuePreventiveTasksUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CurrentReportMonthUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadFreeDaysUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadMaintenanceReportUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveOpenTaskIdsUseCase
import com.peakdevcol.project.hotelmanagement.ui.cleaningreports.CleaningReportViewModel
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadCleaningReportUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadRoomHistoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveMaintenancePlansUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRoomsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveMaintenancePlanUseCase
import com.peakdevcol.project.hotelmanagement.ui.maintenance.MaintenanceReportViewModel
import com.peakdevcol.project.hotelmanagement.ui.maintenance.MaintenanceViewModel
import com.peakdevcol.project.hotelmanagement.ui.maintenance.RoomHistoryViewModel
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.binds
import org.koin.dsl.module

/** RF-MAN-06, RF-TAR-08 and RF-TAR-09 (fifth PR of M14): the preventive plans, the history of the rooms and the reports. */
internal val maintenanceModule = module {
    single { FirestoreMaintenancePlanRepository(firestore = lazy { Firebase.firestore }) } binds arrayOf(MaintenancePlanRepository::class, PreventiveTaskRepository::class)
    single { FirestoreTaskQueryRepository(firestore = lazy { Firebase.firestore }) } binds arrayOf(RoomHistoryRepository::class, TaskReportRepository::class)

    // Explicit, because Koin does not fill the clock they take by default.
    factory {
        ObserveMaintenancePlansUseCase(planRepository = get(), roomRepository = get(), roomTypeRepository = get(), settingsRepository = get())
    }
    factoryOf(::SaveMaintenancePlanUseCase)
    factoryOf(::CreateDuePreventiveTasksUseCase)
    factoryOf(::LoadFreeDaysUseCase)
    factoryOf(::ObserveRoomsUseCase)
    factoryOf(::LoadRoomHistoryUseCase)
    factoryOf(::ObserveOpenTaskIdsUseCase)
    factory { CurrentReportMonthUseCase(settingsRepository = get()) }
    factory {
        LoadMaintenanceReportUseCase(
            taskReportRepository = get(),
            roomTaskRepository = get(),
            roomBlockRepository = get(),
            roomRepository = get(),
            settingsRepository = get(),
        )
    }

    viewModelOf(::MaintenanceViewModel)
    viewModelOf(::RoomHistoryViewModel)
    viewModelOf(::MaintenanceReportViewModel)
    factory {
        LoadCleaningReportUseCase(
            taskReportRepository = get(),
            roomTaskRepository = get(),
            roomRepository = get(),
            employeeDirectoryRepository = get(),
            settingsRepository = get(),
        )
    }
    viewModelOf(::CleaningReportViewModel)
}
