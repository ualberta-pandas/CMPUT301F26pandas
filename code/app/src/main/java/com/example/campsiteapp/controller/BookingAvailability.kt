/*
 * Works out which days a lottery winner can still book (US 01.04.01) and whether their
 * choices are valid (US 01.04.02).
 *
 * A day is available when it is inside the bookable range (the lottery's booking period,
 * narrowed to the campsite's own dates) and no other winner has an accepted reservation
 * for the same campsite covering it.
 *
 * Outstanding issues:
 * - Only reservations from the same lottery are fetched, not other lotteries for the
 *   same campsite.
 */
package com.example.campsiteapp.controller

import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationStatus
import java.time.LocalDate
import java.time.format.DateTimeParseException

object BookingAvailability {

    /**
     * Every day covered by an accepted reservation in [reservations], as yyyy-MM-dd.
     *
     * @param excludeEntrant device ID whose own reservations are ignored.
     * @param campsiteId only count reservations for this campsite (a lottery can cover several);
     *   blank counts them all. Older reservations without a campsiteId always count.
     */
    fun bookedDays(
        reservations: List<Reservation>, excludeEntrant: String = "", campsiteId: String = ""
    ): Set<String> {
        val days = mutableSetOf<String>()
        for (reservation in reservations) {
            if (reservation.status != ReservationStatus.ACCEPTED) continue
            if (reservation.entrantId == excludeEntrant) continue
            if (campsiteId.isNotBlank() && reservation.campsiteId.isNotBlank() &&
                reservation.campsiteId != campsiteId) continue
            days += daysBetween(reservation.startDate, reservation.endDate)
        }
        return days
    }

    /** True if [day] (yyyy-MM-dd) is in the [bookableRange] and not in [booked]. */
    fun isDayAvailable(day: String, lottery: Lottery, campsite: Campsite, booked: Set<String>): Boolean {
        val (first, last) = bookableRange(lottery, campsite)
        if (first.isBlank() || last.isBlank()) return false
        return day >= first && day <= last && day !in booked
    }

    /** True if every day from [start] to [end] (inclusive) is available. */
    fun isRangeAvailable(
        start: String, end: String, lottery: Lottery, campsite: Campsite, booked: Set<String>
    ): Boolean {
        val days = daysBetween(start, end)
        return days.isNotEmpty() && days.all { isDayAvailable(it, lottery, campsite, booked) }
    }

    /**
     * The days a winner may pick from: the lottery's booking period, narrowed to the campsite's
     * own open dates when it has them. If the two don't overlap, the booking period wins, since
     * that is what the lottery was for. Either end is blank if unknown.
     */
    fun bookableRange(lottery: Lottery, campsite: Campsite): Pair<String, String> {
        val starts = listOf(lottery.bookingStartDate, campsite.startDate).filter { it.isNotBlank() }
        val ends = listOf(lottery.bookingEndDate, campsite.endDate).filter { it.isNotBlank() }
        val first = starts.maxOrNull() ?: ""
        val last = ends.minOrNull() ?: ""
        val bookingSet = lottery.bookingStartDate.isNotBlank() && lottery.bookingEndDate.isNotBlank()
        if (bookingSet && first.isNotBlank() && last.isNotBlank() && first > last) {
            return Pair(lottery.bookingStartDate, lottery.bookingEndDate)
        }
        return Pair(first, last)
    }

    /** Every day in the [bookableRange] that is not in [booked]. */
    fun availableDays(lottery: Lottery, campsite: Campsite, booked: Set<String>): List<String> {
        val (first, last) = bookableRange(lottery, campsite)
        return daysBetween(first, last).filter { it !in booked }
    }

    /**
     * Why a winner can't accept their offer with these choices yet (US 01.04.02), or null if
     * they can: dates must be chosen and still free, and the guest count must be between 1
     * and the campsite's occupancy (when the campsite has one).
     */
    fun offerSelectionError(
        start: String, end: String, guestCount: Int, lottery: Lottery, campsite: Campsite, booked: Set<String>
    ): String? {
        val maxGuests = campsite.occupancy.toInt()
        return when {
            start.isBlank() || end.isBlank() -> "Choose your dates to accept"
            !isRangeAvailable(start, end, lottery, campsite, booked) -> "Those dates are no longer available"
            guestCount < 1 -> "Choose a guest count to accept"
            maxGuests > 0 && guestCount > maxGuests -> "This campsite fits at most $maxGuests guests"
            else -> null
        }
    }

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
