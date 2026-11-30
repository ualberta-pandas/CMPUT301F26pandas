package com.example.campsiteapp.controller


import android.content.Context
import android.content.Intent
import com.example.campsiteapp.data.CampsitesDatabase
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.data.LotteryDatabase
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.data.ReservationDatabase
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
import com.example.campsiteapp.data.CampsitesDatabase
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.CampsiteListing
import com.example.campsiteapp.model.lotteryToShow
import java.time.LocalDate


object EntrantCampsiteController {

    private val campsiteDB by lazy { CampsitesDatabase() }
    private val lotteryDB by lazy { LotteryDatabase() }
    private val reservationDB by lazy { ReservationDatabase() }
    private val campsitesDB by lazy { CampsitesDatabase() }

    private val campsites: List<Campsite> get() = campsiteDB.campsites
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

    fun getAllListings(): List<CampsiteListing> {
        val today = LocalDate.now().toString()
        return campsites.map { CampsiteListing(it, lotteryToShow(it, lotteries, today)) }
    }

    fun getListingFor(campsiteId: String): CampsiteListing? {
        val campsite = campsites.firstOrNull { it.id == campsiteId } ?: return null
        return CampsiteListing(campsite, lotteryToShow(campsite, lotteries, LocalDate.now().toString()))
    }

    fun getListingBySearch(searchResult: Triple<String, String, String>): List<CampsiteListing> {
        val campName = Regex(Regex.escape(searchResult.first), RegexOption.IGNORE_CASE)

        return getAllListings().filter { listing ->
            val campsite = listing.campsite
            campName.containsMatchIn(campsite.name) || searchResult.second == campsite.startDate + '-' + campsite.endDate
                    || campsite.occupancy >= (searchResult.third.toIntOrNull() ?: 0)
        }
    }

    fun toggleCampsiteDetailsByCampsiteId(context: Context, campsiteId: String): Boolean {
        val listing = getListingFor(campsiteId) ?: return false
        startCampsiteDetails(context, listing.campsite, listing.lottery)
        return true
    }

    fun openScannedCampsite(context: Context, campsiteId: String, onNotFound:
        () -> Unit) {
        campsiteDB.getCampsite(campsiteId) { campsite ->
            if (campsite == null) {
                onNotFound()
            } else {
                val lottery = lotteryToShow(campsite, lotteries,
                    LocalDate.now().toString())
                startCampsiteDetails(context, campsite, lottery)
            }
        }
    }

    private fun startCampsiteDetails(context: Context, campsite: Campsite,
                                     lottery: Lottery?) {
        val intent = Intent(context, CampsiteDetailsScreen::class.java)
        intent.putExtra("campsite", campsite)
        lottery?.let { intent.putExtra("lottery", it) }
        context.startActivity(intent)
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
     */
    fun cancelReservation(reservation: Reservation) {
        reservationDB.updateStatus(reservation.id, ReservationStatus.CANCELLED)
        lotteries.find { it.id == reservation.lotteryId }
            ?.let { EntrantOfferController.entrantRejectOfferHandler(reservation.entrantId, it) }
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
}