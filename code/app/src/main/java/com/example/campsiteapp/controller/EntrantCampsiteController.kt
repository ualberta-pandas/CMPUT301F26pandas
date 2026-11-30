package com.example.campsiteapp.controller

import android.content.Context
import android.content.Intent
import com.example.campsiteapp.data.CampsitesDatabase
import com.example.campsiteapp.data.LotteryDatabase
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.Quad
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationDatabase
import com.example.campsiteapp.model.ReservationStatus
import com.example.campsiteapp.view.AdminActivity
import com.example.campsiteapp.view.CampsiteDetailsScreen
import com.example.campsiteapp.view.CampsiteListScreen
import com.example.campsiteapp.view.EntrantHomeScreen
import com.example.campsiteapp.view.MessagesActivity
import com.example.campsiteapp.view.OwnerActivity
import com.example.campsiteapp.view.ProfileActivity
import com.example.campsiteapp.view.ReservationDetailsScreen
import java.time.LocalDate
import java.time.format.DateTimeFormatter


object EntrantCampsiteController {

    private val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val dmy = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    private val lotteryDB = LotteryDatabase()
    private val reservationDB = ReservationDatabase()

    private val lotteries: List<Lottery> get() = lotteryDB.lotteries

    private val campsitesDatabase = CampsitesDatabase()

    private val campsites: List<Campsite> get() = campsitesDatabase.campsites
    private val reservations: List<Reservation> get() = reservationDB.reservations


    /**
     * Returns the campsites that match the user's search.
     **/
    fun getResultsBySearch(searchResult: Quad<String, String, String, String>): List<Campsite> {
        val (name, location, dates, occupancy) = searchResult
        val minOccupancy = occupancy.toIntOrNull()

        // search dates -> yyyy-MM-dd
        val parts = dates.split(" - ")
        val from = if (parts.size == 2)
            runCatching { LocalDate.parse(parts[0].trim(), dmy).format(fmt) }.getOrNull() else null
        val to = if (parts.size == 2)
            runCatching { LocalDate.parse(parts[1].trim(), dmy).format(fmt) }.getOrNull() else null

        return campsites.filter { camp ->
            // campsite dates -> yyyy-MM-dd (works if saved as 2026-11-26 or 26/11/2026)
            val campStart = runCatching { LocalDate.parse(camp.startDate.trim(), fmt).format(fmt) }.getOrNull()
                ?: runCatching { LocalDate.parse(camp.startDate.trim(), dmy).format(fmt) }.getOrNull()
            val campEnd = runCatching { LocalDate.parse(camp.endDate.trim(), fmt).format(fmt) }.getOrNull()
                ?: runCatching { LocalDate.parse(camp.endDate.trim(), dmy).format(fmt) }.getOrNull()

            (name.isBlank() || camp.name.contains(name, ignoreCase = true)) &&
                    (location.isBlank() || camp.location.contains(location, ignoreCase = true)) &&
                    (from == null || to == null ||
                            (campStart != null && campEnd != null && campStart <= to && campEnd >= from)) &&
                    (minOccupancy == null || camp.occupancy >= minOccupancy)
        }
    }

    fun getLotteriesById(deviceId: String): List<Lottery> {
        val newLotteries = mutableListOf<Lottery>()

        for (lottery in lotteries) {
            val lotteryInId: String? = lottery.waitlist.firstOrNull { it == deviceId }

            if (lotteryInId != null) {
                newLotteries.add(lottery)
            }
        }
        return newLotteries
    }


    fun getReservationsById(deviceId: String): List<Reservation> {
        val newReservations = mutableListOf<Reservation>()

        for (reservation in reservations) {
            if (reservation.entrantId == deviceId && reservation.status == ReservationStatus.ACCEPTED) {
                newReservations.add(reservation)
            }
        }
        return newReservations
    }

    /**
     * Cancels [reservation], moving it from the entrant's confirmed bookings to their past reservations,
     * and gives up their spot so the lottery it was won from draws another winner.
     */
    fun cancelReservation(reservation: Reservation) {
        reservationDB.updateStatus(reservation.id, ReservationStatus.CANCELLED)
        lotteries.find { it.id == reservation.lotteryId }
            ?.let { EntrantOfferController.entrantRejectOfferHandler(reservation.entrantId, it) }
    }

    fun toggleSearchResultsScreen(context: Context, userSearch: Quad<String, String, String, String>) {
        val intent = Intent(context, CampsiteListScreen::class.java)
        intent.putExtra("search", userSearch.first)
        intent.putExtra("location", userSearch.second)
        intent.putExtra("dates", userSearch.third)
        intent.putExtra("guests", userSearch.fourth)
        context.startActivity(intent)
    }

    private fun toDate(text: String): LocalDate =
        runCatching { LocalDate.parse(text.trim(), fmt) }
            .recoverCatching { LocalDate.parse(text.trim(), dmy) }
            .getOrDefault(LocalDate.MIN)

    fun toggleCampsiteDetailsScreen(context: Context, campsite: Campsite) {
        val campsiteLotteries = lotteries.filter { it.campsite.id == campsite.id }

        // prefer an active lottery (newest first); otherwise the newest one that ended
        val lottery: Lottery =
            campsiteLotteries
                .filter { !toDate(it.lotteryEndDate).isBefore(LocalDate.now()) }
                .maxByOrNull { toDate(it.lotteryStartDate) }
                ?: campsiteLotteries.maxByOrNull { toDate(it.lotteryStartDate) }
                ?: Lottery(campsite = campsite)   // never had a lottery

        val intent = Intent(context, CampsiteDetailsScreen::class.java)
        intent.putExtra("campsite", campsite)
        intent.putExtra("lottery", lottery)
        context.startActivity(intent)
    }

    /**
     * Opens the details of [reservation]. Reservations made before they recorded their lottery
     * are shown with just their campsite.
     */
    fun toggleReservationDetailsScreen(context: Context, reservation: Reservation) {
        val campsite = campsites.find { it.id == reservation.campsite.id }
        val intent = Intent(context, ReservationDetailsScreen::class.java)
        intent.putExtra("reservation", reservation)
        intent.putExtra("campsite", campsite)
        context.startActivity(intent)
    }

    fun toggleAdminScreen(context: Context) {
        context.startActivity(Intent(context, AdminActivity::class.java))
    }

    fun toggleProfileScreen(context: Context, deviceId: String = "") {
        val intent = Intent(context, ProfileActivity::class.java)
        intent.putExtra("ROLE", "Entrant")
        if (deviceId != "") {
            intent.putExtra("DEVICE_ID", deviceId)
        }
        context.startActivity(intent)
    }

    fun toggleMessagesScreen(context: Context, deviceId: String) {
        val intent = Intent(context, MessagesActivity::class.java)
        intent.putExtra("DEVICE_ID", deviceId)
        context.startActivity(intent)
    }

    fun toggleChatScreen(context: Context, deviceId: String = "", targetDeviceId: String) {
        val intent = Intent(context, ProfileActivity::class.java)
        if (deviceId != "") {
            intent.putExtra("DEVICE_ID", deviceId)
        }
        intent.putExtra("TARGET_DEVICE_ID", targetDeviceId)
        context.startActivity(intent)
    }

    fun toggleOwnerScreen(context: Context) {
        context.startActivity(Intent(context, OwnerActivity::class.java))
    }

    fun toggleMenuScreen(context: Context) {
        val intent = Intent(context, EntrantHomeScreen::class.java)
        context.startActivity(intent)
    }
}