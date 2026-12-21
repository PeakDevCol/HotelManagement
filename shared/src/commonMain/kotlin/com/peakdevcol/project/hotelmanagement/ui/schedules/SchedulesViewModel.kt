package com.peakdevcol.project.hotelmanagement.ui.schedules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.Employee
import com.peakdevcol.project.hotelmanagement.domain.model.ScheduleError
import com.peakdevcol.project.hotelmanagement.domain.model.Shift
import com.peakdevcol.project.hotelmanagement.domain.model.ShiftDraft
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.operationalDateOf
import com.peakdevcol.project.hotelmanagement.domain.model.shiftAreaFor
import com.peakdevcol.project.hotelmanagement.domain.model.weekStartOf
import com.peakdevcol.project.hotelmanagement.domain.usecase.CopyPreviousWeekUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.DeleteShiftUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveEmployeeDirectoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveScheduleWeekUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SaveShiftUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ScheduleDay
import com.peakdevcol.project.hotelmanagement.ui.ScreenListeners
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

/** The two times of a shift, each chosen in its own dialog. */
enum class ShiftTime { START, END }

/**
 * A shift as it is being written. A null [shiftId] is a new shift, which may go on several [days]
 * at once; a shift that is changed has one. The [area] starts as the usual one of the employee.
 */
data class ShiftForm(
    val shiftId: String? = null,
    val employeeId: String? = null,
    val days: Set<CalendarDate> = emptySet(),
    val startMinutes: Int? = null,
    val endMinutes: Int? = null,
    val area: UserArea? = null,
    val pickingTime: ShiftTime? = null,
    val error: ScheduleError? = null,
) {
    val isNew: Boolean get() = shiftId == null

    fun toDrafts(usualArea: UserArea?): List<ShiftDraft> {
        val storedArea = if (usualArea == null) area else shiftAreaFor(area, usual = usualArea)
        return days.sorted().map { day -> ShiftDraft(employeeId, day, startMinutes, endMinutes, storedArea) }
    }
}

data class SchedulesState(
    /** The Monday of the week shown. */
    val monday: CalendarDate,
    val thisMonday: CalendarDate,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val days: List<ScheduleDay> = emptyList(),
    /** Every employee, for the names; only the active ones get new shifts. */
    val employees: List<Employee> = emptyList(),
    val form: ShiftForm? = null,
    val isConfirmingCopy: Boolean = false,
    val isConfirmingDelete: Boolean = false,
    val isWorking: Boolean = false,
) {
    val activeEmployees: List<Employee> get() = employees.filter { it.active }
    val overlapCount: Int get() = days.sumOf { day -> day.shifts.count { it.overlapsAnother } }
    val isEmpty: Boolean get() = days.all { it.shifts.isEmpty() }

    fun nameOf(employeeId: String): String? = employees.firstOrNull { it.id == employeeId }?.fullName
}

sealed interface SchedulesIntent {
    data object PreviousWeek : SchedulesIntent
    data object NextWeek : SchedulesIntent
    data object ThisWeek : SchedulesIntent
    data object Retry : SchedulesIntent

    /** A new shift, on [day] when it comes from that day of the week. */
    data class NewShift(val day: CalendarDate? = null) : SchedulesIntent
    data class EditShift(val shift: Shift) : SchedulesIntent
    data class SelectEmployee(val employeeId: String) : SchedulesIntent

    /** A new shift adds or takes out the day; a shift that is changed moves to it. */
    data class ToggleDay(val day: CalendarDate) : SchedulesIntent
    data class PickTime(val time: ShiftTime) : SchedulesIntent
    data class TimeChosen(val minuteOfDay: Int) : SchedulesIntent
    data object DismissTime : SchedulesIntent
    data class SelectArea(val area: UserArea) : SchedulesIntent
    data object SaveShift : SchedulesIntent
    data object DeleteShift : SchedulesIntent
    data object ConfirmDelete : SchedulesIntent
    data object CopyPreviousWeek : SchedulesIntent
    data object ConfirmCopy : SchedulesIntent
    data object Dismiss : SchedulesIntent
}

sealed interface SchedulesEffect {
    data object Saved : SchedulesEffect
    data object Deleted : SchedulesEffect
    data class Copied(val count: Int) : SchedulesEffect
    data class Failed(val error: ScheduleError) : SchedulesEffect
}

/** RF-ASI-01: an administrator plans the shifts of the team, week by week. */
class SchedulesViewModel(
    private val observeScheduleWeek: ObserveScheduleWeekUseCase,
    observeEmployees: ObserveEmployeeDirectoryUseCase,
    private val saveShift: SaveShiftUseCase,
    private val deleteShift: DeleteShiftUseCase,
    private val copyPreviousWeek: CopyPreviousWeekUseCase,
    clock: Clock = Clock.System,
) : ViewModel() {

    private val thisMonday = weekStartOf(operationalDateOf(clock.now(), dayStartMinutes = 0))
    private val _state = MutableStateFlow(SchedulesState(monday = thisMonday, thisMonday = thisMonday))
    val state: StateFlow<SchedulesState> = _state.asStateFlow()
    private val listeners = ScreenListeners(viewModelScope, _state.subscriptionCount)

    private val _effects = Channel<SchedulesEffect>(Channel.BUFFERED)
    val effects: Flow<SchedulesEffect> = _effects.receiveAsFlow()

    init {
        listeners.listen("employees") {
            observeEmployees()
                .catch { emit(emptyList()) }
                .collect { employees -> _state.update { it.copy(employees = employees.sortedBy { employee -> employee.fullName.lowercase() }) } }
        }
        listenToWeek()
    }

    fun onIntent(intent: SchedulesIntent) {
        when (intent) {
            SchedulesIntent.PreviousWeek -> showWeek(_state.value.monday.plusDays(-7))
            SchedulesIntent.NextWeek -> showWeek(_state.value.monday.plusDays(7))
            SchedulesIntent.ThisWeek -> showWeek(thisMonday)
            SchedulesIntent.Retry -> showWeek(_state.value.monday)
            is SchedulesIntent.NewShift -> _state.update { it.copy(form = ShiftForm(days = setOfNotNull(intent.day))) }
            is SchedulesIntent.EditShift -> _state.update { it.copy(form = intent.shift.toForm()) }
            is SchedulesIntent.SelectEmployee -> editForm { it.copy(employeeId = intent.employeeId, area = usualAreaOf(intent.employeeId)) }
            is SchedulesIntent.ToggleDay -> editForm { it.withDay(intent.day) }
            is SchedulesIntent.PickTime -> editForm { it.copy(pickingTime = intent.time) }
            is SchedulesIntent.TimeChosen -> editForm { it.withTime(intent.minuteOfDay) }
            SchedulesIntent.DismissTime -> editForm { it.copy(pickingTime = null) }
            is SchedulesIntent.SelectArea -> editForm { it.copy(area = intent.area) }
            SchedulesIntent.SaveShift -> save()
            SchedulesIntent.DeleteShift -> _state.update { if (it.form?.shiftId != null) it.copy(isConfirmingDelete = true) else it }
            SchedulesIntent.ConfirmDelete -> delete()
            SchedulesIntent.CopyPreviousWeek -> _state.update { it.copy(isConfirmingCopy = true) }
            SchedulesIntent.ConfirmCopy -> copy()
            SchedulesIntent.Dismiss -> _state.update { it.copy(form = null, isConfirmingCopy = false, isConfirmingDelete = false) }
        }
    }

    private fun showWeek(monday: CalendarDate) {
        _state.update { it.copy(monday = monday, isLoading = true, loadFailed = false) }
        listenToWeek()
    }

    // The week shown replaces the one before, whose shifts stop being listened to.
    private fun listenToWeek() {
        val monday = _state.value.monday
        listeners.listen("week") {
            observeScheduleWeek(monday)
                .catch { _state.update { it.copy(isLoading = false, loadFailed = true) } }
                .collect { days -> _state.update { it.copy(isLoading = false, loadFailed = false, days = days) } }
        }
    }

    private fun Shift.toForm(): ShiftForm {
        val draft = ShiftDraft.of(this)
        return ShiftForm(
            shiftId = id,
            employeeId = employeeId,
            days = setOf(draft.day),
            startMinutes = draft.startMinutes,
            endMinutes = draft.endMinutes,
            area = area ?: usualAreaOf(employeeId),
        )
    }

    private fun usualAreaOf(employeeId: String?): UserArea? = _state.value.employees.firstOrNull { it.id == employeeId }?.area

    private fun ShiftForm.withDay(day: CalendarDate): ShiftForm = when {
        !isNew -> copy(days = setOf(day))
        day in days -> copy(days = days - day)
        else -> copy(days = days + day)
    }

    private fun ShiftForm.withTime(minuteOfDay: Int): ShiftForm = when (pickingTime) {
        ShiftTime.START -> copy(startMinutes = minuteOfDay, pickingTime = null)
        ShiftTime.END -> copy(endMinutes = minuteOfDay, pickingTime = null)
        null -> this
    }

    private fun editForm(change: (ShiftForm) -> ShiftForm) = _state.update { state ->
        state.form?.let { state.copy(form = change(it).copy(error = null)) } ?: state
    }

    // A wrong field keeps the form open with its error; anything else closes it and says so.
    private fun save() {
        val form = _state.value.form ?: return
        work {
            val error = saveShift(form.shiftId, form.toDrafts(usualAreaOf(form.employeeId))).exceptionOrNull()?.toScheduleError()
            if (error in FORM_ERRORS) {
                _state.update { it.copy(form = it.form?.copy(error = error)) }
                null
            } else {
                _state.update { it.copy(form = null) }
                error?.let { SchedulesEffect.Failed(it) } ?: SchedulesEffect.Saved
            }
        }
    }

    private fun delete() {
        val shiftId = _state.value.form?.shiftId ?: return
        _state.update { it.copy(isConfirmingDelete = false, form = null) }
        work { deleteShift(shiftId).fold({ SchedulesEffect.Deleted }, { SchedulesEffect.Failed(it.toScheduleError()) }) }
    }

    private fun copy() {
        val monday = _state.value.monday
        _state.update { it.copy(isConfirmingCopy = false) }
        work { copyPreviousWeek(monday).fold({ SchedulesEffect.Copied(it) }, { SchedulesEffect.Failed(it.toScheduleError()) }) }
    }

    private fun work(action: suspend () -> SchedulesEffect?) {
        if (_state.value.isWorking) return
        _state.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            val effect = action()
            _state.update { it.copy(isWorking = false) }
            effect?.let { _effects.send(it) }
        }
    }

    private fun Throwable.toScheduleError(): ScheduleError = this as? ScheduleError ?: ScheduleError.Unknown

    private companion object {
        val FORM_ERRORS = setOf(ScheduleError.MissingEmployee, ScheduleError.MissingDay, ScheduleError.InvalidTime, ScheduleError.EmptyShift)
    }
}
