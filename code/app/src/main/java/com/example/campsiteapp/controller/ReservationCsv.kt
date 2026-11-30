/*
 * CSV files an entrant can download about a reservation: the booking confirmation after
 * accepting an offer, and the cancellation confirmation (US 01.07.02). Both use the same
 * columns, plus cancelled_on for cancellations.
 */
package com.example.campsiteapp.controller

import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Reservation

object ReservationCsv {

    private val columns = listOf(
        "reservation_id", "campsite", "location", "entrant", "start_date", "end_date", "guests", "status"
    )

    /** Header plus one row confirming [reservation] at [campsite]. */
    fun confirmationCsv(reservation: Reservation, campsite: Campsite): String =
        build(columns, row(reservation, campsite, reservation.status.name))

    /** File name for the booking confirmation, unique per reservation. */
    fun confirmationFileName(reservation: Reservation): String =
        "reservation_confirmation_${reservation.id.ifBlank { "unknown" }}.csv"

    /** Header plus one row with [reservation]'s fields, using [status] and any [extra] values. */
    internal fun row(reservation: Reservation, campsite: Campsite, status: String, vararg extra: String): List<String> =
        listOf(
            reservation.id, campsite.name, campsite.location, reservation.entrantId,
            reservation.startDate, reservation.endDate, reservation.guestCount.toString(), status
        ) + extra

    internal fun build(header: List<String>, row: List<String>): String =
        header.joinToString(",") + "\n" + row.joinToString(",") { field(it) } + "\n"

    internal fun header(vararg extra: String): List<String> = columns + extra

    /** Quotes a CSV field if it contains a comma, quote or newline (RFC 4180). */
    fun field(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + value.replace("\"", "\"\"") + "\""
        else value
}
