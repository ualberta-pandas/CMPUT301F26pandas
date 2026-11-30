package com.example.campsiteapp.view.components

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campsiteapp.model.CampsiteReview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Tests for the rate-and-review form and the review list (US 01.13.02).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ReviewComponentsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var posted: Pair<Int, String>? = null

    private fun showForm(existing: CampsiteReview? = null) {
        rule.setContent {
            ReviewForm(existing = existing, posting = false, error = null, onPost = { s, t -> posted = s to t })
        }
    }

    @Test
    fun newForm_postDisabledUntilStarsChosen() {
        showForm()
        rule.onNodeWithText("How would you rate your experience?").assertIsDisplayed()
        rule.onNodeWithTag("postReviewButton").assertIsNotEnabled()
        rule.onNodeWithTag("reviewHint").assertTextContains("Choose a star rating to post")
    }

    @Test
    fun choosingStarsAndText_postsThem() {
        showForm()
        rule.onNodeWithContentDescription("4 stars").performClick()
        rule.onNodeWithTag("reviewText").performTextInput("Quiet and clean")
        rule.onNodeWithTag("postReviewButton").assertIsEnabled().performClick()
        assertEquals(4 to "Quiet and clean", posted)
    }

    @Test
    fun starsAloneCanBePosted() {
        showForm()
        rule.onNodeWithContentDescription("5 stars").performClick()
        rule.onNodeWithTag("postReviewButton").performClick()
        assertEquals(5 to "", posted)
    }

    @Test
    fun existingReview_showsSummary_andEditPrefillsForm() {
        showForm(CampsiteReview(raterId = "me", stars = 3, review = "Okay stay"))
        rule.onNodeWithTag("myReviewSummary").assertTextContains("You rated 3 stars")
        rule.onNodeWithText("\"Okay stay\"").assertIsDisplayed()
        assertNull(posted)

        rule.onNodeWithTag("editReviewButton").performClick()
        rule.onNodeWithText("Update Review").assertIsDisplayed()
        rule.onNodeWithTag("reviewText").assertTextContains("Okay stay")
        rule.onNodeWithContentDescription("5 stars").performClick()
        rule.onNodeWithTag("postReviewButton").performClick()
        assertEquals(5 to "Okay stay", posted)
    }

    @Test
    fun reviewsList_showsEachReview_orEmptyMessage() {
        rule.setContent {
            ReviewsList(listOf(
                CampsiteReview("a", 5, "Loved it", "Sam", "2027-01-05"),
                CampsiteReview("b", 2, "", "", ""),
            ))
        }
        rule.onNodeWithText("Loved it").assertIsDisplayed()
        rule.onNodeWithText("Sam").assertIsDisplayed()
        rule.onNodeWithText("2027-01-05").assertIsDisplayed()
        rule.onNodeWithText("Camper").assertIsDisplayed()   // no name on the profile
        rule.onNodeWithText("★★★★★").assertIsDisplayed()
        rule.onNodeWithText("★★☆☆☆").assertIsDisplayed()
    }

    @Test
    fun reviewsList_empty() {
        rule.setContent { ReviewsList(emptyList()) }
        rule.onNodeWithTag("noReviews").assertTextContains("No reviews yet")
    }
}
