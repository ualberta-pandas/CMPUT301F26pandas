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
import com.example.campsiteapp.model.Quad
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
import java.time.format.DateTimeFormatter


// One search result: the lottery plus the campsites in it that matched the filters
data class LotteryResult(
    val lottery: Lottery,
    val matchingCampsites: List<Campsite>
)



object EntrantCampsiteController {

    private val lotteryDB = LotteryDatabase()
    private val reservationDB = ReservationDatabase()
    private val campsitesDB = CampsitesDatabase()

    private val lotteries: List<Lottery> get() = lotteryDB.lotteries
    private val reservations: List<Reservation> get() = reservationDB.reservations

    // The two date formats that can be saved in the database
    private val fmt: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val dmy: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")


    // Turns a saved date (yyyy-MM-dd or dd/MM/yyyy) into a LocalDate, or null if it can't be read
    private fun parseAnyDate(text: String): LocalDate? {
        val clean = text.trim()
        return runCatching { LocalDate.parse(clean, fmt) }.getOrNull()
            ?: runCatching { LocalDate.parse(clean, dmy) }.getOrNull()
    }

    /**
     * Returns the lotteries that have at least one campsite matching the user's search.
     * Each result holds the lottery and the campsites in it that matched, so the screen
     * can show the campsite information.
     */
    fun getLotteryResultsBySearch(searchResult: Quad<String, String, String, String>): List<LotteryResult> {
        val (name, location, dates, occupancy) = searchResult
        // 0 or empty means "no guest filter"
        val minOccupancy = occupancy.toIntOrNull()?.takeIf { it > 0 }

        // search dates -> LocalDate
        val parts = dates.split(" - ")
        val from = if (parts.size == 2) parseAnyDate(parts[0]) else null
        val to = if (parts.size == 2) parseAnyDate(parts[1]) else null

        return lotteries.mapNotNull { lottery ->
            // use the lottery's campsite IDs to get the real campsite data
            val matching = lottery.campsiteIds
                .mapNotNull { campsiteId -> getCampsiteById(campsiteId) }
                .filter { camp ->
                    val campStart = parseAnyDate(camp.startDate)
                    val campEnd = parseAnyDate(camp.endDate)

                    (name.isBlank() || camp.name.contains(name, ignoreCase = true)) &&
                            (location.isBlank() || camp.location.contains(location, ignoreCase = true)) &&
                            (from == null || to == null ||
                                    (campStart != null && campEnd != null &&
                                            !campStart.isAfter(to) && !campEnd.isBefore(from))) &&
                            (minOccupancy == null || camp.occupancy >= minOccupancy)
                }

            // keep the lottery only if at least one of its campsites matched
            if (matching.isEmpty()) null else LotteryResult(lottery, matching)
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

    fun toggleSearchResultsScreen(context: Context, userSearch: Quad<String, String, String, String>) {
        val intent = Intent(context, CampsiteListScreen::class.java)
        intent.putExtra("search", userSearch.first)
        intent.putExtra("location", userSearch.second)
        intent.putExtra("dates", userSearch.third)
        intent.putExtra("guests", userSearch.fourth)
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