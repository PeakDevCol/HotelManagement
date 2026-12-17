package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.EmployeeDirectoryDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.UserDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toDirectoryWriteDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toEmployees
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toUser
import com.peakdevcol.project.hotelmanagement.domain.model.Employee
import com.peakdevcol.project.hotelmanagement.domain.model.EmployeeError
import com.peakdevcol.project.hotelmanagement.domain.model.toEmployee
import com.peakdevcol.project.hotelmanagement.domain.repository.EmployeeDirectoryRepository
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.FirestoreExceptionCode
import dev.gitlive.firebase.firestore.Source
import dev.gitlive.firebase.firestore.code
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class FirestoreEmployeeDirectoryRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val serverWait: Duration = 10.seconds,
) : EmployeeDirectoryRepository {

    private val directory get() = firestore.value.collection(FirestorePaths.SETTINGS).document(SettingsDocuments.EMPLOYEE_DIRECTORY)
    private val profiles get() = firestore.value.collection(FirestorePaths.USERS)

    // Until an administrator writes the directory, the profiles are read one by one, as before it existed.
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeDirectory(): Flow<List<Employee>> =
        directory.snapshots
            .map { snapshot -> if (snapshot.exists) snapshot.data<EmployeeDirectoryDto>().toEmployees() else null }
            .distinctUntilChanged()
            .flatMapLatest { employees -> employees?.let(::flowOf) ?: observeProfiles() }

    private fun observeProfiles(): Flow<List<Employee>> =
        profiles.snapshots.map { snapshot -> snapshot.documents.mapNotNull { it.data<UserDto>().toUser(it.id)?.toEmployee() } }

    override suspend fun storedDirectory(): Result<List<Employee>?> = withServer {
        val snapshot = directory.get(Source.SERVER)
        if (snapshot.exists) snapshot.data<EmployeeDirectoryDto>().toEmployees() else null
    }

    // Without merge, so an entry that no longer has a valid profile leaves the directory.
    override suspend fun replace(employees: List<Employee>): Result<Unit> = withServer {
        directory.set(employees.toDirectoryWriteDto())
    }

    private suspend fun <T> withServer(call: suspend () -> T): Result<T> = try {
        withTimeoutOrNull(serverWait) { Result.success(call()) } ?: Result.failure(EmployeeError.Network)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val denied = (e as? FirebaseFirestoreException)?.code == FirestoreExceptionCode.PERMISSION_DENIED
        Result.failure(if (denied) EmployeeError.NotAllowed else EmployeeError.Unknown)
    }
}
