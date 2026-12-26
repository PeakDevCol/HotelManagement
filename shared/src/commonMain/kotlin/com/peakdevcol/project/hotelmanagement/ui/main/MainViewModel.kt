package com.peakdevcol.project.hotelmanagement.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.Access
import com.peakdevcol.project.hotelmanagement.domain.model.AppEnvironment
import com.peakdevcol.project.hotelmanagement.domain.model.AppNavigation
import com.peakdevcol.project.hotelmanagement.domain.model.AppSection
import com.peakdevcol.project.hotelmanagement.domain.model.PendingAddition
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAlerts
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.navigationFor
import com.peakdevcol.project.hotelmanagement.domain.usecase.DismissRejectedAdditionsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LogOutOutcome
import com.peakdevcol.project.hotelmanagement.domain.usecase.LogOutUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveAccessUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveLowStockUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObservePendingOrderCountUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRejectedAdditionsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTaskAlertsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReconcilePendingAdditionsUseCase
import com.peakdevcol.project.hotelmanagement.ui.ScreenListeners
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LogOutDialog {
    Confirmation,

    /** RF-AUTH-03: there are orders waiting to be sent, so logging out is not allowed. */
    PendingOrders,
}

/** What every screen of a logged-in employee shares: the navigation, the session and the warnings. */
data class MainState(
    /** Null until the profile of the logged-in employee is read. */
    val employee: User? = null,
    /** RF-AUTH-05 and RF-EMP-05: the sections the role allows, and the ones of the area first. */
    val navigation: AppNavigation? = null,
    val pendingOrderCount: Int = 0,
    val logOutDialog: LogOutDialog? = null,
    /** RF-CUR-13: products added without connection that the server did not accept. */
    val rejectedAdditions: List<PendingAddition> = emptyList(),
    /** RF-MAN-02 with decisions 4A and 7A of the second PR of M14. */
    val taskAlerts: TaskAlerts = TaskAlerts(),
    /** RF-INV-10: the products with low stock, only for administrators (decision 4). */
    val lowStockCount: Int = 0,
    /** RNF-19: shown next to the version, so a tester knows which data they are touching. */
    val environment: AppEnvironment = AppEnvironment.Production,
) {
    /** How many items each section of the navigation shows on its icon. */
    fun badgeOf(section: AppSection): Int = when (section) {
        AppSection.ORDERS -> pendingOrderCount
        AppSection.TASKS -> taskAlerts.needingAttention
        AppSection.INVENTORY -> lowStockCount
        else -> 0
    }

    /** RF-MAN-02: the counter of "Tareas" is red while an urgent task has not been started. */
    fun isBadgeUrgent(section: AppSection): Boolean = section == AppSection.TASKS && taskAlerts.urgentNotStarted > 0
}

sealed interface MainIntent {
    data object LogOutClick : MainIntent
    data object LogOutConfirm : MainIntent
    data object LogOutDialogDismiss : MainIntent
    data object RejectedAdditionsRead : MainIntent
}

class MainViewModel(
    environment: AppEnvironment,
    observePendingOrderCount: ObservePendingOrderCountUseCase,
    observeAccess: ObserveAccessUseCase,
    observeRejectedAdditions: ObserveRejectedAdditionsUseCase,
    reconcilePendingAdditions: ReconcilePendingAdditionsUseCase,
    private val dismissRejectedAdditions: DismissRejectedAdditionsUseCase,
    private val logOut: LogOutUseCase,
    observeTaskAlerts: ObserveTaskAlertsUseCase,
    observeLowStock: ObserveLowStockUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(MainState(environment = environment))
    val state: StateFlow<MainState> = _state.asStateFlow()
    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)

    init {
        listeners.listen("pendingOrderCount") {
            // Without the count the app still works; logging out checks the pending orders again.
            observePendingOrderCount()
                .catch { emit(0) }
                .collect { count -> _state.update { it.copy(pendingOrderCount = count) } }
        }
    }

    init {
        // This is what opens after starting the app, so this is where it finds out what the server
        // did with the products that were added without connection.
        viewModelScope.launch { runCatching { reconcilePendingAdditions() } }
        listeners.listen("access") {
            observeAccess()
                .catch { emit(Access.Denied) }
                .collect { access ->
                    val employee = (access as? Access.Granted)?.user
                    _state.update { it.copy(employee = employee, navigation = employee?.let(::navigationFor)) }
                }
        }
        listeners.listen("taskAlerts") {
            // Without the alerts the app still works: the list of tasks shows them too.
            observeTaskAlerts()
                .catch { emit(TaskAlerts()) }
                .collect { alerts -> _state.update { it.copy(taskAlerts = alerts) } }
        }
        listeners.listen("lowStock") {
            // Without the count the app still works: the inventory shows the low stock too.
            observeLowStock()
                .catch { emit(emptyList()) }
                .collect { products -> _state.update { it.copy(lowStockCount = products.size) } }
        }
        listeners.listen("rejectedAdditions") {
            observeRejectedAdditions()
                .catch { emit(emptyList()) }
                .collect { rejected -> _state.update { it.copy(rejectedAdditions = rejected) } }
        }
    }

    fun onIntent(intent: MainIntent) {
        when (intent) {
            MainIntent.LogOutClick -> askBeforeLoggingOut()
            MainIntent.LogOutConfirm -> confirmLogOut()
            MainIntent.LogOutDialogDismiss -> _state.update { it.copy(logOutDialog = null) }
            MainIntent.RejectedAdditionsRead -> viewModelScope.launch {
                dismissRejectedAdditions(_state.value.rejectedAdditions)
            }
        }
    }

    private fun askBeforeLoggingOut() = _state.update { state ->
        val dialog = if (state.pendingOrderCount > 0) LogOutDialog.PendingOrders else LogOutDialog.Confirmation
        state.copy(logOutDialog = dialog)
    }

    /** On success the session change takes the app back to the login. */
    private fun confirmLogOut() {
        viewModelScope.launch {
            val dialog = when (logOut()) {
                LogOutOutcome.LOGGED_OUT -> null
                LogOutOutcome.BLOCKED_BY_PENDING_ORDERS -> LogOutDialog.PendingOrders
            }
            _state.update { it.copy(logOutDialog = dialog) }
        }
    }
}
