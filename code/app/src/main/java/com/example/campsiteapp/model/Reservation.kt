/*
 * An entrant's reservation of a campsite.
 *
 * Outstanding issues:
 * - Nothing creates reservations yet.
 * - Whether the entrant acknowledged the campsite rules is not tracked yet.
 */
package com.example.campsiteapp.model

/**
 * A reservation of [campsite] by an entrant for the booked dates.
 *
 * @property entrantId device ID of the entrant who made the reservation.
 * @property lotteryId id of the lottery the reservation was won from.
 * @property startDate first booked day, as dd/MM/yyyy.
 * @property endDate last booked day, as dd/MM/yyyy.
 * @property guestCount number of guests the entrant booked for (0 if not recorded).
 */
data class Reservation(
    val id: String = "",
    val campsiteId: String = "",
    val campsite: Campsite = Campsite(), // This needs to be removed to just have the campsiteId
    val entrantId: String = "",
    val lotteryId: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val status: ReservationStatus = ReservationStatus.COMPLETED,
    val guestCount: Int = 0,
) : java.io.Serializable

/**
 * State of a reservation. [ACCEPTED] is the only active one; the rest are past.
 *
 * @property displayText text shown to the entrant.
 */
enum class ReservationStatus(val displayText: String) {
    COMPLETED("Completed"),
    ACCEPTED("Accepted"),
    CANCELLED("Cancelled"),
    REJECTED("Rejected by host"),
    EXPIRED("Offer expired"),
}