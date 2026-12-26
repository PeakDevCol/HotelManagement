package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.fakes.roomActivity
import com.peakdevcol.project.hotelmanagement.domain.model.CheckInDetails
import com.peakdevcol.project.hotelmanagement.domain.model.CompanionFields
import com.peakdevcol.project.hotelmanagement.domain.model.DocumentType
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationError
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationEventType
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationSource
import com.peakdevcol.project.hotelmanagement.domain.model.ReservationState
import com.peakdevcol.project.hotelmanagement.domain.model.RoomNight
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.Stay
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInPreparer
import com.peakdevcol.project.hotelmanagement.domain.usecase.CheckInUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadCheckInUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveRoomBoardUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ObserveTodayReservationsUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.ReservationRequest
import com.peakdevcol.project.hotelmanagement.domain.usecase.StayPlanner
import com.peakdevcol.project.hotelmanagement.domain.usecase.WalkInUseCase
import com.peakdevcol.project.hotelmanagement.fakes.FakeAuthRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeCheckInRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeGuestRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeReservationRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomTypeRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeTaxRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeUserRepository
import com.peakdevcol.project.hotelmanagement.fakes.clockAt
import com.peakdevcol.project.hotelmanagement.fakes.day
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.guest
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.fakes.room
import com.peakdevcol.project.hotelmanagement.fakes.roomType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import com.peakdevcol.project.hotelmanagement.fakes.FakeRoomBlockRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** RF-EST-01 to RF-EST-04 and RF-HAB-04, with decisions 3A to 6A of M12. */
class CheckInUseCasesTest {
    // 10:00 a. m. of Nov 22 in Colombia.
    private val clock = clockAt("2026-11-22T15:00:00Z")
    private val settings = FakeSettingsRepository()
    private val types = FakeRoomTypeRepository(
        roomType("double", "Doble", capacity = 2, baseRate = 250_000),
        roomType("suite", "Suite", capacity = 4, baseRate = 600_000),
    )
    private val rooms = FakeRoomRepository(
        room("r-204", 204),
        room("r-205", 205).copy(housekeeping = Housekeeping.DIRTY),
        room("r-101", 101, roomTypeId = "suite"),
        room("r-206", 206).copy(occupancy = Occupancy.OCCUPIED, housekeeping = Housekeeping.DIRTY),
    )
    // Ana arrives today in the clean 204 with one more adult; Luis today in the 205, still to be cleaned.
    private val ana = reservation("ana", roomId = "r-204", checkIn = "2026-11-22", checkOut = "2026-11-24", roomNumber = 204)
    private val luis = reservation("luis", roomId = "r-205", checkIn = "2026-11-22", checkOut = "2026-11-24", roomNumber = 205, guestName = "Luis Pérez")
    private val later = reservation("later", roomId = "r-204", checkIn = "2026-11-25", checkOut = "2026-11-26", roomNumber = 204, guestName = "Marta Gómez")
    private val reservations = FakeReservationRepository(ana, luis, later)
    private val guests = FakeGuestRepository(
        guest("guest-ana", "Ana Rojas"),
        guest("guest-luis", "Luis Pérez"),
        guest("guest-marta", "Marta Gómez").copy(documentType = DocumentType.CC, documentNumber = "1020304"),
    )
    private val users = FakeUserRepository(
        employee("admin", "Laura Méndez", UserType.ADMIN),
        employee("reception", "Carlos Gómez", area = UserArea.RECEPTION),
        employee("waiter", "Pedro Ruiz"),
    )
    private val checkIns = FakeCheckInRepository(reservations, rooms, guests)
    private val planner = StayPlanner(rooms, types, FakeTaxRepository(), reservations, settings, clock)

    private fun preparer(userId: String) = CheckInPreparer(FakeAuthRepository(userId), users, guests)

    private fun checkIn(userId: String = "reception") = CheckInUseCase(preparer(userId), guests, rooms, planner, settings, checkIns, clock)

    private fun walkIn(userId: String = "reception") = WalkInUseCase(preparer(userId), planner, settings, checkIns, clock)

    /** Ana with her document and the other adult with his, both authorized. */
    private fun details(
        documentNumber: String = "52.111.222",
        companions: List<CompanionFields> = listOf(CompanionFields(adult = true, fullName = "Juan Rojas", documentType = DocumentType.CC, documentNumber = "79111222")),
        dataConsent: Boolean = true,
        handoverReason: String = "",
    ) = CheckInDetails(DocumentType.CC, documentNumber, "Colombia", companions, dataConsent, handoverReason)

    // ---- RF-EST-01

    @Test
    fun theCheckInOccupiesTheRoomUntilTheDepartureAndRecordsTheAuthorization() = runTest {
        val checkedIn = checkIn()(ana, "r-204", details()).getOrThrow()

        assertEquals(ReservationState.CHECKED_IN, checkedIn.state)
        assertEquals("reception", checkedIn.checkedInBy)
        assertEquals(listOf("Juan Rojas"), checkedIn.companions.map { it.fullName })
        val room = rooms.rooms.value.first { it.id == "r-204" }
        assertEquals(Occupancy.OCCUPIED, room.occupancy)
        assertEquals(day("2026-11-24"), room.expectedCheckOutDate)
        assertEquals("ana", room.stayReservationId)
        val storedGuest = guests.guests.value.first { it.id == "guest-ana" }
        assertEquals("52111222", storedGuest.documentNumber)
        assertNotNull(storedGuest.dataConsentAt)
        val event = reservations.events.getValue("ana").single()
        assertEquals(ReservationEventType.CHECKED_IN, event.type)
        assertNull(event.reason)
        assertNull(event.before, "the room did not change")
    }

    @Test
    fun theCheckInIsOnlyOnTheOperationalDayOfTheArrival() = runTest {
        assertEquals(ReservationError.NotArrivalDay, checkIn()(later, "r-204", details()).exceptionOrNull())
        assertEquals(ReservationError.NotArrivalDay, LoadCheckInUseCase(preparer("reception"), reservations, guests, rooms, settings, clock)("later").exceptionOrNull())
    }

    @Test
    fun onlyReceptionAndTheAdministratorsReceiveGuests() = runTest {
        assertEquals(ReservationError.NotAllowed, checkIn("waiter")(ana, "r-204", details()).exceptionOrNull())
        assertEquals(ReservationState.CONFIRMED, reservations.reservations.value.first { it.id == "ana" }.state)
    }

    @Test
    fun theGuestNeedsADocumentNobodyElseHas() = runTest {
        assertEquals(ReservationError.GuestWithoutDocument, checkIn()(ana, "r-204", details(documentNumber = "")).exceptionOrNull())
        assertEquals(ReservationError.DuplicateDocument, checkIn()(ana, "r-204", details(documentNumber = "1.020.304")).exceptionOrNull())
    }

    @Test
    fun everyCompanionHasANameAndEveryAdultADocument() = runTest {
        val withoutDocument = details(companions = listOf(CompanionFields(adult = true, fullName = "Juan Rojas")))
        assertEquals(ReservationError.IncompleteCompanion(0), checkIn()(ana, "r-204", withoutDocument).exceptionOrNull())
        assertEquals(ReservationError.IncompleteCompanion(0), checkIn()(ana, "r-204", details(companions = emptyList())).exceptionOrNull())
    }

    @Test
    fun theAuthorizationOfTheDataIsRequired() = runTest {
        assertEquals(ReservationError.NoDataConsent, checkIn()(ana, "r-204", details(dataConsent = false)).exceptionOrNull())
    }

    // ---- RF-EST-03

    @Test
    fun aRoomToBeCleanedIsHandedOverOnlyByAnAdministratorWithAReason() = runTest {
        assertEquals(ReservationError.RoomNotReady(RoomStatus.DIRTY), checkIn()(luis, "r-205", details()).exceptionOrNull())
        assertEquals(ReservationError.BlankReason, checkIn("admin")(luis, "r-205", details()).exceptionOrNull())

        checkIn("admin")(luis, "r-205", details(handoverReason = "  Solo falta tender la cama  ")).getOrThrow()

        assertEquals("Solo falta tender la cama", reservations.events.getValue("luis").single().reason)
    }

    @Test
    fun anOccupiedRoomIsNeverHandedOver() = runTest {
        val inOccupied = reservation("pepe", roomId = "r-206", checkIn = "2026-11-22", checkOut = "2026-11-23", roomNumber = 206)
        reservations.reservations.value += inOccupied
        guests.guests.value += guest("guest-pepe", "Pepe Díaz")

        val error = checkIn("admin")(inOccupied, "r-206", details(handoverReason = "urgente")).exceptionOrNull()

        assertEquals(ReservationError.RoomNotReady(RoomStatus.OCCUPIED), error)
    }

    @Test
    fun aRoomNotReadyIsChangedForAnotherOneInTheSameCheckInWithTheRateOfItsType() = runTest {
        rooms.rooms.value += room("r-207", 207, roomTypeId = "suite")

        val moved = checkIn()(luis, "r-207", details()).getOrThrow()

        assertEquals(207, moved.roomNumber)
        assertEquals(listOf(600_000L, 600_000L), moved.nightlyRates)
        assertEquals(listOf("r-207_2026-11-22", "r-207_2026-11-23"), reservations.nights.value.filter { it.reservationId == "luis" }.map { it.id })
        assertEquals(Occupancy.VACANT, rooms.rooms.value.first { it.id == "r-205" }.occupancy)
        val event = reservations.events.getValue("luis").single()
        assertEquals(205, event.before?.roomNumber)
        assertEquals(207, event.after?.roomNumber)
    }

    // ---- RF-EST-02

    private fun walkInRequest(roomId: String = "r-101", checkIn: String = "2026-11-22", nights: Long = 2, adults: Int = 1) = ReservationRequest(
        guest = guests.guests.value.first { it.id == "guest-marta" },
        roomId = roomId,
        stay = Stay(day(checkIn), day(checkIn).plusDays(nights)),
        adults = adults,
        children = 0,
        nightlyRate = null,
        source = ReservationSource.DIRECT,
        notes = "",
    )

    @Test
    fun aGuestWithoutAReservationIsCheckedInWithTheNightsHeldInOneStep() = runTest {
        val martaAlone = details(documentNumber = "1020304", companions = emptyList())

        val created = walkIn()(walkInRequest(), martaAlone).getOrThrow()

        assertEquals(ReservationState.CHECKED_IN, created.state)
        assertEquals(600_000L * 2, created.total)
        assertEquals(listOf("r-101_2026-11-22", "r-101_2026-11-23"), reservations.nights.value.filter { it.reservationId == created.id }.map { it.id })
        assertEquals(Occupancy.OCCUPIED, rooms.rooms.value.first { it.id == "r-101" }.occupancy)
        assertEquals(ReservationEventType.CHECKED_IN, reservations.events.getValue(created.id).single().type)
    }

    @Test
    fun aWalkInStartsTodayAndInAFreeRoom() = runTest {
        val martaAlone = details(documentNumber = "1020304", companions = emptyList())
        assertEquals(ReservationError.NotArrivalDay, walkIn()(walkInRequest(checkIn = "2026-11-23"), martaAlone).exceptionOrNull())

        reservations.nightTakenMeanwhile = RoomNight("r-101", day("2026-11-23"), "someone", arrival = true)
        val taken = walkIn()(walkInRequest(), martaAlone).exceptionOrNull()

        assertEquals(ReservationError.NightsTaken(listOf(day("2026-11-23"))), taken)
        assertEquals(Occupancy.VACANT, rooms.rooms.value.first { it.id == "r-101" }.occupancy)
    }

    // ---- RF-EST-04 and RF-HAB-04

    @Test
    fun theGuestsInTheHotelAreInHouseByRoom() = runTest {
        checkIn()(ana, "r-204", details()).getOrThrow()

        val today = ObserveTodayReservationsUseCase(reservations, rooms, settings, clock)().first()

        assertEquals(listOf("ana"), today.inHouse.map { it.id })
        assertTrue(today.arrivals.none { it.reservation.id == "ana" })
    }

    @Test
    fun onlyReceptionAndTheAdministratorsSeeTheGuestOnTheBoard() = runTest {
        checkIn()(ana, "r-204", details()).getOrThrow()

        val forReception = ObserveRoomBoardUseCase(FakeAuthRepository("reception"), users, users, rooms, types, roomActivity(reservations), FakeRoomBlockRepository(), FakeSettingsRepository())().first()
        val forWaiter = ObserveRoomBoardUseCase(FakeAuthRepository("waiter"), users, users, rooms, types, roomActivity(reservations), FakeRoomBlockRepository(), FakeSettingsRepository())().first()

        assertEquals("Ana Rojas", forReception.roomOf("r-204")?.stay?.guestName)
        assertTrue(forReception.canReceiveGuests)
        assertNull(forWaiter.roomOf("r-204")?.stay)
        assertTrue(!forWaiter.canReceiveGuests)
    }
}
