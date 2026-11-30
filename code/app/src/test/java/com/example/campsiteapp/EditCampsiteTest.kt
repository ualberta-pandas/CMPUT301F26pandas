package com.example.campsiteapp.controller

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campsiteapp.model.Campsite
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowToast

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class EditCampsiteTest {

    @get:Rule val rule = createComposeRule()
    private val controller = OwnerCampsiteController()

    @Before
    fun setUp() {
        RuntimeEnvironment.setQualifiers("w411dp-h2500dp")
    }

    private fun sample() = Campsite(
        id = "camp-1", name = "Lakeview", location = "Jasper", occupancy = 6.0,
        owner = "Sam", latitude = "53.5", longitude = "-113.5", price = "45",
        startDate = "2026/07/01", endDate = "2026/07/05", description = "Quiet spot by the lake",
        tags = "lake,quiet", rules = "No loud music", image = "", status = "Available"
    )

    private fun latestToast(): String? {
        rule.waitForIdle()
        ShadowLooper.idleMainLooper()
        return ShadowToast.getTextOfLatestToast()
    }

    @Test
    fun closeButton_dismisses() {
        var dismissed = false
        rule.setContent { controller.EditCampsite({ dismissed = true }, sample()) { _, _ -> } }
        rule.onNodeWithText("x").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun update_emptyField_showsErrorToast() {
        var called = false
        rule.setContent { controller.EditCampsite({}, sample()) { _, _ -> called = true } }

        rule.onNodeWithTag("campName").performTextClearance()
        rule.onNodeWithContentDescription("Update").performClick()

        assertEquals("Fill all fields", latestToast())
        assertFalse(called)
    }



    @Test
    fun update_validChanges_savesUpdatedCampsite() {
        val original = sample()
        var result: Pair<Campsite, Campsite>? = null
        var dismissed = false

        rule.setContent {
            controller.EditCampsite({ dismissed = true }, original) { old, new -> result = old to new }
        }

        rule.onNodeWithTag("campName").assertTextContains("Lakeview")
        rule.onNodeWithTag("campName").performTextReplacement("Lakeview Deluxe")
        rule.onNodeWithContentDescription("Update").performClick()

        assertEquals("Successfully Edited", latestToast())
        assertNotNull(result)
        assertTrue(dismissed)
        assertEquals("Lakeview", result?.first?.name)
        assertEquals("Lakeview Deluxe", result?.second?.name)
    }
}