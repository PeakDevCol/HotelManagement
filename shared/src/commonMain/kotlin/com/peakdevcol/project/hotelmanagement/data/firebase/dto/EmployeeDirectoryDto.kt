package com.peakdevcol.project.hotelmanagement.data.firebase.dto

import com.peakdevcol.project.hotelmanagement.domain.model.Employee
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import dev.gitlive.firebase.firestore.BaseTimestamp
import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable

/** `Settings/employees`: one entry per employee, by uid. A missing field makes that entry invalid. */
@Serializable
internal data class EmployeeDirectoryDto(
    val employees: Map<String, DirectoryEntryDto> = emptyMap(),
)

@Serializable
internal data class DirectoryEntryDto(
    val fullName: String = "",
    val type: String = "",
    val area: String = "",
    val active: Boolean = false,
)

/** The directory as it is written: the rules check the time of the server. */
@Serializable
internal data class EmployeeDirectoryWriteDto(
    val employees: Map<String, DirectoryEntryDto>,
    val updatedAt: BaseTimestamp = Timestamp.ServerTimestamp,
)

internal fun Employee.toDirectoryEntryDto() = DirectoryEntryDto(fullName = fullName, type = type.code(), area = area.code(), active = active)

internal fun User.toDirectoryEntryDto() = DirectoryEntryDto(fullName = fullName, type = type.code(), area = area.code(), active = active)

internal fun List<Employee>.toDirectoryWriteDto() = EmployeeDirectoryWriteDto(associate { it.id to it.toDirectoryEntryDto() })

/** Writing one entry with merge leaves the others as they are. */
internal fun User.toDirectoryEntryWriteDto() = EmployeeDirectoryWriteDto(mapOf(id to toDirectoryEntryDto()))

/** Leaves out an entry whose role or area is not one of section 8 of the PRD, like a profile. */
internal fun EmployeeDirectoryDto.toEmployees(): List<Employee> = employees.mapNotNull { (id, entry) ->
    val type = UserType.entries.firstOrNull { it.code() == entry.type } ?: return@mapNotNull null
    val area = UserArea.entries.firstOrNull { it.code() == entry.area } ?: return@mapNotNull null
    Employee(id = id, fullName = entry.fullName, type = type, area = area, active = entry.active)
}
