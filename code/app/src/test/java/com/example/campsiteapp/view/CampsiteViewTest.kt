package com.example.campsiteapp.view

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class CampsiteViewTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val campsite = Campsite(
        id = "campsiteA",
        name = "Elk Island Site",
        startDate = "2026-12-01",
        endDate = "2026-12-10"
    )

    private val lottery = Lottery(
        id = "lottery1",
        campsiteIds = listOf("campsiteA"),
        campsite = campsite,
        lotteryStartDate = "2026-11-20",
        lotteryEndDate = "2026-12-05",
        waitlistMax = 5
    )

    private fun show(lottery: Lottery?) {
        rule.setContent {
            CampsiteView(
                campsiteSelection = campsite,
                lottery = lottery,
                userOnWaitlist = { false },
                waitlistSelectionClick = {},
                onBack = {},
                updateByUserSearch = {},
                context = rule.activity
            )
        }
    }

    @Test
    fun campsiteView_withLottery_showsJoinWaitlistButton() {
        show(lottery)

        rule.onNodeWithText("Join Waitlist").assertExists()
        rule.onNodeWithTag("noLotteryMessage").assertDoesNotExist()
    }

    @Test
    fun campsiteView_withoutLottery_showsNoLotteryMessageAndNoJoinButton() {
        show(null)

        rule.onNodeWithTag("noLotteryMessage").assertExists()
        rule.onNodeWithText("Join Waitlist").assertDoesNotExist()
    }

    @Test
    fun campsiteView_withoutLottery_stillShowsTheCampsite() {
        show(null)

        rule.onAllNodesWithText("Elk Island Site", substring = true)[0].assertExists()
    }

    @Test
    fun campsiteView_headerHasQrScanButton() {
        show(lottery)
        rule.onNodeWithTag("scanQrButton").assertExists()
    }
}

