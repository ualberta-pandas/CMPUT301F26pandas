package com.example.campsiteapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.campsiteapp.controller.PoolingSystem
import com.example.campsiteapp.view.EntrantHomeScreen
import com.example.campsiteapp.data.DeviceIDs
import com.google.firebase.firestore.FirebaseFirestore


class MainActivity : ComponentActivity() {
    private lateinit var deviceIds: DeviceIDs // Do not delete IMPORTANT(device id)


    /**
        Initializes the project. Checks for any lotteries that have exceeded their termination/end
        date, then starts the activity.
     **/

    override fun onCreate(savedInstanceState: Bundle?) {
        //seedTestData("")
        super.onCreate(savedInstanceState)

        //check deviceIDs class for usage documentation
        deviceIds = DeviceIDs(applicationContext) // Do not delete IMPORTANT(device id)
        PoolingSystem.getTerminatedLotteries()

        startActivity(Intent(this, EntrantHomeScreen::class.java))
        finish()
    }
}

fun seedTestData(ownerId: String) {
    val db = FirebaseFirestore.getInstance()

    fun campsite(docId: String, name: String, lat: String, lng: String, occupancy: Double): String {
        db.collection("campsites").document(docId).set(hashMapOf(
            "id" to docId, "name" to name, "location" to "Edmonton, AB",
            "address" to "123 Test Rd, Edmonton, AB", "description" to "$name (seeded)",
            "rules" to "No loud music after 10pm.", "tags" to "test", "price" to "40",
            "status" to "Open", "image" to "", "owner" to "Test Owner", "ownerId" to ownerId,
            "latitude" to lat, "longitude" to lng,
            "startDate" to "2026-12-15", "endDate" to "2027-04-15",
            "occupancy" to occupancy, "ratingSum" to 9, "ratingCount" to 2
        ))
        return docId
    }

    fun lottery(docId: String, campsiteIds: List<String>, winnerCampsiteId: String) {
        db.collection("lotteries").document(docId).set(hashMapOf(
            "id" to docId, "ownerId" to ownerId, "campsiteIds" to campsiteIds,
            "lotteryStartDate" to "2026-11-25", "lotteryEndDate" to "2026-12-10",
            "bookingStartDate" to "2026-12-15", "bookingEndDate" to "2027-03-31",
            "numWinners" to 1, "waitlistMax" to 0, "status" to "Open",
            "waitlist" to listOf(ownerId),
            "winners" to listOf(mapOf("winnerId" to ownerId, "campsiteId" to winnerCampsiteId))
        ))
    }

    // Test 1: single lottery, winner already tied to its one campsite
    val t1 = campsite("seed-test1", "Test 1", "53.5461", "-113.4938", 6.0)
    lottery("seed-lottery1", listOf(t1), t1)

    // Test 2: multiple lottery, winner has not chosen a campsite yet
    val t2a = campsite("seed-test2a", "Test 2 - Campsite A", "53.5500", "-113.5000", 4.0)
    val t2b = campsite("seed-test2b", "Test 2 - Campsite B", "53.5600", "-113.5100", 8.0)
    lottery("seed-lottery2", listOf(t2a, t2b), "")
}



/*
    Entrant Issues:
    1. if the entrant isn't chosen for the lottery when the lottery ends
*/