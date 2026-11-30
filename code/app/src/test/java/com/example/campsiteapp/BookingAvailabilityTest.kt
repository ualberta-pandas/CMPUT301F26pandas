package com.example.campsiteapp

import com.example.campsiteapp.controller.BookingAvailability
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for which days a lottery winner can still book (US 01.04.01) and whether their
 * choices are valid (US 01.04.02).
 */
class BookingAvailabilityTest {

    private val lottery = Lottery(id = "L1", bookingStartDate = "2027-09-08", bookingEndDate = "2027-09-14")
    private val anyCampsite = Campsite(id = "A")

    private fun reservation(
        entrant: String, start: String, end: String,
        status: ReservationStatus = ReservationStatus.ACCEPTED, campsiteId: String = "A"
    ) = Reservation(entrantId = entrant, lotteryId = "L1", campsiteId = campsiteId,
        startDate = start, endDate = end, status = status)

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
    fun bookedDays_onlyCountsTheSameCampsite() {
        // A lottery can cover several campsites; bookings at another campsite don't block this one.
        val booked = BookingAvailability.bookedDays(
            listOf(
                reservation("x", "2027-09-09", "2027-09-09", campsiteId = "A"),
                reservation("y", "2027-09-10", "2027-09-10", campsiteId = "B"),
                reservation("old", "2027-09-11", "2027-09-11", campsiteId = ""),
            ),
            campsiteId = "A",
        )
        assertEquals(setOf("2027-09-09", "2027-09-11"), booked)
    }

    @Test
    fun isDayAvailable_respectsBookingPeriodAndBookedDays() {
        val booked = setOf("2027-09-10")
        assertTrue(BookingAvailability.isDayAvailable("2027-09-08", lottery, anyCampsite, booked))
        assertTrue(BookingAvailability.isDayAvailable("2027-09-14", lottery, anyCampsite, booked))
        assertFalse(BookingAvailability.isDayAvailable("2027-09-07", lottery, anyCampsite, booked))
        assertFalse(BookingAvailability.isDayAvailable("2027-09-15", lottery, anyCampsite, booked))
        assertFalse(BookingAvailability.isDayAvailable("2027-09-10", lottery, anyCampsite, booked))
    }

    @Test
    fun isDayAvailable_falseWhenLotteryHasNoBookingPeriod() {
        assertFalse(BookingAvailability.isDayAvailable("2027-09-10", Lottery(), Campsite(), emptySet()))
    }

    @Test
    fun isDayAvailable_respectsCampsiteDatesInsideBookingPeriod() {
        val narrowed = Campsite(startDate = "2027-09-10", endDate = "2027-09-30")
        assertFalse(BookingAvailability.isDayAvailable("2027-09-09", lottery, narrowed, emptySet()))
        assertTrue(BookingAvailability.isDayAvailable("2027-09-10", lottery, narrowed, emptySet()))
    }

    @Test
    fun isRangeAvailable_rejectsRangeSpanningABookedDay() {
        val booked = setOf("2027-09-10")
        assertTrue(BookingAvailability.isRangeAvailable("2027-09-11", "2027-09-14", lottery, anyCampsite, booked))
        assertFalse(BookingAvailability.isRangeAvailable("2027-09-09", "2027-09-11", lottery, anyCampsite, booked))
    }

    @Test
    fun availableDays_skipsBookedDays() {
        val available = BookingAvailability.availableDays(lottery, anyCampsite, setOf("2027-09-09", "2027-09-10"))
        assertEquals(listOf("2027-09-08", "2027-09-11", "2027-09-12", "2027-09-13", "2027-09-14"), available)
    }

    @Test
    fun bookableRange_narrowsBookingPeriodToCampsiteDates() {
        val campsite = Campsite(startDate = "2027-09-10", endDate = "2027-09-30")
        assertEquals(Pair("2027-09-10", "2027-09-14"), BookingAvailability.bookableRange(lottery, campsite))
    }

    @Test
    fun bookableRange_fallsBackToBookingPeriodWhenCampsiteDatesDontOverlap() {
        val disjoint = Campsite(startDate = "2027-08-01", endDate = "2027-08-31")
        assertEquals(Pair("2027-09-08", "2027-09-14"), BookingAvailability.bookableRange(lottery, disjoint))
    }

    @Test
    fun bookableRange_ignoresBlankDates() {
        assertEquals(Pair("2027-09-08", "2027-09-14"), BookingAvailability.bookableRange(lottery, Campsite()))
        assertEquals(Pair("", ""), BookingAvailability.bookableRange(Lottery(), Campsite()))
    }

    // ---- offerSelectionError (US 01.04.02) ----

    private val fourGuests = Campsite(occupancy = 4.0)

    @Test
    fun offerSelectionError_needsDates() {
        assertEquals("Choose your dates to accept",
            BookingAvailability.offerSelectionError("", "", 2, lottery, fourGuests, emptySet()))
    }

    @Test
    fun offerSelectionError_rejectsBookedDates() {
        assertEquals("Those dates are no longer available",
            BookingAvailability.offerSelectionError("2027-09-09", "2027-09-11", 2, lottery, fourGuests, setOf("2027-09-10")))
    }

    @Test
    fun offerSelectionError_needsGuestCountWithinOccupancy() {
        assertEquals("Choose a guest count to accept",
            BookingAvailability.offerSelectionError("2027-09-09", "2027-09-10", 0, lottery, fourGuests, emptySet()))
        assertEquals("This campsite fits at most 4 guests",
            BookingAvailability.offerSelectionError("2027-09-09", "2027-09-10", 5, lottery, fourGuests, emptySet()))
    }

    @Test
    fun offerSelectionError_nullWhenValid() {
        assertNull(BookingAvailability.offerSelectionError("2027-09-09", "2027-09-10", 4, lottery, fourGuests, emptySet()))
        // No occupancy set on the campsite: any positive guest count is fine.
        assertNull(BookingAvailability.offerSelectionError("2027-09-09", "2027-09-10", 12, lottery, Campsite(), emptySet()))
    }
}
