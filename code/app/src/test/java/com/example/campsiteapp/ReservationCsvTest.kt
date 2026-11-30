package com.example.campsiteapp

import com.example.campsiteapp.controller.ReservationCsv
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationStatus
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests for the booking confirmation CSV downloaded after accepting an offer.
 */
class ReservationCsvTest {

    private val booking = Reservation(
        id = "r1", entrantId = "abc123", lotteryId = "L1",
        startDate = "2027-09-13", endDate = "2027-09-15",
        status = ReservationStatus.ACCEPTED, guestCount = 3
    )

    @Test
    fun confirmationCsv_hasHeaderAndRow() {
        assertEquals(
            "reservation_id,campsite,location,entrant,start_date,end_date,guests,status\n" +
                "r1,ABC Park,Jasper,abc123,2027-09-13,2027-09-15,3,ACCEPTED\n",
            ReservationCsv.confirmationCsv(booking, Campsite(name = "ABC Park", location = "Jasper"))
        )
    }

    @Test
    fun confirmationCsv_quotesAddressWithCommas() {
        val csv = ReservationCsv.confirmationCsv(booking, Campsite(name = "ABC Park", location = "123 Jasper, Edmonton, AB"))
        assertEquals("r1,ABC Park,\"123 Jasper, Edmonton, AB\",abc123,2027-09-13,2027-09-15,3,ACCEPTED", csv.lines()[1])
    }

    @Test
    fun field_escapesQuotesAndLeavesPlainTextAlone() {
        assertEquals("plain", ReservationCsv.field("plain"))
        assertEquals("\"say \"\"hi\"\"\"", ReservationCsv.field("say \"hi\""))
        assertEquals("\"two\nlines\"", ReservationCsv.field("two\nlines"))
    }

    @Test
    fun confirmationFileName_isUniquePerReservation() {
        assertEquals("reservation_confirmation_r1.csv", ReservationCsv.confirmationFileName(booking))
        assertEquals("reservation_confirmation_unknown.csv", ReservationCsv.confirmationFileName(booking.copy(id = "")))
    }
}
