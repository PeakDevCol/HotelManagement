package com.peakdevcol.project.hotelmanagement.data

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.ReservationDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.ReservationNightDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.RoomNightDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toEvent
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toGuest
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toReservation
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toRoomNight
import com.peakdevcol.project.hotelmanagement.domain.model.DocumentType
import com.peakdevcol.project.hotelmanagement.domain.model.Guest
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEvent
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationSnapshot
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationSource
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.fakes.day
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import dev.gitlive.firebase.firestore.Timestamp
import com.peakdevcol.project.hotelmanagement.domain.model.StayCompanion
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toFields
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The fields and values of section 8 of the PRD, which the rules check (M11). */
class ReservationDtoTest {
    @Test
    fun aNewGuestIsStoredWithItsSearchKeysSignedAndWithoutAuthorizationYet() {
        val guest = Guest(id = "g", fullName = "Ana Rojas", phone = "3001234567", documentType = DocumentType.PASSPORT, documentNumber = "AB123")

        val dto = guest.toNewDto(createdBy = "reception")

        assertEquals("passport", dto.documentType)
        assertEquals("reception", dto.createdBy)
        assertEquals(Timestamp.ServerTimestamp, dto.createdAt)
        assertNull(dto.dataConsentAt)
        assertTrue("roj" in dto.searchKeys && "ab123" in dto.searchKeys)
        assertEquals(guest, dto.toGuest("g"))
    }

    @Test
    fun aNewReservationIsStoredConfirmedWithItsDaysAsTextAndItsTotal() {
        val made = reservation("r1", roomId = "r-204", checkIn = "2026-11-30", checkOut = "2026-12-02", rate = 250_000).copy(createdBy = "reception")

        val dto = made.toNewDto()

        assertEquals("2026-11-30", dto.checkInDate)
        assertEquals("2026-12-02", dto.checkOutDate)
        assertEquals(listOf(250_000L, 250_000L), dto.nightlyRates)
        assertEquals(500_000, dto.total)
        assertEquals(0, dto.paidAmount)
        assertEquals("phone", dto.source)
        assertEquals("confirmed", dto.state)
        assertEquals(Timestamp.ServerTimestamp, dto.createdAt)
        assertEquals(made, dto.copy(createdAt = null).toReservation("r1"))
    }

    @Test
    fun aWalkInIsStoredCheckedInWithItsCompanionsAndTheArrivalOfTheServer() {
        val companions = listOf(
            StayCompanion("Juan Rojas", adult = true, documentType = DocumentType.CC, documentNumber = "79111222"),
            StayCompanion("Sofía Rojas", adult = false),
        )
        val made = reservation("r1", roomId = "r-204", checkIn = "2026-11-22", checkOut = "2026-11-23")
            .copy(state = ReservationState.CHECKED_IN, companions = companions, checkedInBy = "reception")

        val dto = made.toNewDto()

        assertEquals("checked_in", dto.state)
        assertEquals(Timestamp.ServerTimestamp, dto.checkedInAt)
        assertEquals("cc", dto.companions.first().documentType)
        assertEquals(made, dto.copy(createdAt = null, checkedInAt = null).toReservation("r1"))
        assertNull(reservation("r2", roomId = "r-204", checkIn = "2026-11-22", checkOut = "2026-11-23").toNewDto().checkedInAt, "a reservation arrives later")
    }

    @Test
    fun aCompanionGoesAsAMapInsideTheUpdateOfTheCheckIn() {
        val fields = StayCompanion("Sofía Rojas", adult = false).toFields()

        assertEquals(mapOf("fullName" to "Sofía Rojas", "adult" to false, "documentType" to null, "documentNumber" to null), fields)
    }

    @Test
    fun theCodesOfSectionEightAreReadBack() {
        val dto = ReservationDto(checkInDate = "2026-11-30", checkOutDate = "2026-12-01", source = "whatsapp", state = "checked_in")

        val read = dto.toReservation("r1")!!

        assertEquals(ReservationSource.WHATSAPP, read.source)
        assertEquals(ReservationState.CHECKED_IN, read.state)
        assertEquals(ReservationState.NO_SHOW, dto.copy(state = "no_show").toReservation("r1")!!.state)
        assertEquals("checked_in", ReservationEventType.CHECKED_IN.code())
        assertNull(dto.copy(checkInDate = "30/11/2026").toReservation("r1"), "wrong days never become wrong nights")
    }

    @Test
    fun aNightIsStoredWithItsRoomItsDayAndItsReservation() {
        val night = reservation("r1", roomId = "r-204", checkIn = "2026-11-30", checkOut = "2026-12-01").roomNights.single()

        assertEquals(ReservationNightDto(roomId = "r-204", date = "2026-11-30", reservationId = "r1", arrival = true), night.toDto())
        assertEquals(night, RoomNightDto(roomId = "r-204", date = "2026-11-30", reservationId = "r1", arrival = true).toRoomNight())
        assertEquals(day("2026-11-30"), night.date)
    }

    // Bug of 2026-12-12: the nights of a reservation went with `blockId` null, the rules took them
    // for nights of a block and every reservation and check-in was rejected. The rules accept only these fields.
    @Test
    fun aNightOfAReservationWritesOnlyTheFieldsTheRulesAccept() {
        val descriptor = ReservationNightDto.serializer().descriptor

        assertEquals(listOf("roomId", "date", "reservationId", "arrival"), List(descriptor.elementsCount) { descriptor.getElementName(it) })
    }
}

/** Decision 1A of the second PR of M11: the history of a reservation, as the rules check it. */
class ReservationEventDtoTest {
    @Test
    fun aModificationKeepsWhatTheReservationWasAndBecame() {
        val before = reservation("r1", roomId = "r-204", checkIn = "2026-11-30", checkOut = "2026-12-02")
        val after = before.copy(roomNumber = 305, adults = 1)
        val event = ReservationEvent(
            id = "e1",
            type = ReservationEventType.MODIFIED,
            by = "reception",
            before = ReservationSnapshot(before.stay, 204, 2, 0, 250_000, 500_000, ReservationSource.PHONE, ""),
            after = ReservationSnapshot(after.stay, 305, 1, 0, 250_000, 500_000, ReservationSource.PHONE, ""),
        )

        val dto = event.toNewDto()

        assertEquals("modified", dto.type)
        assertEquals(Timestamp.ServerTimestamp, dto.at)
        assertEquals("2026-11-30", dto.before?.checkInDate)
        assertEquals(305, dto.after?.roomNumber)
        assertEquals(event, dto.copy(at = null).toEvent("e1"))
    }

    @Test
    fun aPaymentEventKeepsItsAmountAndMethodAndTheReservationWhatWasPaid() {
        val event = ReservationEvent(id = "p1", type = ReservationEventType.PAYMENT, by = "reception", amount = 100_000, method = PaymentMethod.CASH)

        val dto = event.toNewDto()

        assertEquals("payment", dto.type)
        assertEquals("cash", dto.method)
        assertEquals(event, dto.copy(at = null).toEvent("p1"))
        val paid = reservation("r1", roomId = "r-204", checkIn = "2026-11-22", checkOut = "2026-11-23").copy(paidAmount = 100_000, paidTaxAmount = 15_966)
        assertEquals(paid, paid.toNewDto().copy(createdAt = null).toReservation("r1"))
    }

    @Test
    fun aStayCheckedOutReadsBackWhoAndWhenAndTheNewEventsHaveTheirCodes() {
        val dto = ReservationDto(checkInDate = "2026-11-22", checkOutDate = "2026-11-23", state = "checked_out", checkedOutBy = "reception",
            checkedOutAt = Timestamp(1_795_000_000, 0))

        val read = dto.toReservation("r1")!!

        assertEquals(ReservationState.CHECKED_OUT, read.state)
        assertEquals("reception", read.checkedOutBy)
        assertEquals(1_795_000_000, read.checkedOutAt?.epochSeconds)
        assertEquals("checked_out", ReservationEventType.CHECKED_OUT.code())
        assertEquals("refund", ReservationEventType.REFUND.code())
    }
}
