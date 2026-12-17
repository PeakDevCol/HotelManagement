package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.EmployeeError
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.toEmployee
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveEmployeeDirectoryUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.SyncEmployeeDirectoryUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.employee
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** RNF-12 with decision 3A of the reads plan: one document with every employee. */
class EmployeeDirectoryUseCasesTest {
    private val admin = employee("admin", "Juan Felipe", type = UserType.ADMIN).copy(area = UserArea.MANAGEMENT)
    private val waiter = employee("waiter", "ana Gómez")
    private val users = FakeUserRepository(admin, waiter)
    private val sync = SyncEmployeeDirectoryUseCase(users)

    @Test
    fun theDirectoryListsEveryEmployeeByNameAlsoTheInactiveOnes() = runTest {
        users.save(employee("old", "Zoila Pérez").copy(active = false))

        val directory = ObserveEmployeeDirectoryUseCase(users)().first()

        assertEquals(listOf("ana Gómez", "Juan Felipe", "Zoila Pérez"), directory.map { it.fullName })
        assertEquals(employee("old", "Zoila Pérez").copy(active = false).toEmployee(), directory.last())
    }

    @Test
    fun aMissingDirectoryIsWrittenWholeFromTheProfiles() = runTest {
        users.storedDirectory = null

        assertTrue(sync(listOf(admin, waiter)).isSuccess)

        assertEquals(listOf(listOf(admin.toEmployee(), waiter.toEmployee())), users.replacedDirectories)
    }

    @Test
    fun aDirectoryThatAgreesWithTheProfilesIsNotWrittenAgain() = runTest {
        users.storedDirectory = listOf(waiter.toEmployee(), admin.toEmployee())

        assertTrue(sync(listOf(admin, waiter)).isSuccess)

        assertTrue(users.replacedDirectories.isEmpty())
    }

    @Test
    fun aDirectoryThatDisagreesWithTheProfilesIsWrittenAgain() = runTest {
        users.storedDirectory = listOf(admin.toEmployee(), waiter.copy(fullName = "Ana").toEmployee())

        sync(listOf(admin, waiter))

        assertEquals(listOf(admin.toEmployee(), waiter.toEmployee()), users.storedDirectory)
    }

    @Test
    fun withoutConnectionTheDirectoryIsLeftAsItIs() = runTest {
        users.writeFailure = EmployeeError.Network

        assertEquals(EmployeeError.Network, sync(listOf(admin, waiter)).exceptionOrNull())
        assertTrue(users.replacedDirectories.isEmpty())
    }
}
