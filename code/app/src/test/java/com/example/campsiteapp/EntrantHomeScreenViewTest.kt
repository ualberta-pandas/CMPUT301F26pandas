package com.example.campsiteapp.view

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.robolectric.annotation.Config


// AI made these test-cases (no reason for manual bruh)

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class EntrantHomeScreenViewTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun showHome(
        onPastReservations: () -> Unit = {},
        onSearch: (Triple<String, String, String>) -> Unit = {}
    ) {
        rule.setContent {
            EntrantHomeScreenView(
                updateByUserSearch = onSearch,
                deviceId = "abc123",
                context = rule.activity,
                openEntrantOfferScreen = { _, _, _ -> },
                openReservationDetailsScreen = {},
                openPastReservationsScreen = onPastReservations,
                openMessages = {},
                openMultipleLotteryScreen = {}
            )
        }
    }

    // ---------- static content ----------

    @Test
    fun staticLabels_areDisplayed() {
        showHome()
        listOf(
            "Select Dates", "Guest Count: 0", "Your Confirmed Bookings",
            "Your Pending Bookings", "privacy policy", "terms & conditions"
        ).forEach { rule.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun messagesAndProfileButtons_exist() {
        showHome()
        rule.onNodeWithContentDescription("Messages").assertIsDisplayed()
        rule.onNodeWithContentDescription("Profile").assertIsDisplayed()
    }

    // ---------- header: menu + search ----------

    @Test
    fun menu_showsAdminOwnerAndMainMenu() {
        showHome()
        rule.onNodeWithContentDescription("Menu").performClick()
        listOf("Admin", "Owner", "Main Menu").forEach {
            rule.onNodeWithText(it).assertIsDisplayed()
        }
    }

    @Test
    fun searching_passesTypedTextToCallback() {
        var search: Triple<String, String, String>? = null
        showHome(onSearch = { search = it })

        rule.onNode(hasSetTextAction()).performTextInput("lake")
        rule.onNode(hasSetTextAction()).performImeAction()

        assertEquals("lake", search?.first)
    }

    // ---------- navigation callback ----------

    @Test
    fun tappingPastReservations_callsCallback() {
        var opened = false
        showHome(onPastReservations = { opened = true })

        rule.onNodeWithText("See past reservations").performClick()

        assertTrue(opened)
    }

    // ---------- date picker ----------

    @Test
    fun datePicker_opensAndCancelDismisses() {
        showHome()
        rule.onNodeWithText("Select Dates").performClick()
        rule.onNodeWithText("Cancel").assertIsDisplayed()

        rule.onNodeWithText("Cancel").performClick()

        rule.onNodeWithText("Ok").assertDoesNotExist()
    }

    @Test
    fun datePicker_okWithNoSelectionKeepsLabel() {
        showHome()
        rule.onNodeWithText("Select Dates").performClick()

        rule.onNodeWithText("Ok").performClick()

        rule.onNodeWithText("Select Dates").assertIsDisplayed()
    }

    // ---------- guest counter ----------

    @Test
    fun guestCounter_increaseUpdatesLabel() {
        showHome()

        rule.onNodeWithText("Guest Count: 0").performClick()
        rule.onNodeWithContentDescription("More").performClick()

        rule.onNodeWithText("Guest Count: 1").assertIsDisplayed()
    }

    @Test
    fun guestCounter_lessIsDisabledAtMinimum() {
        showHome()
        rule.onNodeWithText("Guest Count: 0").performClick()

        rule.onNodeWithContentDescription("Less").assertIsNotEnabled()
    }

    @Test
    fun guestCounter_moreIsDisabledAtMaximum() {
        showHome()
        rule.onNodeWithText("Guest Count: 0").performClick()

        repeat(100) { rule.onNodeWithContentDescription("More").performClick() }

        rule.onNodeWithContentDescription("More").assertIsNotEnabled()
    }
}