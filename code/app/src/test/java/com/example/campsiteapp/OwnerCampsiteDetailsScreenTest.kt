package com.example.campsiteapp

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.view.OwnerCampsiteDetailsScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToLog

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class OwnerCampsiteDetailsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun fakeCampsite() = Campsite(
        id = "1",
        name = "Pine Ridge",
        latitude = "53.5461",
        longitude = "-113.4938",
        image = "",
        location = "Edmonton",
        occupancy = 4.0,
        owner = "John",
        price = "50",
        startDate = "2026/12/01",
        endDate = "2026/12/10",
        description = "Quiet place near a lake",
        tags = "lake,quiet",
        rules = "No loud music",
        status = "Available"
    )

    private fun setScreen(
        campsite: Campsite? = fakeCampsite(),
        onDismiss: () -> Unit = {}
    ) {
        composeRule.setContent {
            OwnerCampsiteDetailsScreen().CampsiteDetailsScreen(
                onDismissRequest = onDismiss,
                selectedCampsiteDetails = campsite,
                onEditCampsite = { _, _ -> }
            )
        }
    }

    @Test
    fun screen_showsDetails_andCloseButtonWorks() {
        var dismissed = false
        setScreen(onDismiss = { dismissed = true })

        composeRule.onNodeWithTag("detailsTitle")
            .assertTextEquals("Pine Ridge Details Screen")
        composeRule.onNodeWithTag("campName").assertTextContains("Pine Ridge")
        composeRule.onNodeWithTag("location").assertTextContains("Edmonton")
        composeRule.onNodeWithTag("occupancy").assertTextContains("4.0")
        composeRule.onNodeWithTag("owner").assertTextContains("John")
        composeRule.onNodeWithTag("price").assertTextContains("50")
        composeRule.onNodeWithTag("availableDates")
            .assertTextContains("2026/12/01-2026/12/10")
        composeRule.onNodeWithTag("description")
            .assertTextContains("Quiet place near a lake")
        composeRule.onNodeWithTag("tags").assertTextContains("lake,quiet")
        composeRule.onNodeWithTag("rules").assertTextContains("No loud music")
        composeRule.onNodeWithTag("status").assertTextContains("Available")

        composeRule.onNodeWithTag("closeButton").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun shareButton_opensSharePopup() {
        setScreen()

        composeRule.onNodeWithTag("shareButton").performClick()

            }

    @Test
    fun nullCampsite_popupsDoNotOpen() {
        setScreen(campsite = null)

        composeRule.onNodeWithTag("shareButton").performClick()
        composeRule.onAllNodesWithTag("shareDialog").assertCountEquals(0)

        composeRule.onNodeWithTag("editButton").performClick()
        composeRule.onAllNodesWithTag("editDialog").assertCountEquals(0)
    }
}