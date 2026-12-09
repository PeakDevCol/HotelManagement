package com.peakdevcol.project.hotelmanagement.data

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.UserDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewUserDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toUser
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import dev.gitlive.firebase.firestore.Timestamp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UserDtoTest {
    private val dto = UserDto(
        fullName = "Ana Gómez",
        email = "ana@hotel.co",
        type = "admin",
        area = "housekeeping",
        active = true,
    )

    @Test
    fun readsTheRoleAndTheAreaFromTheLowercaseCodesOfThePrd() {
        val expected = User(
            id = "uid-1",
            fullName = "Ana Gómez",
            email = "ana@hotel.co",
            type = UserType.ADMIN,
            area = UserArea.HOUSEKEEPING,
            active = true,
        )

        assertEquals(expected, dto.toUser("uid-1"))
    }

    @Test
    fun aProfileWithAnUnknownRoleOrAreaIsNotValid() {
        assertNull(dto.copy(type = "owner").toUser("uid-1"))
        // Decision 1A of 2026-12-09: reception stopped being a role; it is an area.
        assertNull(dto.copy(type = "reception").toUser("uid-1"))
        assertNull(dto.copy(area = "").toUser("uid-1"))
    }

    @Test
    fun aProfileWithoutTheActiveFieldIsInactive() {
        val incomplete = UserDto(fullName = "Ana Gómez", email = "ana@hotel.co", type = "basic", area = "service")

        assertEquals(false, incomplete.toUser("uid-1")?.active)
    }

    @Test
    fun aNewEmployeeIsStoredWithWhoCreatedItAndTheServerDate() {
        val employee = User("uid-2", "Luis Pérez", "luis@hotel.co", UserType.BASIC, UserArea.MAINTENANCE, active = true)

        val stored = employee.toNewUserDto(createdBy = "admin")

        assertEquals("basic" to "maintenance", stored.type to stored.area)
        assertEquals("admin", stored.createdBy)
        assertEquals(Timestamp.ServerTimestamp, stored.createdAt)
        assertEquals(employee, UserDto(stored.fullName, stored.email, stored.type, stored.area, stored.active).toUser("uid-2"))
    }
}
