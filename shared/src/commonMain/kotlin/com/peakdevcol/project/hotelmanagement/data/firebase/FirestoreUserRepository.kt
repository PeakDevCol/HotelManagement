package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.UserDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toDirectoryEntryWriteDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewUserDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toUser
import com.peakdevcol.project.hotelmanagement.domain.model.EmployeeError
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.repository.UserRepository
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.FirestoreExceptionCode
import dev.gitlive.firebase.firestore.Transaction
import dev.gitlive.firebase.firestore.code
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

internal class FirestoreUserRepository(
    private val firestore: Lazy<FirebaseFirestore>,
) : UserRepository {

    override fun observeUser(userId: String): Flow<User?> =
        firestore.value
            .collection(FirestorePaths.USERS)
            .document(userId)
            .snapshots
            .map { snapshot -> if (snapshot.exists) snapshot.data<UserDto>().toUser(userId) else null }

    override fun observeEmployees(): Flow<List<User>> =
        firestore.value
            .collection(FirestorePaths.USERS)
            .snapshots
            .map { employees -> employees.documents.mapNotNull { it.data<UserDto>().toUser(it.id) } }

    override suspend fun createProfile(user: User, createdBy: String): Result<Unit> = write {
        withDirectoryEntryOf(user) { set(users.document(user.id), user.toNewUserDto(createdBy)) }
    }

    // Only what an administrator may change is written: the email, who created the employee and when stay as they are.
    override suspend fun updateProfile(user: User): Result<Unit> = write {
        withDirectoryEntryOf(user) {
            update(
                users.document(user.id),
                "fullName" to user.fullName,
                "type" to user.type.code(),
                "area" to user.area.code(),
                "active" to user.active,
            )
        }
    }

    // The profile and its entry in the directory change together, so they never disagree (RNF-12).
    // While the directory does not exist, an entry alone would hide everyone else: the screen of the
    // employees writes it whole first (decision 3A of the reads plan).
    private suspend fun withDirectoryEntryOf(user: User, changeProfile: Transaction.() -> Unit) {
        firestore.value.runTransaction {
            val directoryExists = get(directory).exists
            changeProfile()
            if (directoryExists) set(directory, user.toDirectoryEntryWriteDto(), merge = true)
        }
    }

    private val users get() = firestore.value.collection(FirestorePaths.USERS)
    private val directory get() = firestore.value.collection(FirestorePaths.SETTINGS).document(SettingsDocuments.EMPLOYEE_DIRECTORY)

    // Managing employees is done with connection: a change that only stays on the device could
    // leave a deactivated employee with access, so no answer from the server is a failure (RF-EMP-02).
    private suspend fun write(change: suspend () -> Unit): Result<Unit> = try {
        withTimeoutOrNull(SERVER_WAIT) { change() }?.let { Result.success(Unit) } ?: Result.failure(EmployeeError.Network)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val denied = (e as? FirebaseFirestoreException)?.code == FirestoreExceptionCode.PERMISSION_DENIED
        Result.failure(if (denied) EmployeeError.NotAllowed else EmployeeError.Unknown)
    }

    private companion object {
        val SERVER_WAIT = 10.seconds
    }
}
