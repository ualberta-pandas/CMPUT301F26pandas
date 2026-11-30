package com.example.campsiteapp.view

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.CampsiteListing
import com.example.campsiteapp.model.Lottery
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class CampsiteListViewTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val withLottery = Campsite(id = "a", name = "Elk Island Site")
    private val withoutLottery = Campsite(id = "b", name = "Cooking Lake Site")

    private val openLottery = Lottery(
        id = "lottery1",
        campsiteIds = listOf("a"),
        lotteryStartDate = "2000-01-01",
        lotteryEndDate = "2999-01-01",
        waitlistMax = 10
    )

    private fun show(listings: List<CampsiteListing>, onCampsiteClick: (String) -> Unit = {}) {
        rule.setContent {
            CampsiteListView(
                updateByUserSearch = {},
                onCampsiteClick = onCampsiteClick,
                openProfileScreen = {},
                openOwnerScreen = {},
                openAdminScreen = {},
                openMenuScreen = {},
                listings = listings
            )
        }
    }

    @Test
    fun list_showsCampsitesWithAndWithoutLottery() {
        show(listOf(CampsiteListing(withLottery, openLottery), CampsiteListing(withoutLottery, null)))

        rule.onNodeWithText("Elk Island Site").assertExists()
        rule.onNodeWithText("Cooking Lake Site").assertExists()
        rule.onNodeWithText("Open - Many Spots").assertExists()
        rule.onNodeWithText("No lottery").assertExists()
    }

    @Test
    fun list_clickingCampsiteWithoutLottery_reportsItsId() {
        var clicked: String? = null
        show(listOf(CampsiteListing(withoutLottery, null))) { clicked = it }

        rule.onNodeWithText("Cooking Lake Site").performScrollTo().performClick()

        assertEquals("b", clicked)
    }

    @Test
    fun list_upcomingLottery_showsWhenItOpens() {
        val upcoming = openLottery.copy(lotteryStartDate = "2999-01-01", lotteryEndDate = "2999-02-01")
        show(listOf(CampsiteListing(withLottery, upcoming)))

        rule.onNodeWithText("Opens 2999-01-01").assertExists()
    }

    @Test
    fun list_unlimitedWaitlist_isNotShownAsFull() {
        val unlimited = openLottery.copy(waitlistMax = 0)
        show(listOf(CampsiteListing(withLottery, unlimited)))

        rule.onNodeWithText("Open - Many Spots").assertExists()
    }
}

