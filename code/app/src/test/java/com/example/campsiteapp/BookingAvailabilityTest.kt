package com.example.campsiteapp

import com.example.campsiteapp.controller.BookingAvailability
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for which days a lottery winner can still book (US 01.04.01).
 */
class BookingAvailabilityTest {

    private val lottery = Lottery(id = "L1", bookingStartDate = "2027-09-08", bookingEndDate = "2027-09-14")

    private fun reservation(entrant: String, start: String, end: String, status: ReservationStatus = ReservationStatus.ACCEPTED) =
        Reservation(entrantId = entrant, lotteryId = "L1", startDate = start, endDate = end, status = status)

    @Test
    fun daysBetween_isInclusiveAndCrossesMonths() {
        assertEquals(listOf("2027-09-30", "2027-10-01", "2027-10-02"), BookingAvailability.daysBetween("2027-09-30", "2027-10-02"))
    }

    @Test
    fun daysBetween_isEmptyForBadInput() {
        assertTrue(BookingAvailability.daysBetween("", "2027-09-10").isEmpty())
        assertTrue(BookingAvailability.daysBetween("2027-09-10", "2027-09-09").isEmpty())
    }

    @Test
    fun bookedDays_onlyCountsOtherEntrantsAcceptedReservations() {
        val booked = BookingAvailability.bookedDays(
            listOf(
                reservation("other", "2027-09-09", "2027-09-10"),
                reservation("me", "2027-09-12", "2027-09-12"),
                reservation("cancelled", "2027-09-13", "2027-09-13", ReservationStatus.CANCELLED),
            ),
            excludeEntrant = "me",
        )
        assertEquals(setOf("2027-09-09", "2027-09-10"), booked)
    }

    @Test
    fun isDayAvailable_respectsBookingPeriodAndBookedDays() {
        val booked = setOf("2027-09-10")
        assertTrue(BookingAvailability.isDayAvailable("2027-09-08", lottery, booked))
        assertTrue(BookingAvailability.isDayAvailable("2027-09-14", lottery, booked))
        assertFalse(BookingAvailability.isDayAvailable("2027-09-07", lottery, booked))
        assertFalse(BookingAvailability.isDayAvailable("2027-09-15", lottery, booked))
        assertFalse(BookingAvailability.isDayAvailable("2027-09-10", lottery, booked))
    }

    @Test
    fun isDayAvailable_falseWhenLotteryHasNoBookingPeriod() {
        assertFalse(BookingAvailability.isDayAvailable("2027-09-10", Lottery(), emptySet()))
    }

    @Test
    fun isRangeAvailable_rejectsRangeSpanningABookedDay() {
        val booked = setOf("2027-09-10")
        assertTrue(BookingAvailability.isRangeAvailable("2027-09-11", "2027-09-14", lottery, booked))
        assertFalse(BookingAvailability.isRangeAvailable("2027-09-09", "2027-09-11", lottery, booked))
    }

    @Test
    fun availableDays_skipsBookedDays() {
        val available = BookingAvailability.availableDays(lottery, setOf("2027-09-09", "2027-09-10"))
        assertEquals(listOf("2027-09-08", "2027-09-11", "2027-09-12", "2027-09-13", "2027-09-14"), available)
    }

    @Test
    fun bookableRange_narrowsBookingPeriodToCampsiteDates() {
        val withCampsite = lottery.copy(campsite = Campsite(startDate = "2027-09-10", endDate = "2027-09-30"))
        assertEquals(Pair("2027-09-10", "2027-09-14"), BookingAvailability.bookableRange(withCampsite))
    }

    @Test
    fun bookableRange_fallsBackToBookingPeriodWhenCampsiteDatesDontOverlap() {
        val disjoint = lottery.copy(campsite = Campsite(startDate = "2027-08-01", endDate = "2027-08-31"))
        assertEquals(Pair("2027-09-08", "2027-09-14"), BookingAvailability.bookableRange(disjoint))
    }

    @Test
    fun bookableRange_ignoresBlankDates() {
        assertEquals(Pair("2027-09-08", "2027-09-14"), BookingAvailability.bookableRange(lottery))
        assertEquals(Pair("", ""), BookingAvailability.bookableRange(Lottery()))
    }

    // ---- offerSelectionError (US 01.04.02) ----

    private val withOccupancy = lottery.copy(campsite = Campsite(occupancy = 4.0))

    @Test
    fun offerSelectionError_needsDates() {
        assertEquals("Choose your dates to accept",
            BookingAvailability.offerSelectionError("", "", 2, withOccupancy, emptySet()))
    }

    @Test
    fun offerSelectionError_rejectsBookedDates() {
        assertEquals("Those dates are no longer available",
            BookingAvailability.offerSelectionError("2027-09-09", "2027-09-11", 2, withOccupancy, setOf("2027-09-10")))
    }

    @Test
    fun offerSelectionError_needsGuestCountWithinOccupancy() {
        assertEquals("Choose a guest count to accept",
            BookingAvailability.offerSelectionError("2027-09-09", "2027-09-10", 0, withOccupancy, emptySet()))
        assertEquals("This campsite fits at most 4 guests",
            BookingAvailability.offerSelectionError("2027-09-09", "2027-09-10", 5, withOccupancy, emptySet()))
    }

    @Test
    fun offerSelectionError_nullWhenValid() {
        assertEquals(null, BookingAvailability.offerSelectionError("2027-09-09", "2027-09-10", 4, withOccupancy, emptySet()))
        // No occupancy set on the campsite: any positive guest count is fine.
        assertEquals(null, BookingAvailability.offerSelectionError("2027-09-09", "2027-09-10", 12, lottery, emptySet()))
    }

    @Test
    fun isDayAvailable_respectsCampsiteDatesInsideBookingPeriod() {
        val narrowed = lottery.copy(campsite = Campsite(startDate = "2027-09-10", endDate = "2027-09-30"))
        assertFalse(BookingAvailability.isDayAvailable("2027-09-09", narrowed, emptySet()))
        assertTrue(BookingAvailability.isDayAvailable("2027-09-10", narrowed, emptySet()))
    }
}
