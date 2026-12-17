package com.peakdevcol.project.hotelmanagement.data

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.DirectoryEntryDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.EmployeeDirectoryDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toDirectoryEntryWriteDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toDirectoryWriteDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toEmployees
import com.peakdevcol.project.hotelmanagement.domain.model.Employee
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.fakes.employee
import dev.gitlive.firebase.firestore.Timestamp
import kotlin.test.Test
import kotlin.test.assertEquals

class EmployeeDirectoryDtoTest {
    private val ana = Employee("uid-1", "Ana Gómez", UserType.ADMIN, UserArea.HOUSEKEEPING, active = true)

    @Test
    fun readsEachEntryWithTheCodesOfThePrd() {
        val dto = EmployeeDirectoryDto(mapOf("uid-1" to DirectoryEntryDto("Ana Gómez", "admin", "housekeeping", active = true)))

        assertEquals(listOf(ana), dto.toEmployees())
    }

    @Test
    fun anEntryWithAnUnknownRoleOrAreaIsLeftOut() {
        val dto = EmployeeDirectoryDto(
            mapOf(
                "uid-1" to DirectoryEntryDto("Ana Gómez", "admin", "housekeeping", active = true),
                "uid-2" to DirectoryEntryDto("Luis", "reception", "reception", active = true),
                "uid-3" to DirectoryEntryDto("Rosa", "basic", "kitchen", active = true),
            ),
        )

        assertEquals(listOf(ana), dto.toEmployees())
    }

    @Test
    fun theWholeDirectoryIsWrittenWithTheTimeOfTheServerAndNoEmail() {
        val written = listOf(ana).toDirectoryWriteDto()

        assertEquals(mapOf("uid-1" to DirectoryEntryDto("Ana Gómez", "admin", "housekeeping", active = true)), written.employees)
        assertEquals(Timestamp.ServerTimestamp, written.updatedAt)
    }

    @Test
    fun aProfileWritesOnlyItsOwnEntry() {
        val written = employee("uid-9", "Luis Pérez", area = UserArea.RECEPTION).toDirectoryEntryWriteDto()

        assertEquals(mapOf("uid-9" to DirectoryEntryDto("Luis Pérez", "basic", "reception", active = true)), written.employees)
    }
}
