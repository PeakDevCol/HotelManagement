package com.peakdevcol.project.hotelmanagement.di

import com.peakdevcol.project.hotelmanagement.data.firebase.FirestorePhotoRepository
import com.peakdevcol.project.hotelmanagement.data.firebase.FirestoreRoomBlockRepository
import com.peakdevcol.project.hotelmanagement.data.photo.photoCompressor
import com.peakdevcol.project.hotelmanagement.domain.repository.PhotoCompressor
import com.peakdevcol.project.hotelmanagement.domain.repository.PhotoRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.AttachPhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.DeleteExpiredPhotosUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadPhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.PreparePhotoUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SavePhotoSettingsUseCase
import com.peakdevcol.project.hotelmanagement.data.firebase.FirestoreChecklistRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ChecklistProgressRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.ChecklistTemplateRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckItemUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveChecklistTemplatesUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveChecklistUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveCleaningSettingsUseCase
import com.peakdevcol.project.hotelmanagement.ui.settings.ChecklistsViewModel
import com.peakdevcol.project.hotelmanagement.ui.lostitems.LostItemsViewModel
import com.peakdevcol.project.hotelmanagement.ui.lostitems.RegisterLostItemViewModel
import com.peakdevcol.project.hotelmanagement.domain.usecase.DiscardLostItemUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReturnLostItemUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadClosedLostItemsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveLostItemsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SuggestLostItemPlaceUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.RegisterLostItemUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LostItemEmployee
import com.peakdevcol.project.hotelmanagement.domain.repository.LostItemRepository
import com.peakdevcol.project.hotelmanagement.data.firebase.FirestoreLostItemRepository
import com.peakdevcol.project.hotelmanagement.data.firebase.FirestoreRoomTaskRepository
import com.peakdevcol.project.hotelmanagement.data.firebase.FirestoreCleaningRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.CleaningDayRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TouchUpRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.CreateDailyCleaningTasksUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.DepartureCleaningPlanner
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishCleaningUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.MarkNotDoneUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.PrioritizeTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomBlockRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.BlockRoomUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ExtendBlockUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.HotelToday
import com.peakdevcol.project.hotelmanagement.domain.usecase.TakenNightsFinder
import com.peakdevcol.project.hotelmanagement.domain.usecase.UnblockRoomUseCase
import com.peakdevcol.project.hotelmanagement.domain.repository.RoomTaskRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TaskProgressRepository
import com.peakdevcol.project.hotelmanagement.domain.usecase.AssignTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.BeginCleaningUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CancelTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckAllItemsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveAssigneesUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskAlertsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveMaintenanceTimesUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.FinishTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskBoardUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskHistoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReportDamageUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReturnTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.StartTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TakeTaskUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.TaskStepRunner
import com.peakdevcol.project.hotelmanagement.ui.tasks.ReportDamageViewModel
import com.peakdevcol.project.hotelmanagement.ui.tasks.TasksViewModel
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.binds
import org.koin.dsl.module
import kotlinx.coroutines.Dispatchers

/** Phase 4 (M14 and M15): the tasks of the rooms, in their own module so the main one does not keep growing. */
internal val roomTasksModule = module {
    single { FirestoreRoomTaskRepository(firestore = lazy { Firebase.firestore }) } binds arrayOf(RoomTaskRepository::class, TaskProgressRepository::class)
    single { FirestoreCleaningRepository(firestore = lazy { Firebase.firestore }) } binds arrayOf(CleaningDayRepository::class, TouchUpRepository::class)
    factoryOf(::DepartureCleaningPlanner)
    factoryOf(::FinishCleaningUseCase)
    factoryOf(::MarkNotDoneUseCase)
    factoryOf(::PrioritizeTaskUseCase)
    factoryOf(::CreateDailyCleaningTasksUseCase)
    single<RoomBlockRepository> { FirestoreRoomBlockRepository(firestore = lazy { Firebase.firestore }) }
    factory { HotelToday(settingsRepository = get()) }
    factoryOf(::TakenNightsFinder)
    factoryOf(::BlockRoomUseCase)
    factoryOf(::ExtendBlockUseCase)
    factoryOf(::UnblockRoomUseCase)
    single<PhotoRepository> { FirestorePhotoRepository(firestore = lazy { Firebase.firestore }) }
    single<PhotoCompressor> { photoCompressor() }
    factoryOf(::PreparePhotoUseCase)
    factoryOf(::AttachPhotoUseCase)
    factoryOf(::LoadPhotoUseCase)
    factory { DeleteExpiredPhotosUseCase(photoRepository = get(), settingsRepository = get()) }
    factoryOf(::SavePhotoSettingsUseCase)
    single { FirestoreChecklistRepository(firestore = lazy { Firebase.firestore }) } binds arrayOf(ChecklistTemplateRepository::class, ChecklistProgressRepository::class)
    factoryOf(::ObserveChecklistTemplatesUseCase)
    factoryOf(::SaveChecklistUseCase)
    factoryOf(::SaveCleaningSettingsUseCase)
    factoryOf(::CheckItemUseCase)
    factoryOf(::CheckAllItemsUseCase)
    viewModelOf(::ChecklistsViewModel)
    single<LostItemRepository> { FirestoreLostItemRepository(firestore = lazy { Firebase.firestore }) }
    factoryOf(::LostItemEmployee)
    factoryOf(::RegisterLostItemUseCase)
    factoryOf(::SuggestLostItemPlaceUseCase)
    factoryOf(::ObserveLostItemsUseCase)
    factoryOf(::LoadClosedLostItemsUseCase)
    factoryOf(::ReturnLostItemUseCase)
    factory { DiscardLostItemUseCase(employee = get(), lostItemRepository = get(), settingsRepository = get()) }
    viewModelOf(::RegisterLostItemViewModel)
    viewModel {
        LostItemsViewModel(
            observeLostItems = get(),
            loadClosedLostItems = get(),
            currentReportMonth = get(),
            loadPhoto = get(),
            returnLostItem = get(),
            discardLostItem = get(),
        )
    }

    factoryOf(::TaskStepRunner)
    // Explicit, because Koin does not fill the clock it takes by default.
    factory {
        ObserveTaskBoardUseCase(
            authRepository = get(),
            userRepository = get(),
            employeeDirectoryRepository = get(),
            roomRepository = get(),
            roomTaskRepository = get(),
            settingsRepository = get(),
            roomBlockRepository = get(),
            roomNightRepository = get(),
            background = Dispatchers.Default,
        )
    }
    factoryOf(::ObserveTaskHistoryUseCase)
    factoryOf(::ReportDamageUseCase)
    factoryOf(::TakeTaskUseCase)
    factoryOf(::StartTaskUseCase)
    factoryOf(::BeginCleaningUseCase)
    factoryOf(::ReturnTaskUseCase)
    factoryOf(::FinishTaskUseCase)
    factoryOf(::CancelTaskUseCase)
    factoryOf(::AssignTaskUseCase)
    factory { ObserveAssigneesUseCase(employeeDirectoryRepository = get(), teamAttendanceRepository = get(), settingsRepository = get()) }
    factoryOf(::ObserveTaskAlertsUseCase)
    factoryOf(::SaveMaintenanceTimesUseCase)

    viewModel {
        TasksViewModel(
            observeTaskBoard = get(),
            observeTaskHistory = get(),
            takeTask = get(),
            startTask = get(),
            returnTask = get(),
            finishTask = get(),
            cancelTask = get(),
            assignTask = get(),
            observeAssignees = get(),
            blockRoom = get(),
            extendBlock = get(),
            unblockRoom = get(),
            loadPhoto = get(),
            preparePhoto = get(),
            attachPhoto = get(),
            deleteExpiredPhotos = get(),
            createDuePreventiveTasks = get(),
            loadFreeDays = get(),
            finishCleaning = get(),
            markNotDone = get(),
            prioritizeTask = get(),
            createDailyCleaningTasks = get(),
            checkItem = get(),
            beginCleaning = get(),
            checkAllItems = get(),
        )
    }
    viewModelOf(::ReportDamageViewModel)
}
