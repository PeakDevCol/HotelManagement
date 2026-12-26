package com.peakdevcol.project.hotelmanagement.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.AppSection
import com.peakdevcol.project.hotelmanagement.domain.model.DayMoney
import com.peakdevcol.project.hotelmanagement.domain.model.HotelDay
import com.peakdevcol.project.hotelmanagement.domain.model.HotelDaySources
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.model.at
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadDayMoneyUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveHotelDayUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveLowStockUseCase
import com.peakdevcol.project.hotelmanagement.ui.ScreenListeners
import com.peakdevcol.project.hotelmanagement.ui.currentorders.everyMinute
import com.peakdevcol.project.hotelmanagement.ui.tasks.TasksRequest
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

/** The money of the panel: read once each time the panel comes into view. */
sealed interface MoneyLoad {
    data object Loading : MoneyLoad
    data class Loaded(val money: DayMoney) : MoneyLoad
    data object Failed : MoneyLoad
}

data class HomeState(
    val sources: HotelDaySources? = null,
    val loadFailed: Boolean = false,
    val money: MoneyLoad = MoneyLoad.Loading,
    val now: Instant,
    /** RF-INV-10: the products at their minimum or below. */
    val lowStockCount: Int = 0,
) {
    /** The figures at [now], so a task that becomes late or an exit that is forgotten shows it. */
    val today: HotelDay? get() = sources?.at(now)

    val pendingMatters: List<PendingMatter>
        get() = listOfNotNull(
            urgentMatter(),
            (money as? MoneyLoad.Loaded)?.money?.cash?.takeIf { it.fromBeforeToday }?.let { PendingMatter.UnclosedCash(it.lastClosingAt) },
            today?.forgottenExits?.takeIf { it > 0 }?.let(PendingMatter::ForgottenExits),
            lowStockCount.takeIf { it > 0 }?.let(PendingMatter::LowStock),
        )

    private fun urgentMatter(): PendingMatter? {
        val urgent = today?.urgentNotStarted.orEmpty()
        return when (urgent.size) {
            0 -> null
            1 -> PendingMatter.UrgentTask(urgent.single())
            else -> PendingMatter.UrgentTasks(urgent.size)
        }
    }
}

/** RF-EMP-08: something that waits for the administrator, in the order the panel lists it. */
sealed interface PendingMatter {
    data class UrgentTask(val listing: TaskListing) : PendingMatter
    data class UrgentTasks(val count: Int) : PendingMatter

    /** Payments of earlier days that no closing has counted. [lastClosingAt] is null when there has been none. */
    data class UnclosedCash(val lastClosingAt: Instant?) : PendingMatter
    data class ForgottenExits(val count: Int) : PendingMatter

    /** RF-INV-10: it goes away by itself once an entry leaves every product above its minimum. */
    data class LowStock(val count: Int) : PendingMatter
}

sealed interface HomeIntent {
    /** The panel came into view: the money is read again, since it does not listen. */
    data object Shown : HomeIntent
    data object RetryMoney : HomeIntent
    data object RetryLoad : HomeIntent
    data class OpenSection(val section: AppSection) : HomeIntent
    data class Attend(val matter: PendingMatter) : HomeIntent
}

sealed interface HomeEffect {
    data class OpenSection(val section: AppSection) : HomeEffect
    data class OpenTasks(val request: TasksRequest) : HomeEffect
    data object OpenCashClosing : HomeEffect

    /** The inventory, on the products with low stock (RF-INV-10). */
    data object OpenLowStock : HomeEffect
}

/** RF-EMP-08 with decisions 1A and 2A of 2026-12-10: the day of the hotel for the administrators. */
class HomeViewModel(
    private val observeHotelDay: ObserveHotelDayUseCase,
    private val loadDayMoney: LoadDayMoneyUseCase,
    private val observeLowStock: ObserveLowStockUseCase,
    clock: Clock = Clock.System,
    minuteTicks: Flow<Instant> = everyMinute(clock),
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState(now = clock.now()))
    val state: StateFlow<HomeState> = _state.asStateFlow()
    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)

    private val _effects = Channel<HomeEffect>(Channel.BUFFERED)
    val effects: Flow<HomeEffect> = _effects.receiveAsFlow()

    private var moneyJob: Job? = null

    init {
        observe()
        listeners.listen("lowStock") {
            // Without the count the panel still works: the inventory shows the low stock too.
            observeLowStock()
                .catch { emit(emptyList()) }
                .collect { products -> _state.update { it.copy(lowStockCount = products.size) } }
        }
        listeners.listen("minuteTicks") { minuteTicks.collect { now -> _state.update { it.copy(now = now) } } }
    }

    fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.Shown -> loadMoney(showLoading = _state.value.money !is MoneyLoad.Loaded)
            HomeIntent.RetryMoney -> loadMoney(showLoading = true)
            HomeIntent.RetryLoad -> observe()
            is HomeIntent.OpenSection -> send(HomeEffect.OpenSection(intent.section))
            is HomeIntent.Attend -> send(effectOf(intent.matter))
        }
    }

    private fun send(effect: HomeEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }

    private fun effectOf(matter: PendingMatter): HomeEffect = when (matter) {
        is PendingMatter.UrgentTask -> {
            val task = matter.listing.task
            HomeEffect.OpenTasks(if (task.isFree) TasksRequest.Assign(task.id) else TasksRequest.Detail(task.id))
        }
        is PendingMatter.UrgentTasks -> HomeEffect.OpenTasks(TasksRequest.Urgent)
        is PendingMatter.UnclosedCash -> HomeEffect.OpenCashClosing
        is PendingMatter.ForgottenExits -> HomeEffect.OpenSection(AppSection.ATTENDANCE_REVIEW)
        is PendingMatter.LowStock -> HomeEffect.OpenLowStock
    }

    private fun observe() {
        _state.update { it.copy(loadFailed = false) }
        listeners.listen("hotelDay") {
            observeHotelDay()
                .catch { _state.update { it.copy(loadFailed = true) } }
                .collect { sources -> _state.update { it.copy(sources = sources, loadFailed = false) } }
        }
    }

    // While it reads again, the figures of the last time stay on screen instead of a loading sign.
    private fun loadMoney(showLoading: Boolean) {
        if (moneyJob?.isActive == true) return
        if (showLoading) _state.update { it.copy(money = MoneyLoad.Loading) }
        moneyJob = viewModelScope.launch {
            val result = loadDayMoney()
            _state.update { state ->
                state.copy(
                    money = result.fold(
                        onSuccess = { MoneyLoad.Loaded(it) },
                        // A failed reading after a good one keeps the good one.
                        onFailure = { (state.money as? MoneyLoad.Loaded) ?: MoneyLoad.Failed },
                    ),
                )
            }
        }
    }
}
