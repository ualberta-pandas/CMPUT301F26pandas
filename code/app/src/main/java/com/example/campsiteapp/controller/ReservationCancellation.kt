/*
 * Rules and confirmation text for an entrant cancelling a reservation
 * (US 01.04.03, US 01.07.02).
 *
 * A reservation can be cancelled while it is ACCEPTED and its first booked day hasn't
 * arrived yet, so the last day to cancel is the day before the start date.
 */
package com.example.campsiteapp.controller

import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object ReservationCancellation {

    /** Reservations store yyyy-MM-dd, but older ones may use dd/MM/yyyy. */
    private val formats = listOf(DateTimeFormatter.ISO_LOCAL_DATE, DateTimeFormatter.ofPattern("dd/MM/yyyy"))

    /** Parses [date] in either supported format, or null if it is blank or invalid. */
    fun parseDate(date: String): LocalDate? =
        formats.firstNotNullOfOrNull { runCatching { LocalDate.parse(date.trim(), it) }.getOrNull() }

    /** Last day [reservation] can be cancelled (yyyy-MM-dd), or "" if its start date is unknown. */
    fun cancelDeadline(reservation: Reservation): String =
        parseDate(reservation.startDate)?.minusDays(1)?.toString() ?: ""

    /**
     * Why [reservation] can't be cancelled on [today], or null if it can.
     * A reservation with no start date can always be cancelled, so nobody gets stuck.
     */
    fun cancelBlockedReason(reservation: Reservation, today: LocalDate = LocalDate.now()): String? {
        if (reservation.status == ReservationStatus.CANCELLED) return "This reservation is already cancelled"
        if (reservation.status != ReservationStatus.ACCEPTED) return "Only active bookings can be cancelled"
        val start = parseDate(reservation.startDate) ?: return null
        return if (today.isBefore(start)) null
        else "Bookings can only be cancelled before their start date (${start})"
    }

    /** True if [reservation] can be cancelled on [today]. */
    fun canCancel(reservation: Reservation, today: LocalDate = LocalDate.now()): Boolean =
        cancelBlockedReason(reservation, today) == null

    /** File name for the cancellation CSV, unique per reservation. */
    fun csvFileName(reservation: Reservation): String =
        "reservation_cancellation_${reservation.id.ifBlank { "unknown" }}.csv"

    /** Header plus one row confirming that [reservation] at [campsite] was cancelled on [cancelledOn]. */
    fun cancellationCsv(reservation: Reservation, campsite: Campsite, cancelledOn: LocalDate = LocalDate.now()): String =
        ReservationCsv.build(
            ReservationCsv.header("cancelled_on"),
            ReservationCsv.row(reservation, campsite, ReservationStatus.CANCELLED.name, cancelledOn.toString())
        )
}
