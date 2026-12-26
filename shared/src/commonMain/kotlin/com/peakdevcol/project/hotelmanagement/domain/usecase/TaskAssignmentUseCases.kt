package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.repository.EmployeeDirectoryRepository
import com.peakdevcol.project.hotelmanagement.domain.model.AttendanceRecord
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_PROVIDER_NAME_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.PROVIDER_PHONE_DIGITS
import com.peakdevcol.project.hotelmanagement.domain.model.RoomTask
import com.peakdevcol.project.hotelmanagement.domain.model.SectionAccess
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAction
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAlerts
import com.peakdevcol.project.hotelmanagement.domain.model.TaskAssignee
import com.peakdevcol.project.hotelmanagement.domain.model.TaskError
import com.peakdevcol.project.hotelmanagement.domain.model.TaskBoard
import com.peakdevcol.project.hotelmanagement.domain.model.TaskKind
import com.peakdevcol.project.hotelmanagement.domain.model.TaskLoad
import com.peakdevcol.project.hotelmanagement.domain.model.TaskProvider
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TaskStep
import com.peakdevcol.project.hotelmanagement.domain.model.Employee
import com.peakdevcol.project.hotelmanagement.domain.model.assignee
import com.peakdevcol.project.hotelmanagement.domain.model.canBeAssigned
import com.peakdevcol.project.hotelmanagement.domain.model.forgottenAt
import com.peakdevcol.project.hotelmanagement.domain.repository.AuthRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.SettingsRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.TeamAttendanceRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.UserRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Instant

/** Who a task can go to, with whether they have an entry marked now (RF-ASI-09). */
data class AssigneeOption(val employee: Employee, val onShift: Boolean)

/** An [option] with the tasks they already have. */
data class RankedAssignee(val option: AssigneeOption, val load: TaskLoad)

/**
 * RF-TAR-02 with the redesign of 2026-12-26: first who is on shift and free, then who is on shift
 * with fewer tasks, and at the end who is not on shift. It counts on the tasks of [board], so it
 * reads nothing else (RNF-12).
 */
fun List<AssigneeOption>.rankedBy(board: TaskBoard): List<RankedAssignee> =
    map { RankedAssignee(it, board.loadOf(it.employee.id)) }
        .sortedWith(compareBy({ !it.option.onShift }, { it.load.total }, { it.load.inProgress }, { it.option.employee.fullName.lowercase() }))

/**
 * RF-TAR-02 with decision 1A of the second PR of M14: the active basic employees of the area of the
 * task, the ones on shift first and then by name. Only reception and the administrators read who
 * is on shift.
 */
class ObserveAssigneesUseCase(
    private val employeeDirectoryRepository: EmployeeDirectoryRepository,
    private val teamAttendanceRepository: TeamAttendanceRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock = Clock.System,
) {
    operator fun invoke(kind: TaskKind): Flow<List<AssigneeOption>> =
        combine(employeeDirectoryRepository.observeDirectory(), teamAttendanceRepository.observeOpenEntries(), settingsRepository.observeSettings()) { employees, entries, settings ->
            val now = clock.now()
            val onShift = entries.filter { it.isWorkingAt(now, settings.maxOpenEntryHours) }.map { it.employeeId }.toSet()
            employees
                .filter { it.canBeAssigned(kind) }
                .map { AssigneeOption(it, onShift = it.id in onShift) }
                .sortedWith(compareBy({ !it.onShift }, { it.employee.fullName.lowercase() }))
        }

    // RF-ASI-06: an entry open for too long is a forgotten exit, not someone at work.
    private fun AttendanceRecord.isWorkingAt(now: Instant, maxOpenEntryHours: Int): Boolean =
        isOpen && now < forgottenAt(maxOpenEntryHours)
}

/** What reception or an administrator chose in the form: an employee, a provider with its data, or nobody. */
sealed interface AssignChoice {
    data class Employee(val employeeId: String) : AssignChoice
    data class Provider(val name: String, val phone: String) : AssignChoice
    data object Nobody : AssignChoice
}

/**
 * RF-TAR-02 and RF-MAN-04 with decisions 1A to 3A of the second PR of M14: reception or an
 * administrator gives an open task to an employee of its area, to a provider with name and phone,
 * or leaves it free. A task in progress goes back to pending in its new hands. It needs connection.
 */
class AssignTaskUseCase(
    private val stepRunner: TaskStepRunner,
    private val employeeDirectoryRepository: EmployeeDirectoryRepository,
) {
    suspend operator fun invoke(task: RoomTask, choice: AssignChoice): Result<Unit> {
        val assignee = assigneeOf(choice, task.kind).getOrElse { return Result.failure(it) }
        // Assigning a task to who already has it changes nothing, so nothing is written.
        if (assignee == task.assignee && task.state == TaskState.PENDING) return Result.success(Unit)
        return stepRunner.run(task, TaskAction.ASSIGN) { event ->
            val signed = when (assignee) {
                is TaskAssignee.Employee -> event.copy(assignedTo = assignee.employeeId)
                is TaskAssignee.Provider -> event.copy(providerName = assignee.provider.name)
                TaskAssignee.Nobody -> event
            }
            TaskStep.Assign(signed, assignee)
        }
    }

    private suspend fun assigneeOf(choice: AssignChoice, kind: TaskKind): Result<TaskAssignee> = when (choice) {
        is AssignChoice.Employee -> {
            val employee = employeeDirectoryRepository.observeDirectory().first().firstOrNull { it.id == choice.employeeId }
            if (employee != null && employee.canBeAssigned(kind)) Result.success(TaskAssignee.Employee(employee.id)) else Result.failure(TaskError.InvalidAssignee)
        }
        is AssignChoice.Provider -> {
            val name = choice.name.trim().take(MAX_PROVIDER_NAME_LENGTH)
            val phone = choice.phone.filter(Char::isDigit)
            when {
                name.isEmpty() -> Result.failure(TaskError.BlankProviderName)
                phone.length !in PROVIDER_PHONE_DIGITS -> Result.failure(TaskError.InvalidProviderPhone)
                else -> Result.success(TaskAssignee.Provider(TaskProvider(name, phone)))
            }
        }
        AssignChoice.Nobody -> Result.success(TaskAssignee.Nobody)
    }
}

/**
 * RF-MAN-02 with decisions 4A and 7A of the second PR of M14: what the navigation warns each
 * employee about. Only those who reach the tasks listen to them (RNF-12).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveTaskAlertsUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val observeTaskBoard: ObserveTaskBoardUseCase,
) {
    operator fun invoke(): Flow<TaskAlerts> {
        val userId = authRepository.currentUserId() ?: return flowOf(TaskAlerts())
        return userRepository.observeUser(userId)
            .map { user -> user != null && user.active && SectionAccess.ROOM_TASKS.allows(user) }
            .distinctUntilChanged()
            .flatMapLatest { reaches -> if (reaches) observeTaskBoard().map { it.alerts } else flowOf(TaskAlerts()) }
            .distinctUntilChanged()
    }
}
