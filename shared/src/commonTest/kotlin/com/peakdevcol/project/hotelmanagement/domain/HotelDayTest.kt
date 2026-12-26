package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.BoardRoom
import com.peakdevcol.project.hotelmanagement.domain.model.CashClosing
import com.peakdevcol.project.hotelmanagement.domain.model.CashClosingType
import com.peakdevcol.project.hotelmanagement.domain.model.CashStatus
import com.peakdevcol.project.hotelmanagement.domain.model.Housekeeping
import com.peakdevcol.project.hotelmanagement.domain.model.HotelDaySources
import com.peakdevcol.project.hotelmanagement.domain.model.HotelSettings
import com.peakdevcol.project.hotelmanagement.domain.model.Occupancy
import com.peakdevcol.project.hotelmanagement.domain.model.OpenEntry
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentReadError
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentTotals
import com.peakdevcol.project.hotelmanagement.domain.model.PendingCollection
import com.peakdevcol.project.hotelmanagement.domain.model.RoomBoard
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.TaskBoard
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import com.peakdevcol.project.hotelmanagement.domain.model.TodayArrival
import com.peakdevcol.project.hotelmanagement.domain.model.TodayReservations
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.UserType
import com.peakdevcol.project.hotelmanagement.domain.model.at
import com.peakdevcol.project.hotelmanagement.domain.usecase.LoadDayMoneyUseCase
import com.peakdevcol.project.hotelmanagement.domain.usecase.WorkingEntry
import com.peakdevcol.project.hotelmanagement.fakes.FakeCashClosingRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakePaymentRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakePaymentTotalsRepository
import com.peakdevcol.project.hotelmanagement.fakes.FakeSettingsRepository
import com.peakdevcol.project.hotelmanagement.fakes.bogotaInstant
import com.peakdevcol.project.hotelmanagement.fakes.bogotaRecord
import com.peakdevcol.project.hotelmanagement.fakes.burger
import com.peakdevcol.project.hotelmanagement.fakes.damageTask
import com.peakdevcol.project.hotelmanagement.fakes.day
import com.peakdevcol.project.hotelmanagement.fakes.employee
import com.peakdevcol.project.hotelmanagement.fakes.payment
import com.peakdevcol.project.hotelmanagement.fakes.reservation
import com.peakdevcol.project.hotelmanagement.fakes.room
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** RF-EMP-08 with decision 2A of 2026-12-10: the figures of the panel "Inicio". */
class HotelDayTest {
    private fun bogota(text: String) = Instant.parse(bogotaInstant(text))

    // ---- The money of the day, with the operational day starting at 6:00 a. m.

    private val clock = object : Clock {
        override fun now() = bogota("2026-12-10 10:00")
    }

    private val payments = FakePaymentRepository(
        // 5:00 a. m.: still the operational day of yesterday.
        payment("p0", bogotaInstant("2026-12-10 05:00")),
        payment("p1", bogotaInstant("2026-12-10 07:00"), tipAmount = 500),
        payment("p2", bogotaInstant("2026-12-10 08:00"), lines = listOf(burger)),
    )
    private val totals = FakePaymentTotalsRepository(payments)

    private fun closing(to: String) = CashClosing(
        number = 1,
        from = null,
        to = bogota(to),
        type = CashClosingType.DAILY,
        expectedCash = 0,
        countedCash = 0,
        difference = 0,
        note = "",
        closedBy = "admin",
        createdAt = bogota(to),
    )

    private fun loadMoney(vararg closings: CashClosing) =
        LoadDayMoneyUseCase(FakeSettingsRepository(), totals, FakeCashClosingRepository(*closings), clock)

    @Test
    fun sumsTheOperationalDayWithItsTips() = runTest {
        val money = loadMoney(closing("2026-12-10 04:00"))().getOrThrow()

        assertEquals(PaymentTotals(count = 2, amount = 3_500 + 11_900, tips = 500), money.today)
        assertEquals(15_900, money.today.received)
    }

    @Test
    fun aPaymentOfYesterdayThatNoClosingCountedIsAWarning() = runTest {
        val money = loadMoney(closing("2026-12-10 04:00"))().getOrThrow()

        assertEquals(CashStatus(lastClosingAt = bogota("2026-12-10 04:00"), unclosedPayments = 3, fromBeforeToday = true), money.cash)
    }

    @Test
    fun aClosingOfTodayLeavesOnlyTheLaterPaymentsAndNoWarning() = runTest {
        val money = loadMoney(closing("2026-12-10 07:30"))().getOrThrow()

        assertEquals(CashStatus(lastClosingAt = bogota("2026-12-10 07:30"), unclosedPayments = 1, fromBeforeToday = false), money.cash)
    }

    @Test
    fun withoutClosingsEveryPaymentWaitsForTheFirstOne() = runTest {
        val money = loadMoney()().getOrThrow()

        assertEquals(CashStatus(lastClosingAt = null, unclosedPayments = 3, fromBeforeToday = true), money.cash)
    }

    @Test
    fun withoutConnectionTheMoneyIsNotGuessed() = runTest {
        totals.failure = PaymentReadError.NoConnection

        assertEquals(PaymentReadError.NoConnection, loadMoney()().exceptionOrNull())
    }

    // ---- The hotel today

    private val now = Instant.parse("2026-12-02T15:00:00Z")
    private val admin = employee("admin", "Laura Méndez", UserType.ADMIN, area = UserArea.MANAGEMENT)

    private fun sources(working: List<WorkingEntry> = emptyList()) = HotelDaySources(
        board = RoomBoard(
            rooms = listOf(
                BoardRoom(room("r-101", 101), type = null),
                BoardRoom(room("r-102", 102), type = null),
                BoardRoom(room("r-204", 204).copy(occupancy = Occupancy.OCCUPIED), type = null),
                BoardRoom(room("r-305", 305).copy(housekeeping = Housekeeping.DIRTY), type = null),
            ),
        ),
        reservations = TodayReservations(
            today = day("2026-12-02"),
            arrivals = listOf(TodayArrival(reservation("a", "r-101", "2026-12-02", "2026-12-04"), RoomStatus.AVAILABLE)),
            departures = listOf(reservation("d1", "r-204", "2026-11-30", "2026-12-02"), reservation("d2", "r-206", "2026-11-29", "2026-12-01")),
        ),
        tasks = TaskBoard(
            user = admin,
            tasks = listOf(
                // Urgent and reported 2 h ago: late, since an urgent one has 1 h to start.
                TaskListing(damageTask("urgent", priority = TaskPriority.URGENT), roomNumber = 305, assignedToName = null),
                TaskListing(damageTask("free"), roomNumber = 305, assignedToName = null),
                TaskListing(damageTask("doing", state = TaskState.IN_PROGRESS, assignedTo = "carlos"), roomNumber = 305, assignedToName = "Carlos"),
            ),
            settings = HotelSettings(),
        ),
        working = working,
        pendingCollection = PendingCollection(inProgressCount = 2, inProgressAmount = 30_000, closedCount = 1, closedAmount = 12_000),
    )

    @Test
    fun countsTheRoomsByTheirStateOnTheBoard() {
        assertEquals(mapOf(RoomStatus.AVAILABLE to 2, RoomStatus.OCCUPIED to 1, RoomStatus.DIRTY to 1), sources().at(now).roomsByStatus)
    }

    @Test
    fun gathersTheRoomsThatWaitForCleaningOrRepair() {
        assertEquals(1, sources().at(now).roomsNeedingWork)

        val day = sources().at(now).copy(roomsByStatus = mapOf(RoomStatus.OCCUPIED to 5, RoomStatus.DIRTY to 2, RoomStatus.CLEANING to 1, RoomStatus.MAINTENANCE to 1))
        assertEquals(4, day.roomsNeedingWork)
    }

    @Test
    fun countsWhoArrivesAndWhoLeavesWithoutDoingItYet() {
        val day = sources().at(now)

        assertEquals(1 to 2, day.arrivalsPending to day.departuresPending)
    }

    @Test
    fun countsTheTasksThatNeedTheAdministrator() {
        val day = sources().at(now)

        assertEquals(1, day.urgentTasks)
        assertEquals(1, day.lateTasks)
        assertEquals(2, day.unassignedTasks)
    }

    @Test
    fun aForgottenEntryIsNotSomeoneWorkingButAnExitToReview() {
        val working = listOf(
            WorkingEntry(OpenEntry(bogotaRecord("e1", "ana", "2026-12-02 06:00"), forgottenAt = now + 8.hours), "Ana"),
            WorkingEntry(OpenEntry(bogotaRecord("e2", "luis", "2026-11-30 06:00"), forgottenAt = now - 30.hours), "Luis"),
        )

        val day = sources(working).at(now)

        assertEquals(1 to 1, day.workingNow to day.forgottenExits)
    }

    @Test
    fun thePendingCollectionIsTheOneOfTheCash() {
        assertEquals(42_000, sources().at(now).pendingCollection.totalAmount)
    }
}
