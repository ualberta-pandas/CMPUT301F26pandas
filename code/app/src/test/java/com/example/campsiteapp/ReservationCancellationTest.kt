package com.example.campsiteapp

import com.example.campsiteapp.controller.ReservationCancellation
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Tests for cancelling a reservation (US 01.04.03) and its confirmation CSV (US 01.07.02).
 */
class ReservationCancellationTest {

    private val booking = Reservation(
        id = "r1", entrantId = "abc123", lotteryId = "L1",
        startDate = "2027-09-13", endDate = "2027-09-15",
        status = ReservationStatus.ACCEPTED, guestCount = 3
    )

    @Test
    fun deadline_isTheDayBeforeTheStartDate() {
        assertEquals("2027-09-12", ReservationCancellation.cancelDeadline(booking))
        assertEquals("2027-08-31", ReservationCancellation.cancelDeadline(booking.copy(startDate = "2027-09-01")))
    }

    @Test
    fun deadline_acceptsOldDayMonthYearDates_andIsBlankWhenUnknown() {
        assertEquals("2027-09-12", ReservationCancellation.cancelDeadline(booking.copy(startDate = "13/09/2027")))
        assertEquals("", ReservationCancellation.cancelDeadline(booking.copy(startDate = "")))
    }

    @Test
    fun canCancel_untilTheDayBeforeStart() {
        assertTrue(ReservationCancellation.canCancel(booking, LocalDate.parse("2027-09-12")))
        assertFalse(ReservationCancellation.canCancel(booking, LocalDate.parse("2027-09-13")))
        assertFalse(ReservationCancellation.canCancel(booking, LocalDate.parse("2027-09-20")))
    }

    @Test
    fun cancelBlockedReason_explainsWhy() {
        assertNull(ReservationCancellation.cancelBlockedReason(booking, LocalDate.parse("2027-09-01")))
        assertEquals(
            "Bookings can only be cancelled before their start date (2027-09-13)",
            ReservationCancellation.cancelBlockedReason(booking, LocalDate.parse("2027-09-13"))
        )
        assertEquals(
            "This reservation is already cancelled",
            ReservationCancellation.cancelBlockedReason(booking.copy(status = ReservationStatus.CANCELLED))
        )
        assertNotNull(ReservationCancellation.cancelBlockedReason(booking.copy(status = ReservationStatus.COMPLETED)))
    }

    @Test
    fun canCancel_whenStartDateUnknown() {
        assertTrue(ReservationCancellation.canCancel(booking.copy(startDate = ""), LocalDate.parse("2030-01-01")))
    }

    @Test
    fun cancellationCsv_hasHeaderAndRow() {
        val csv = ReservationCancellation.cancellationCsv(
            booking, Campsite(name = "ABC Park", location = "Jasper"), LocalDate.parse("2027-09-01")
        )
        assertEquals(
            "reservation_id,campsite,location,entrant,start_date,end_date,guests,status,cancelled_on\n" +
                "r1,ABC Park,Jasper,abc123,2027-09-13,2027-09-15,3,CANCELLED,2027-09-01\n",
            csv
        )
    }

    @Test
    fun cancellationCsv_quotesFieldsWithCommasAndQuotes() {
        val csv = ReservationCancellation.cancellationCsv(
            booking, Campsite(name = "Bob's \"Best\" Camp", location = "123 Jasper, Edmonton, AB"),
            LocalDate.parse("2027-09-01")
        )
        val row = csv.lines()[1]
        assertTrue(row, row.contains("\"Bob's \"\"Best\"\" Camp\""))
        assertTrue(row, row.contains("\"123 Jasper, Edmonton, AB\""))
    }

    @Test
    fun csvFileName_isUniquePerReservation() {
        assertEquals("reservation_cancellation_r1.csv", ReservationCancellation.csvFileName(booking))
        assertEquals("reservation_cancellation_unknown.csv", ReservationCancellation.csvFileName(booking.copy(id = "")))
    }
}
