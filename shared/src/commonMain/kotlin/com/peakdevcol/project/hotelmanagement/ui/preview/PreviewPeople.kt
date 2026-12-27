package com.peakdevcol.project.hotelmanagement.ui.preview

import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.DocumentType
import com.peakdevcol.project.hotelmanagement.domain.model.Guest
import com.peakdevcol.project.hotelmanagement.domain.model.User
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import kotlin.time.Instant

/** The day of every preview: Saturday, December 26, 2026, at 11:00 a. m. in Colombia. */
internal val previewToday = CalendarDate(2026, 12, 26)
internal val previewNow = Instant.parse("2026-12-26T16:00:00Z")

/** Made-up employees and guests: none is a person of the hotel. */
internal object PreviewPeople {
    val admin = user("laura", "Laura Méndez", UserType.ADMIN, UserArea.MANAGEMENT)
    val receptionist = user("sofia", "Sofía Ruiz", area = UserArea.RECEPTION)
    val waiter = user("andres", "Andrés Gómez", area = UserArea.SERVICE)
    val housekeeper = user("rosa", "Rosa Díaz", area = UserArea.HOUSEKEEPING)
    val technician = user("carlos", "Carlos Pérez", area = UserArea.MAINTENANCE)
    val employees = listOf(admin, receptionist, waiter, housekeeper, technician)

    val guest = Guest(
        id = "marta",
        fullName = "Marta Lucía Peña",
        phone = "300 000 0000",
        documentType = DocumentType.CC,
        documentNumber = "1000000000",
    )

    private fun user(id: String, fullName: String, type: UserType = UserType.BASIC, area: UserArea) =
        User(id = id, fullName = fullName, email = "$id@example.com", type = type, area = area, active = true)
}
