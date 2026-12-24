package com.peakdevcol.project.hotelmanagement.ui.cleaningreports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.CleaningReport
import com.peakdevcol.project.hotelmanagement.domain.model.PendingAtClose
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.usecase.CurrentReportMonthUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadCleaningReportUseCase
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

data class CleaningReportState(
    val month: ReportMonth? = null,
    /** The month of today: the report does not go past it. */
    val currentMonth: ReportMonth? = null,
    val report: CleaningReport? = null,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    /** Decision 5A of the fourth PR of M15: the day whose pending cleanings are open. */
    val openDay: CalendarDate? = null,
) {
    val canGoForward: Boolean get() = month != null && currentMonth != null && month < currentMonth

    val openPending: PendingAtClose? get() = openDay?.let { day -> report?.pendingByDay?.firstOrNull { it.day == day } }
}

sealed interface CleaningReportIntent {
    data object PreviousMonth : CleaningReportIntent
    data object NextMonth : CleaningReportIntent
    data object Retry : CleaningReportIntent
    data class OpenDay(val day: CalendarDate) : CleaningReportIntent
    data object CloseDay : CleaningReportIntent
}

/**
 * RF-TAR-09 for cleaning with decision 2A of the fourth PR of M15: a month at a time, from the
 * current one. Each month is read when it is chosen (RNF-12), and again when the screen comes back
 * if a cleaning was finished, cancelled or created meanwhile; nothing happens once, so it has no effects.
 */
class CleaningReportViewModel(
    private val currentReportMonth: CurrentReportMonthUseCase,
    private val loadCleaningReport: LoadCleaningReportUseCase,
    observeOpenTaskIds: ObserveOpenTaskIdsUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(CleaningReportState())
    val state: StateFlow<CleaningReportState> = _state.asStateFlow()

    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)
    private val freshness = ReadAgainOnChange<Set<String>>(listeners, ::load)
    private var reportJob: Job? = null

    init {
        listeners.listen("openCleanings") {
            observeOpenTaskIds(TaskKind.CLEANING).catch { }.collect(freshness::watched)
        }
        viewModelScope.launch {
            val current = currentReportMonth()
            _state.update { it.copy(month = current, currentMonth = current) }
            load()
        }
    }

    fun onIntent(intent: CleaningReportIntent) {
        when (intent) {
            CleaningReportIntent.PreviousMonth -> moveTo(_state.value.month?.previous())
            CleaningReportIntent.NextMonth -> if (_state.value.canGoForward) moveTo(_state.value.month?.next())
            CleaningReportIntent.Retry -> load()
            is CleaningReportIntent.OpenDay -> _state.update { it.copy(openDay = intent.day) }
            CleaningReportIntent.CloseDay -> _state.update { it.copy(openDay = null) }
        }
    }

    private fun moveTo(month: ReportMonth?) {
        month ?: return
        _state.update { it.copy(month = month, openDay = null) }
        load()
    }

    private fun load() {
        val month = _state.value.month ?: return
        freshness.reading()
        reportJob?.cancel()
        _state.update { it.copy(isLoading = true, loadFailed = false) }
        reportJob = viewModelScope.launch {
            val result = loadCleaningReport(month)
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
