package com.example.campsiteapp.view

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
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

    // ---- US 01.04.02: choosing dates and guest count before accepting ----

    private val openCampsite = Campsite(id = "abc", name = "ABC Park", occupancy = 4.0)

    private val openLottery = Lottery(
        id = "lottery2",
        campsiteIds = listOf("abc"),
        bookingStartDate = "2026-10-05",
        bookingEndDate = "2026-10-20",
        winners = arrayListOf(Winner(winnerId = "abc123", campsiteId = "abc"))
    )

    private var accepted: List<Any>? = null
    private var downloaded: com.example.campsiteapp.model.Reservation? = null

    private fun showOffer(lottery: Lottery, bookedDays: Set<String> = emptySet()) {
        rule.setContent {
            EntrantOfferView(
                context = rule.activity,
                lottery = lottery,
                campsite = openCampsite,
                hasOffer = true,
                deviceId = "abc123",
                acceptUserOffer = { id, l, c, start, end, guests ->
                    accepted = listOf(id, l.id, c.id, start, end, guests)
                    com.example.campsiteapp.model.Reservation(entrantId = id, startDate = start, endDate = end, guestCount = guests)
                },
                rejectUserOffer = { _, _ -> },
                downloadUserOffer = { _, r -> downloaded = r },
                bookedDays = bookedDays
            )
        }
    }

    /** Taps the calendar cell whose label contains [date], e.g. "October 6, 2026". */
    private fun tapDay(date: String) {
        val matcher = SemanticsMatcher("day $date") { node ->
            val labels = node.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() } +
                node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text }
            labels.any { date in it }
        }
        rule.onAllNodes(matcher, useUnmergedTree = true)[0].performClick()
    }

    @Test
    fun accept_isDisabledUntilDatesAndGuestsChosen() {
        showOffer(openLottery)
        rule.onNodeWithTag("acceptOfferButton").assertIsNotEnabled()
        rule.onNodeWithText("Choose your dates to accept").assertIsDisplayed()
    }

    @Test
    fun choosingDatesAndGuests_enablesAccept_andSavesChoices() {
        showOffer(openLottery)

        rule.onNodeWithText("Select Dates").performClick()
        tapDay("October 6, 2026")
        tapDay("October 8, 2026")
        rule.onNodeWithText("Ok").performClick()
        rule.onNodeWithText("2026-10-06 - 2026-10-08").assertIsDisplayed()
        rule.onNodeWithTag("acceptOfferButton").assertIsNotEnabled()
        rule.onNodeWithText("Choose a guest count to accept").assertIsDisplayed()

        rule.onNodeWithText("Select Guest Count").performClick()
        rule.onNodeWithContentDescription("More").performClick()
        rule.onNodeWithContentDescription("More").performClick()
        rule.onNodeWithTag("acceptOfferButton").assertIsEnabled().performClick()

        assertEquals(listOf("abc123", "lottery2", "abc", "2026-10-06", "2026-10-08", 2), accepted)
        rule.onNodeWithText("Offer Accepted").assertIsDisplayed()
        rule.onNodeWithText("2 Guests").assertIsDisplayed()

        rule.onNodeWithText("download confirmation CSV", substring = true).assertIsDisplayed()
        rule.onNodeWithTag("downloadConfirmationCsv").performClick()
        assertEquals("2026-10-06", downloaded?.startDate)
        assertEquals(2, downloaded?.guestCount)
    }

    @Test
    fun guestCount_isCappedAtOccupancy() {
        showOffer(openLottery)
        rule.onNodeWithText("Select Guest Count").performClick()
        repeat(6) { rule.onNodeWithContentDescription("More").performClick() }
        // The counter stops at the campsite's occupancy of 4.
        rule.onNodeWithText("4").assertIsDisplayed()
        rule.onNodeWithText("Guest Count: 5").assertDoesNotExist()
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