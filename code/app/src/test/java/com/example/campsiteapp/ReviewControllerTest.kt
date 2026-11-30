package com.example.campsiteapp

import com.example.campsiteapp.controller.ReviewController
import com.example.campsiteapp.model.CampsiteReview
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationStatus
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/**
 * Tests for posting and reading campsite reviews (US 01.13.02).
 */
class ReviewControllerTest {

    @Test
    fun canReview_onlyCompletedStaysWithACampsite() {
        val stay = Reservation(campsiteId = "c1", status = ReservationStatus.COMPLETED)
        assertTrue(ReviewController.canReview(stay))
        assertFalse(ReviewController.canReview(stay.copy(status = ReservationStatus.CANCELLED)))
        assertFalse(ReviewController.canReview(stay.copy(status = ReservationStatus.ACCEPTED)))
        assertFalse(ReviewController.canReview(stay.copy(status = ReservationStatus.EXPIRED)))
        assertFalse(ReviewController.canReview(stay.copy(campsiteId = "")))
    }

    @Test
    fun validate_requiresStars_textIsOptional() {
        assertEquals("Choose a star rating", ReviewController.validate(0, "Lovely"))
        assertEquals("Choose a star rating", ReviewController.validate(6, ""))
        assertNull(ReviewController.validate(5, ""))
        assertNull(ReviewController.validate(1, "Too buggy"))
    }

    @Test
    fun validate_rejectsTooLongText() {
        assertNull(ReviewController.validate(4, "a".repeat(ReviewController.MAX_LENGTH)))
        assertEquals(
            "Reviews can be at most ${ReviewController.MAX_LENGTH} characters",
            ReviewController.validate(4, "a".repeat(ReviewController.MAX_LENGTH + 1))
        )
    }

    @Test
    fun fromDocument_readsAllFields() {
        val cal = Calendar.getInstance(TimeZone.getDefault()).apply { set(2027, Calendar.JANUARY, 5, 12, 0) }
        val review = ReviewController.fromDocument(
            "device1",
            mapOf("stars" to 4L, "review" to "Great views", "reviewerName" to "Sam", "createdAt" to Timestamp(cal.time))
        )
        assertEquals(CampsiteReview("device1", 4, "Great views", "Sam", "2027-01-05"), review)
    }

    @Test
    fun fromDocument_handlesOldStarOnlyRatings() {
        // Ratings saved before reviews existed only have stars.
        assertEquals(CampsiteReview("device2", 3, "", "", ""), ReviewController.fromDocument("device2", mapOf("stars" to 3L)))
    }

    @Test
    fun fromDocument_skipsInvalidStars() {
        assertNull(ReviewController.fromDocument("x", mapOf("review" to "no stars")))
        assertNull(ReviewController.fromDocument("x", mapOf("stars" to 0L)))
    }

    @Test
    fun averageStars_toOneDecimal() {
        assertNull(ReviewController.averageStars(emptyList()))
        assertEquals("4.5", ReviewController.averageStars(listOf(CampsiteReview(stars = 4), CampsiteReview(stars = 5))))
        assertEquals("3.7", ReviewController.averageStars(listOf(CampsiteReview(stars = 3), CampsiteReview(stars = 4), CampsiteReview(stars = 4))))
    }
}
