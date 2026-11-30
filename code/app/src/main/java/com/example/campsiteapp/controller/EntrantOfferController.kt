package com.example.campsiteapp.controller

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.campsiteapp.data.LotteryDatabase
import com.example.campsiteapp.helper.saveCsvToDownloads
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationDatabase
import com.example.campsiteapp.model.ReservationStatus
import com.example.campsiteapp.view.EntrantOfferScreen

object EntrantOfferController {
    private val lotteryDB by lazy { LotteryDatabase() }
    private val reservationDB by lazy { ReservationDatabase() }

    fun toggleOfferScreen(context: Context, lottery: Lottery, campsite: Campsite, hasOffer: Boolean) {
        val intent = Intent(context, EntrantOfferScreen::class.java)
        intent.putExtra("lottery", lottery)
        intent.putExtra("campsite", campsite)
        intent.putExtra("hasOffer", hasOffer)
        context.startActivity(intent)
    }

    /**
        Loads the days other winners of [lottery] have already booked at [campsite], as
        yyyy-MM-dd, and passes them to [onResult].
     **/
    fun loadBookedDays(lottery: Lottery, campsite: Campsite, deviceId: String, onResult: (Set<String>) -> Unit) {
        reservationDB.getAcceptedForLottery(lottery.id) { reservations ->
            onResult(BookingAvailability.bookedDays(reservations, excludeEntrant = deviceId, campsiteId = campsite.id))
        }
    }

    /**
        Creates a reservation and updates it to the firebase reservation database. Returns the
        reservation that it created, for the dates and guest count the entrant chose.
     **/
    fun entrantAcceptOfferHandler(
        deviceId: String, lottery: Lottery, campsite: Campsite, startDate: String, endDate: String, guestCount: Int = 0
    ): Reservation {
        val reservation = Reservation(
            entrantId = deviceId,
            lotteryId = lottery.id,
            campsiteId = campsite.id,
            startDate = startDate,
            endDate = endDate,
            status = ReservationStatus.ACCEPTED,
            campsite = campsite,
            guestCount = guestCount
        )

        val id = reservationDB.addReservation(reservation)

        lottery.waitlist.remove(deviceId)
        lotteryDB.updateLottery(lottery)

        return reservation.copy(id = id)
    }

    /**
        Removes the user from the lottery waitlist, and calls
        the PoolingSystem to draw one more user
     */
    fun entrantRejectOfferHandler(deviceId: String, lottery: Lottery){
        lottery.waitlist.remove(deviceId)
        lottery.winners.removeAll { it.winnerId == deviceId }

        PoolingSystem.drawLotteryWinner(lottery)
        lotteryDB.updateLottery(lottery)
    }

    /**
        Saves a CSV confirming the accepted [reservation] to Downloads (same columns as the
        cancellation CSV) and returns where it went, or null if it couldn't be saved.
     **/
    fun downloadUserOffer(context: Context, deviceId: String, reservation: Reservation): Uri? {
        // Reservations read back from Firestore may not carry the campsite; look it up by id.
        val campsite = reservation.campsite.takeIf { it.id.isNotBlank() || it.name.isNotBlank() }
            ?: EntrantCampsiteController.getCampsiteById(reservation.campsiteId)
            ?: reservation.campsite
        val csv = ReservationCsv.confirmationCsv(reservation, campsite)
        return saveCsvToDownloads(context, ReservationCsv.confirmationFileName(reservation), csv)
    }
}