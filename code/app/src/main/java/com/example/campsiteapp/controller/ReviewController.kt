/*
 * Posting and reading campsite reviews (US 01.13.02).
 *
 * A review is the star rating plus optional text, saved in the same document as the rating
 * (`campsites/{campsiteId}/ratings/{deviceId}`), so the campsite's ratingSum / ratingCount
 * stay correct and an admin removing a rating also removes its review.
 */
package com.example.campsiteapp.controller

import com.example.campsiteapp.data.ProfileDatabase
import com.example.campsiteapp.model.CampsiteReview
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReviewController {

    /** Longest review text allowed. */
    const val MAX_LENGTH = 500

    /** Only stays the entrant actually completed can be reviewed. */
    fun canReview(reservation: Reservation): Boolean =
        reservation.status == ReservationStatus.COMPLETED && reservation.campsiteId.isNotBlank()

    /** Why a review can't be posted yet, or null if it can. Stars are required; text is optional. */
    fun validate(stars: Int, text: String): String? = when {
        stars !in 1..5 -> "Choose a star rating"
        text.trim().length > MAX_LENGTH -> "Reviews can be at most $MAX_LENGTH characters"
        else -> null
    }

    /** Turns a rating document's fields into a [CampsiteReview], or null if it has no valid stars. */
    fun fromDocument(id: String, data: Map<String, Any?>): CampsiteReview? {
        val stars = (data["stars"] as? Number)?.toInt() ?: return null
        if (stars !in 1..5) return null
        val posted = when (val t = data["createdAt"]) {
            is Timestamp -> t.toDate()
            is Date -> t
            else -> null
        }
        return CampsiteReview(
            raterId = id,
            stars = stars,
            review = (data["review"] as? String).orEmpty(),
            reviewerName = (data["reviewerName"] as? String).orEmpty(),
            postedOn = posted?.let { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(it) }.orEmpty(),
        )
    }

    /** Average stars of [reviews] to one decimal, e.g. "4.5", or null if there are none. */
    fun averageStars(reviews: List<CampsiteReview>): String? =
        if (reviews.isEmpty()) null else "%.1f".format(Locale.US, reviews.map { it.stars }.average())

    private val campsites get() = Firebase.firestore.collection("campsites")

    /**
     * Saves [stars] and [text] as [deviceId]'s review of [campsiteId], replacing any earlier one,
     * and updates the campsite's rating totals in the same transaction.
     */
    suspend fun postReview(campsiteId: String, deviceId: String, stars: Int, text: String) {
        require(validate(stars, text) == null) { validate(stars, text)!! }
        val name = runCatching { ProfileDatabase().getProfile(deviceId)?.name }.getOrNull().orEmpty()
        val campsiteRef = campsites.document(campsiteId)
        val ratingRef = campsiteRef.collection("ratings").document(deviceId)
        Firebase.firestore.runTransaction { transaction ->
            val oldStars = transaction.get(ratingRef).getLong("stars")
            transaction.set(
                ratingRef,
                mapOf(
                    "stars" to stars,
                    "review" to text.trim(),
                    "reviewerName" to name,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            transaction.set(
                campsiteRef,
                mapOf(
                    "ratingSum" to FieldValue.increment(stars - (oldStars ?: 0L)),
                    "ratingCount" to FieldValue.increment(if (oldStars == null) 1L else 0L),
                ),
                SetOptions.merge()
            )
            null
        }.await()
    }

    /** Fetches [deviceId]'s review of [campsiteId], or null if they haven't posted one. */
    suspend fun getMyReview(campsiteId: String, deviceId: String): CampsiteReview? {
        if (campsiteId.isBlank() || deviceId.isBlank()) return null
        val doc = runCatching {
            campsites.document(campsiteId).collection("ratings").document(deviceId).get().await()
        }.getOrNull() ?: return null
        return doc.data?.let { fromDocument(doc.id, it) }
    }

    /** Listens to all reviews of [campsiteId], newest first. Remove the returned listener when done. */
    fun listenToReviews(campsiteId: String, onChange: (List<CampsiteReview>) -> Unit): ListenerRegistration =
        campsites.document(campsiteId).collection("ratings")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null || snapshots == null) return@addSnapshotListener
                onChange(snapshots.documents.mapNotNull { doc -> doc.data?.let { fromDocument(doc.id, it) } })
            }
}
