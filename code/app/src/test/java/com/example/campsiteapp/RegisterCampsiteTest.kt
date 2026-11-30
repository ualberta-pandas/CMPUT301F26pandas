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
import org.robolectric.shadows.ShadowToast

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class RegisterCampsiteTest {

    @get:Rule val rule = createComposeRule()
    private val controller = OwnerCampsiteController()

    @Before
    fun setUp() {
        RuntimeEnvironment.setQualifiers("w411dp-h2500dp")
    }

    private fun fillForm(includeRules: Boolean = true) {
        println(rule.onRoot().printToString()) // prints exact node labels/bounds if a field fails
        rule.onNodeWithTag("campName").performTextInput("Lakeview")
        val fields = mutableMapOf(
            "Location" to "Jasper", "Occupancy" to "6", "Owner" to "Sam",
            "Price" to "45", "Description" to "Quiet spot", "Tags" to "lake"
        )
        if (includeRules) fields["Rules and terms of use"] = "No loud music"
        fields.forEach { (k, v) -> rule.onNodeWithText(k).performTextInput(v) }
    }

    @Test
    fun closeButton_dismisses() {
        var dismissed = false
        rule.setContent { controller.RegisterCampsite({}, { dismissed = true }) }
        rule.onNodeWithText("x").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun add_missingFields_showsErrorToast() {
        var added: Campsite? = null
        rule.setContent { controller.RegisterCampsite({ added = it }, {}) }

        rule.onNodeWithText("Add").performClick()
        rule.waitForIdle()
        assertEquals("Fill all fields", ShadowToast.getTextOfLatestToast())
        assertNull(added)

        fillForm(includeRules = false)
        rule.onNodeWithText("Add").performClick()
        rule.waitForIdle()
        assertEquals("Fill all fields", ShadowToast.getTextOfLatestToast())
        assertNull(added)
    }

    @Test
    fun add_withoutImage_showsImageToastAndResetsButton() {
        var added: Campsite? = null
        var dismissed = false
        rule.setContent { controller.RegisterCampsite({ added = it }, { dismissed = true }) }

        rule.onNodeWithText("Status").assertTextContains("Available")
        rule.onNodeWithText("Map Location").assertTextContains("0.0,0.0")

        fillForm()
        rule.onNodeWithText("Add").performClick()
        rule.waitForIdle()

        assertEquals("Please select an image", ShadowToast.getTextOfLatestToast())
        assertNull(added)
        assertFalse(dismissed)
        rule.onNodeWithText("Add").assertIsDisplayed()
    }
}