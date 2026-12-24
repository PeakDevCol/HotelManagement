package com.peakdevcol.project.hotelmanagement.ui.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenanceReport
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.usecase.CurrentReportMonthUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadMaintenanceReportUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveOpenTaskIdsUseCase
import com.peakdevcol.project.hotelmanagement.ui.ReadAgainOnChange
import com.peakdevcol.project.hotelmanagement.ui.ScreenListeners
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MaintenanceReportState(
    val month: ReportMonth? = null,
    /** The month of today: the report does not go past it. */
    val currentMonth: ReportMonth? = null,
    val report: MaintenanceReport? = null,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
) {
    val canGoForward: Boolean get() = month != null && currentMonth != null && month < currentMonth
}

sealed interface MaintenanceReportIntent {
    data object PreviousMonth : MaintenanceReportIntent
    data object NextMonth : MaintenanceReportIntent
    data object Retry : MaintenanceReportIntent
}

/**
 * RF-TAR-09 for maintenance with decision 4A of the fifth PR of M14: a month at a time, from the
 * current one. Each month is read when it is chosen (RNF-12), and again when the screen comes back
 * if a maintenance task was finished, cancelled or created meanwhile; nothing happens once, so it
 * has no effects.
 */
class MaintenanceReportViewModel(
    private val currentReportMonth: CurrentReportMonthUseCase,
    private val loadMaintenanceReport: LoadMaintenanceReportUseCase,
    observeOpenTaskIds: ObserveOpenTaskIdsUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(MaintenanceReportState())
    val state: StateFlow<MaintenanceReportState> = _state.asStateFlow()

    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)
    private val freshness = ReadAgainOnChange<Set<String>>(listeners, ::load)
    private var reportJob: Job? = null

    init {
        listeners.listen("openTasks") {
            observeOpenTaskIds(TaskKind.MAINTENANCE).catch { }.collect(freshness::watched)
        }
        viewModelScope.launch {
            val current = currentReportMonth()
            _state.update { it.copy(month = current, currentMonth = current) }
            load()
        }
    }

    fun onIntent(intent: MaintenanceReportIntent) {
        when (intent) {
            MaintenanceReportIntent.PreviousMonth -> moveTo(_state.value.month?.previous())
            MaintenanceReportIntent.NextMonth -> if (_state.value.canGoForward) moveTo(_state.value.month?.next())
            MaintenanceReportIntent.Retry -> load()
        }
    }

    private fun moveTo(month: ReportMonth?) {
        month ?: return
        _state.update { it.copy(month = month) }
        load()
    }

    private fun load() {
        val month = _state.value.month ?: return
        freshness.reading()
        reportJob?.cancel()
        _state.update { it.copy(isLoading = true, loadFailed = false) }
        reportJob = viewModelScope.launch {
            val result = loadMaintenanceReport(month)
            _state.update { state ->
                if (state.month != month) return@update state
                result.fold(
                    onSuccess = { report -> state.copy(isLoading = false, report = report) },
                    onFailure = { state.copy(isLoading = false, loadFailed = true) },
                )
            }
        }
    }
}
