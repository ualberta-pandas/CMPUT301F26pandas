package com.example.campsiteapp.controller

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.campsiteapp.data.LotteryDatabase
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationDatabase
import com.example.campsiteapp.model.ReservationStatus
import com.example.campsiteapp.view.EntrantOfferScreen
import java.io.File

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
        Loads the days in [lottery]'s booking period that other winners have already booked,
        as yyyy-MM-dd, and passes them to [onResult].
     **/
    fun loadBookedDays(lottery: Lottery, deviceId: String, onResult: (Set<String>) -> Unit) {
        reservationDB.getAcceptedForLottery(lottery.id) { reservations ->
            onResult(BookingAvailability.bookedDays(reservations, excludeEntrant = deviceId))
        }
    }

    /**
        Creates a reservation and updates it to the firebase reservation database. Returns the
        reservation that it created.
        Uses lottery.bookingStartDate, and lottery.bookingEndDate as the start and end date
     **/
    fun entrantAcceptOfferHandler(deviceId: String, lottery: Lottery, campsite: Campsite, startDate: String, endDate: String, ): Reservation {
        val reservation = Reservation(
            entrantId = deviceId,
            lotteryId = lottery.id,
            campsiteId = campsite.id,
            startDate = startDate,
            endDate = endDate,
            status = ReservationStatus.ACCEPTED,
        )

        reservationDB.addReservation(reservation)

        lottery.waitlist.remove(deviceId)
        lotteryDB.updateLottery(lottery)

        return reservation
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
        Allows the user to download their reservation after they accept it
        First creates a csv row the parameters for the reservation as column values.

        AI was used to generate the rest (i.e. saving the .csv to the users phone)
     **/
    fun downloadUserOffer(context: Context, deviceId: String, reservation: Reservation): Uri? {
        val campsite = EntrantCampsiteController.getCampsiteById(reservation.campsiteId)
        val csv = "campsite,location,entrant,start_date, end_date,status\n" +
                "${campsite?.name},${campsite?.location}," +
                "${reservation.entrantId},${reservation.startDate} , ${reservation.endDate},${reservation.status}"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, "reservation_confirmation.csv")
                put(MediaStore.Downloads.MIME_TYPE, "text/csv")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
            return uri
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return null
            val file = File(dir, "reservation_confirmation.csv")
            file.writeText(csv)
            return Uri.fromFile(file)
        }
    }
}