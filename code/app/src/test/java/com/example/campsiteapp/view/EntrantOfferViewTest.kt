package com.example.campsiteapp.view

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.Winner
import junit.framework.TestCase.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class EntrantOfferViewTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun rejectingOffer_callsHandlerAndShowsRejected() {
        var rejectedDeviceId: String? = null

        rule.setContent {
            EntrantOfferView(
                context = rule.activity,
                lottery = lottery,
                campsite = campsite,
                hasOffer = true,
                deviceId = "abc123",
                acceptUserOffer = { _, _, _, _, _ -> error("not used") },
                rejectUserOffer = { id, _ -> rejectedDeviceId = id },
                downloadUserOffer = { _, _ -> }
            )
        }

        rule.onNodeWithText("Reject Offer").performClick()

        assertEquals("abc123", rejectedDeviceId)
        rule.onNodeWithText("Offer Rejected").assertIsDisplayed()
    }

    private val campsite = Campsite(
        id = "1",
        name = "Campsite Location A",
        location = "123 Jasper, Edmonton, AB",
        occupancy = 8.0,
        owner = "dana_device_id",
        latitude = "53.5461",
        longitude = "-113.4938",
        price = "25.00",
        startDate = "2026-09-22",
        endDate = "2026-10-30",
        description = "Open campsite near the lake.",
        tags = "lake,quiet",
        rules = "No loud music after 10pm",
        image = "",
        status = "open",
        ratingSum = 22,
        ratingCount = 5,
        address = "6702 280 Bays Drive"
    )

    private val lottery = Lottery(
        id = "lottery1",
        campsiteIds = listOf("1"),
        bookingStartDate = "2026-10-31",
        bookingEndDate = "2026-11-07",
        lotteryStartDate = "2026-09-22",
        lotteryEndDate = "2026-10-30",
        numWinners = 5,
        waitlistMax = 50,
        waitlist = arrayListOf("abc123", "xyz789"),
        status = "open",
        winners = arrayListOf(Winner(winnerId = "abc123", campsiteId = "1"))
    )
}