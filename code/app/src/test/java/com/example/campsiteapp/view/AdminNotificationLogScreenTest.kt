package com.example.campsiteapp.view

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campsiteapp.controller.LoggedNotification
import com.example.campsiteapp.model.User
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Tests for browsing the notification log as an admin.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AdminNotificationLogScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    /** A notification shows its text and who sent and received it, and the receiver's profile can be opened. */
    @Test
    fun notification_showsTextAndUsers_andOpensReceiverProfile() {
        val owner = User().apply {
            deviceId = "device-owner"
            name = "Olivia"
        }
        val entrant = User().apply {
            deviceId = "device-entrant"
            name = "Ethan"
        }
        val notification = LoggedNotification("n1", "device-owner", "device-entrant", "A spot opened up", null)
        var tapped: User? = null
        composeRule.setContent {
            AdminNotificationLogScreen(
                notifications = listOf(notification),
                profiles = listOf(owner, entrant),
                onUserClick = { tapped = it },
                onBack = {},
            )
        }

        composeRule.onNodeWithText("A spot opened up", substring = true).assertExists()
        composeRule.onNodeWithText("Olivia").assertExists()
        composeRule.onNodeWithText("Ethan").performClick()

        assertEquals(entrant, tapped)
    }
}
