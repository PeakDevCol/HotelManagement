package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.model.Employee
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.toEmployee
import com.peakdevcol.project.hotelmanagement.domain.repository.EmployeeDirectoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Every employee of the directory, active or not, by name (RNF-12). */
class ObserveEmployeeDirectoryUseCase(
    private val employeeDirectoryRepository: EmployeeDirectoryRepository,
) {
    operator fun invoke(): Flow<List<Employee>> =
        employeeDirectoryRepository.observeDirectory().map { employees -> employees.sortedBy { it.fullName.lowercase() } }
}

/**
 * Decision 3A of the reads plan: the administration of employees, which reads every profile anyway,
 * writes the whole directory when it does not exist yet or when it disagrees with the profiles.
 * It writes nothing while they agree.
 */
class SyncEmployeeDirectoryUseCase(
    private val employeeDirectoryRepository: EmployeeDirectoryRepository,
) {
    suspend operator fun invoke(profiles: List<User>): Result<Unit> {
        val stored = employeeDirectoryRepository.storedDirectory().getOrElse { return Result.failure(it) }
        val expected = profiles.map(User::toEmployee)
        if (stored != null && stored.toSet() == expected.toSet()) return Result.success(Unit)
        return employeeDirectoryRepository.replace(expected)
    }
}
