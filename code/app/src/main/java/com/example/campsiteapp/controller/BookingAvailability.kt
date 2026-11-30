/*
 * Works out which days a lottery winner can still book (US 01.04.01).
 *
 * A day is available when it is inside the lottery's booking period and no other
 * winner of the same lottery has an accepted reservation covering it.
 *
 * Outstanding issues:
 * - Only reservations from the same lottery are checked, not other lotteries for
 *   the same campsite, because reservations don't store their campsite id.
 */
package com.example.campsiteapp.controller

import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationStatus
import java.time.LocalDate
import java.time.format.DateTimeParseException
import com.example.campsiteapp.model.Campsite

object BookingAvailability {

    /**
     * Every day covered by an accepted reservation in [reservations], as yyyy-MM-dd.
     *
     * @param excludeEntrant device ID whose own reservations are ignored.
     */
    fun bookedDays(reservations: List<Reservation>, excludeEntrant: String = ""): Set<String> {
        val days = mutableSetOf<String>()
        for (reservation in reservations) {
            if (reservation.status != ReservationStatus.ACCEPTED) continue
            if (reservation.entrantId == excludeEntrant) continue
            days += daysBetween(reservation.startDate, reservation.endDate)
        }
        return days
    }

    /** True if [day] (yyyy-MM-dd) is in [lottery]'s booking period and not in [booked]. */
    fun isDayAvailable(day: String, lottery: Lottery, booked: Set<String>): Boolean {
        if (lottery.bookingStartDate.isBlank() || lottery.bookingEndDate.isBlank()) return false
        return day >= lottery.bookingStartDate && day <= lottery.bookingEndDate && day !in booked
    }

    /** True if every day from [start] to [end] (inclusive) is available. */
    fun isRangeAvailable(start: String, end: String, lottery: Lottery, booked: Set<String>): Boolean {
        val days = daysBetween(start, end)
        return days.isNotEmpty() && days.all { isDayAvailable(it, lottery, booked) }
    }

    /**
     * The days a winner may pick from: the lottery's booking period, narrowed to the campsite's
     * own open dates when it has them. Either end is blank if unknown.
     */
    fun bookableRange(lottery: Lottery, campsite: Campsite): Pair<String, String> {
        val starts = listOf(lottery.bookingStartDate, campsite.startDate).filter { it.isNotBlank() }
        val ends = listOf(lottery.bookingEndDate, campsite.endDate).filter { it.isNotBlank() }
        return Pair(starts.maxOrNull() ?: "", ends.minOrNull() ?: "")
    }

    /** Every day in the booking period of [lottery] that is not in [booked]. */
    fun availableDays(lottery: Lottery, booked: Set<String>): List<String> =
        daysBetween(lottery.bookingStartDate, lottery.bookingEndDate).filter { it !in booked }

    /** Days from [start] to [end] inclusive, as yyyy-MM-dd. Empty if either is invalid or end < start. */
    fun daysBetween(start: String, end: String): List<String> {
        val first = parse(start) ?: return emptyList()
        val last = parse(end) ?: return emptyList()
        val days = mutableListOf<String>()
        var day = first
        while (!day.isAfter(last)) {
            days += day.toString()
            day = day.plusDays(1)
        }
        return days
    }

    private fun parse(date: String): LocalDate? =
        try { LocalDate.parse(date) } catch (e: DateTimeParseException) { null }
}
