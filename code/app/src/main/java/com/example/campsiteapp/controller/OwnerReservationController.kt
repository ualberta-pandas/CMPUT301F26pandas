package com.example.campsiteapp.controller

import android.util.Log
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationDatabase
import com.example.campsiteapp.model.ReservationStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class OwnerReservationsController {

    private val reservationDB = ReservationDatabase()
    private val reservations: List<Reservation> get() = reservationDB.reservations


    fun getReservationsById(deviceId: String): List<Reservation> {

        Log.d("CHECK", "all=${reservations.size} device=[$deviceId]")

        val newReservations = mutableListOf<Reservation>()

        for (reservation in reservations) {
            Log.d("CHECK", "owner=[${reservation.campsite.ownerId}] status=${reservation.status}")
            if (reservation.campsite.ownerId == deviceId && reservation.status == ReservationStatus.ACCEPTED) {

                newReservations.add(reservation)
            }
        }
        return newReservations
    }

    fun getPastReservationsById(deviceId: String): List<Reservation> {
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")   // the one format
        val slash = DateTimeFormatter.ofPattern("dd/MM/yyyy") // only to read 07/10/2026 style dates
        val today = LocalDate.now().format(fmt)

        val newReservations = mutableListOf<Reservation>()

        for (reservation in reservations) {
            val text = reservation.endDate.trim()

            // database date -> yyyy-MM-dd
            val end = runCatching { LocalDate.parse(text, fmt).format(fmt) }.getOrNull()
                ?: runCatching { LocalDate.parse(text, slash).format(fmt) }.getOrNull()

            if (reservation.campsite.ownerId == deviceId &&
                end != null && end < today &&
                reservation.status == ReservationStatus.COMPLETED
            ) {
                newReservations.add(reservation)
            }
        }
        return newReservations
    }

    fun getCancelledReservationsById(deviceId: String): List<Reservation> {
        val newReservations = mutableListOf<Reservation>()

        for (reservation in reservations) {
            if (reservation.campsite.ownerId == deviceId && reservation.status == ReservationStatus.CANCELLED) {

                newReservations.add(reservation)
            }
        }
        return newReservations
    }

    fun getAcceptedReservationsForCampsite(
        campsiteId: String,
        allReservations: List<Reservation> = reservations
    ): List<Reservation> {
        if (campsiteId.isBlank()) return emptyList()
        return allReservations.filter {
            (it.campsiteId == campsiteId || it.campsite.id == campsiteId) &&
                    it.status == ReservationStatus.ACCEPTED
        }
    }
}