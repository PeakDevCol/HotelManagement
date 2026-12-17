package com.peakdevcol.project.hotelmanagement.fakes

import com.peakdevcol.project.hotelmanagement.domain.model.Employee
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.toEmployee
import com.peakdevcol.project.hotelmanagement.domain.repository.EmployeeDirectoryRepository
import com.peakdevcol.project.hotelmanagement.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * The profiles and the employee directory, which the app keeps in agreement: the directory it
 * emits is always the one of the profiles. [storedDirectory] is the one the server has.
 */
class FakeUserRepository(vararg users: User) : UserRepository, EmployeeDirectoryRepository {
    private val profiles = MutableStateFlow(users.associateBy { it.id })
    var failure: Throwable? = null

    fun save(user: User) {
        profiles.value += user.id to user
    }

    /** Who created each profile, by employee id. */
    val creators = mutableMapOf<String, String>()
    var writeFailure: Throwable? = null

    override suspend fun createProfile(user: User, createdBy: String): Result<Unit> {
        writeFailure?.let { return Result.failure(it) }
        creators[user.id] = createdBy
        save(user)
        return Result.success(Unit)
    }

    override suspend fun updateProfile(user: User): Result<Unit> {
        writeFailure?.let { return Result.failure(it) }
        save(user)
        return Result.success(Unit)
    }

    override fun observeEmployees(): Flow<List<User>> =
        failure?.let { error -> flow { throw error } } ?: profiles.map { it.values.toList() }

    override fun observeUser(userId: String): Flow<User?> =
        failure?.let { error -> flow { throw error } } ?: profiles.map { it[userId] }

    var storedDirectory: List<Employee>? = null
    val replacedDirectories = mutableListOf<List<Employee>>()

    override fun observeDirectory(): Flow<List<Employee>> = observeEmployees().map { profiles -> profiles.map(User::toEmployee) }

    override suspend fun storedDirectory(): Result<List<Employee>?> = writeFailure?.let { Result.failure(it) } ?: Result.success(storedDirectory)

    override suspend fun replace(employees: List<Employee>): Result<Unit> {
        writeFailure?.let { return Result.failure(it) }
        replacedDirectories += employees
        storedDirectory = employees
        return Result.success(Unit)
    }
}
