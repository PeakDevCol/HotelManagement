package com.peakdevcol.project.hotelmanagement.domain.repository

import com.peakdevcol.project.hotelmanagement.domain.model.Employee
import kotlinx.coroutines.flow.Flow

/**
 * RNF-12 with decision 3A of the reads plan: the names, roles and areas of every employee in a
 * single document, so the app reads one document instead of one per employee. The administrators
 * write it together with each profile (UserRepository).
 */
interface EmployeeDirectoryRepository {
    /**
     * Emits every employee with a valid profile, active or not, and the changes. While the directory
     * does not exist yet, it emits them from the profiles, as before it existed.
     */
    fun observeDirectory(): Flow<List<Employee>>

    /** The directory as the server has it, or null while it does not exist. */
    suspend fun storedDirectory(): Result<List<Employee>?>

    /** Replaces the whole directory with [employees]. Only an administrator, with connection. */
    suspend fun replace(employees: List<Employee>): Result<Unit>
}
