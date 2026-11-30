package com.example.campsiteapp.view

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.Winner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LotteryFormTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val campsite = Campsite(id = "campsiteA", name = "Pine Ridge", ownerId = "owner1")

    private val existingLottery = Lottery(
        id = "lottery1",
        ownerId = "owner1",
        campsiteIds = listOf("campsiteA"),
        lotteryStartDate = "2026-11-10",
        lotteryEndDate = "2026-11-20",
        bookingStartDate = "2026-12-01",
        bookingEndDate = "2026-12-05",
        numWinners = 1,
        waitlistMax = 5,
        waitlist = arrayListOf("entrant1", "entrant2"),
        winners = arrayListOf(Winner(winnerId = "entrant1", campsiteId = "campsiteA")),
        status = "closed"
    )

    private fun setForm(
        initial: Lottery?,
        campsites: List<Campsite> = listOf(campsite),
        currentOwnerId: String = ""
    ): Array<Lottery?> {
        val saved = arrayOfNulls<Lottery>(1)
        composeRule.setContent {
            LotteryForm(
                initial = initial,
                campsites = campsites,
                currentOwnerId = currentOwnerId,
                onSave = { saved[0] = it; null },
                onClose = {}
            )
        }
        return saved
    }

    @Test
    fun editing_keepsBookingPeriodWaitlistAndWinners() {
        val saved = setForm(existingLottery)

        composeRule.onNodeWithTag("saveLotteryButton").performScrollTo().performClick()

        val lottery = saved[0]
        assertNotNull(lottery)
        assertEquals("2026-12-01", lottery!!.bookingStartDate)
        assertEquals("2026-12-05", lottery.bookingEndDate)
        assertEquals(listOf("entrant1", "entrant2"), lottery.waitlist)
        assertEquals(listOf(Winner(winnerId = "entrant1", campsiteId = "campsiteA")), lottery.winners)
        assertEquals("closed", lottery.status)
        assertEquals("lottery1", lottery.id)
    }

    @Test
    fun saving_setsCampsiteIdsAndOwnerFromSelectedCampsite() {
        val saved = setForm(null)

        composeRule.onNodeWithTag("campsiteCheckbox-campsiteA").performScrollTo().performClick()
        composeRule.onNodeWithTag("saveLotteryButton").performScrollTo().performClick()

        val lottery = saved[0]
        assertNotNull(lottery)
        assertEquals(listOf("campsiteA"), lottery!!.campsiteIds)
        assertEquals("owner1", lottery.ownerId)
    }

    @Test
    fun saving_multipleCampsitesAcrossOwners_expandsAndIncludesAllSelectedIds() {
        val ownSite = Campsite(id = "site1", name = "Pine Ridge", owner = "Alice", ownerId = "owner1")
        val coOwnerSite = Campsite(id = "site2", name = "Lakeview", owner = "Bob", ownerId = "owner2")
        val saved = setForm(null, campsites = listOf(ownSite, coOwnerSite), currentOwnerId = "owner1")

        composeRule.onNodeWithTag("campsiteCheckbox-site2").assertDoesNotExist()
        composeRule.onNodeWithTag("otherCampsitesToggle").performScrollTo().performClick()

        composeRule.onNodeWithTag("campsiteCheckbox-site1").performScrollTo().performClick()
        composeRule.onNodeWithTag("campsiteCheckbox-site2").performScrollTo().performClick()
        composeRule.onNodeWithTag("saveLotteryButton").performScrollTo().performClick()

        val lottery = saved[0]
        assertNotNull(lottery)
        assertEquals(setOf("site1", "site2"), lottery!!.campsiteIds.toSet())
        assertEquals("owner1", lottery.ownerId)
    }

    @Test
    fun lotteryCard_unlimitedWaitlist_showsNoLimit() {
        composeRule.setContent {
            LotteryOwnerScreen().LotteryList(
                lotteries = listOf(existingLottery.copy(waitlistMax = 0)),
                campsites = listOf(campsite),
                onCreateLottery = { null },
                onUpdateLottery = { null }
            )
        }

        composeRule.onNodeWithTag("lotteryWaitlist", useUnmergedTree = true)
            .assertTextEquals("Waitlist: No limit")
    }
}