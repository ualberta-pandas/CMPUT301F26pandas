package com.example.campsiteapp.controller


import android.content.Context
import android.content.Intent
import com.example.campsiteapp.data.CampsitesDatabase
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.data.LotteryDatabase
import com.example.campsiteapp.data.ProfileDatabase
import com.example.campsiteapp.helper.ReservationNotifications
import com.example.campsiteapp.helper.saveCsvToDownloads
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationDatabase
import com.example.campsiteapp.model.ReservationStatus
import com.example.campsiteapp.view.AdminActivity

import com.example.campsiteapp.view.CampsiteDetailsScreen
import com.example.campsiteapp.view.CampsiteListScreen
import com.example.campsiteapp.view.OwnerActivity
import com.example.campsiteapp.view.EntrantHomeScreen
import com.example.campsiteapp.view.MessagesActivity
import com.example.campsiteapp.view.MultipleLotteryScreen
import com.example.campsiteapp.view.ProfileActivity
import com.example.campsiteapp.view.ReservationDetailsScreen
import java.time.LocalDate


object EntrantCampsiteController {

    private val lotteryDB by lazy { LotteryDatabase() }
    private val reservationDB by lazy { ReservationDatabase() }
    private val campsitesDB by lazy { CampsitesDatabase() }

    private val lotteries: List<Lottery> get() = lotteryDB.lotteries
    private val reservations: List<Reservation> get() = reservationDB.reservations


    /**
     Returns a list of the lotteries that have their campsites matching
     the user result. Probably going to be done by some regex
     **/
    fun getResultsBySearch(searchResult: Triple<String, String, String>): List<Pair<Lottery, Campsite>> {
        val name = searchResult.first.trim()
        val guests = searchResult.third.toIntOrNull()
        val nameRegex = Regex(Regex.escape(name), RegexOption.IGNORE_CASE)

        return lotteries.flatMap { lottery ->
            lottery.campsiteIds
                .mapNotNull { getCampsiteById(it) }
                .filter { c ->
                    (name.isEmpty() || nameRegex.containsMatchIn(c.name)) &&
                            (guests == null || c.occupancy >= guests)
                }
                .map { c -> lottery to c }
        }
    }

    fun getLotteriesById(deviceId: String): List<Lottery>{
        val newLotteries = mutableListOf<Lottery>()


        for (lottery in lotteries) {
            val lotteryInId: String? = lottery.waitlist.firstOrNull { it == deviceId }

            if (lotteryInId != null) {
                newLotteries.add(lottery)
            }
        }
        return newLotteries
    }

    fun getCampsiteById(campsiteId: String): Campsite?{
        return campsitesDB.getCampsiteById(campsiteId)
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
     * Does nothing and returns false if it's past the cancellation deadline (US 01.04.03).
     */
    fun cancelReservation(reservation: Reservation): Boolean {
        if (!ReservationCancellation.canCancel(reservation)) return false
        reservationDB.updateStatus(reservation.id, ReservationStatus.CANCELLED)
        lotteries.find { it.id == reservation.lotteryId }
            ?.let { EntrantOfferController.entrantRejectOfferHandler(reservation.entrantId, it) }
        return true
    }

    /**
     * Saves a CSV confirming that [reservation] at [campsite] was cancelled to Downloads
     * (US 01.07.02). Returns true if it was saved.
     */
    fun downloadCancellationCsv(context: Context, reservation: Reservation, campsite: Campsite): Boolean {
        val csv = ReservationCancellation.cancellationCsv(reservation, campsite)
        return saveCsvToDownloads(context, ReservationCancellation.csvFileName(reservation), csv) != null
    }

    /**
     * Shows a "Reservation cancelled" notification on this device if the entrant has
     * notifications turned on in their profile (US 01.07.02).
     */
    suspend fun notifyCancellation(context: Context, reservation: Reservation, campsite: Campsite) {
        val profile = runCatching { ProfileDatabase().getProfile(reservation.entrantId) }.getOrNull()
        if (profile?.notificationsEnabled == false) return
        ReservationNotifications.notifyCancelled(context, campsite.name, reservation.startDate, reservation.endDate)
    }

    fun toggleSearchResultsScreen(context: Context, userSearch: Triple<String,String,String>){
        val intent = Intent(context, CampsiteListScreen::class.java)
        intent.putExtra("search", userSearch.first)
        intent.putExtra("dates", userSearch.second)
        intent.putExtra("guests", userSearch.third)
        context.startActivity(intent)
    }

    fun toggleCampsiteDetailsScreen(context: Context, lotteryId: String, campsiteId: String) {
        val lottery = lotteries.firstOrNull { it.id == lotteryId } ?: return
        val campsite = getCampsiteById(campsiteId) ?: return

        val intent = Intent(context, CampsiteDetailsScreen::class.java)
        intent.putExtra("lottery", lottery)
        intent.putExtra("campsite", campsite)
        context.startActivity(intent)
    }

    /**
     * Opens the details of [reservation]. Reservations made before they recorded their lottery
     * are shown with just their campsite.
     */
    fun toggleReservationDetailsScreen(context: Context, reservation: Reservation, campsiteId: String) {
        val lottery = lotteries.find { it.id == reservation.lotteryId } ?: Lottery(campsiteIds = listOf(campsiteId))
        val intent = Intent(context, ReservationDetailsScreen::class.java)
        intent.putExtra("reservation", reservation)
        intent.putExtra("lottery", lottery)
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

    fun toggleChatScreen(context: Context, deviceId: String="", targetDeviceId: String) {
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

    fun toggleMultipleLotteryScreen(context: Context, lottery: Lottery) {
        val intent = Intent(context, MultipleLotteryScreen::class.java)
        intent.putExtra("lottery", lottery)
        context.startActivity(intent)
    }

    fun openScannedCampsite(
        context: Context,
        scannedRaw: String,
        onNotFound: () -> Unit = {}
    ) {
        val campsiteId = scannedRaw.trim()
        if (campsiteId.isEmpty()) {
            onNotFound()
            return
        }

        val today = LocalDate.now().toString()
        val launchWithCampsite: (Campsite) -> Unit = { campsite ->
            val matchingLotteries = lotteries.filter { campsite.id in it.campsiteIds }
            val activeLottery = matchingLotteries.firstOrNull {
                it.lotteryStartDate <= today && it.lotteryEndDate >= today
            } ?: matchingLotteries.firstOrNull()
            ?: Lottery(campsiteIds = listOf(campsite.id))

            val intent = Intent(context, CampsiteDetailsScreen::class.java).apply {
                putExtra("campsite", campsite)
                putExtra("lottery", activeLottery)
            }
            context.startActivity(intent)
        }

        val cached = getCampsiteById(campsiteId)
        if (cached != null) {
            launchWithCampsite(cached)
        } else {
            campsitesDB.fetchCampsiteById(campsiteId) { fetched ->
                if (fetched != null) {
                    launchWithCampsite(fetched)
                } else {
                    onNotFound()
                }
            }
        }
    }
}