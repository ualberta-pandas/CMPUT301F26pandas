/*
 * Admin actions on campsites: browsing and removing listings and their ratings and reviews.
 *
 * Outstanding issues:
 * - Removing a campsite leaves its "ratings" subcollection behind, since
 *   Firestore does not delete subcollections with their document.
 */
package com.example.campsiteapp.controller

import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.data.CampsitesDatabase
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore

/**
 * A rating left on a campsite, with the review written alongside it.
 *
 * @property raterId device ID of the user who rated, which is also the id of the rating document.
 * @property stars number of stars given.
 * @property review written review, or blank if they only left stars.
 */
data class CampsiteRating(val raterId: String, val stars: Int, val review: String = "")

/**
 * Lets an admin browse and remove campsites and their ratings and reviews.
 *
 * @param campsitesDatabase where campsites are stored.
 */
class CampsiteAdminController(private val campsitesDatabase: CampsitesDatabase) {
    private val db = Firebase.firestore
    private val campsitesRef = db.collection("campsites")
    private val _ratings = mutableStateListOf<CampsiteRating>()
    private var ratingsListener: ListenerRegistration? = null

    /** All campsites. Updates when the database changes. */
    val campsites: List<Campsite>
        get() = campsitesDatabase.campsites

    /** Ratings of the campsite shown with [showRatings]. */
    val ratings: List<CampsiteRating>
        get() = _ratings

    /**
     * Removes the campsite with [id].
     *
     * @param onFailure called if the removal fails.
     */
    fun removeCampsite(id: String, onFailure: (Exception) -> Unit) {
        campsitesDatabase.deleteCampsite(id).addOnFailureListener(onFailure)
    }

    /**
     * Starts listening to the ratings of the campsite with [campsiteId], replacing any shown before.
     */
    fun showRatings(campsiteId: String) {
        hideRatings()
        ratingsListener = campsitesRef.document(campsiteId).collection("ratings")
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.w(TAG, "Could not load ratings of $campsiteId", error)
                    return@addSnapshotListener
                }
                _ratings.clear()
                snapshots?.documents?.forEach { document ->
                    val stars = document.getLong("stars") ?: return@forEach
                    _ratings.add(CampsiteRating(document.id, stars.toInt(), document.get("review") as? String ?: ""))
                }
            }
    }

    /**
     * Stops listening to the shown ratings and clears them.
     */
    fun hideRatings() {
        ratingsListener?.remove()
        ratingsListener = null
        _ratings.clear()
    }

    /**
     * Removes [rating] from the campsite with [campsiteId] and takes it out of the campsite's
     * rating totals. Either both change or neither does.
     *
     * @param onFailure called if the removal fails.
     */
    fun removeRating(campsiteId: String, rating: CampsiteRating, onFailure: (Exception) -> Unit) {
        val campsiteRef = campsitesRef.document(campsiteId)
        val ratingRef = campsiteRef.collection("ratings").document(rating.raterId)
        db.runTransaction { transaction ->
            // Read the stars inside the transaction in case the rating changed since it was shown.
            val stars = transaction.get(ratingRef).getLong("stars") ?: return@runTransaction null
            transaction.delete(ratingRef)
            transaction.update(
                campsiteRef,
                mapOf("ratingSum" to FieldValue.increment(-stars), "ratingCount" to FieldValue.increment(-1)),
            )
            null
        }.addOnFailureListener(onFailure)
    }

    /**
     * Replaces the written review of [rating] on the campsite with [campsiteId] with
     * [REMOVED_REVIEW]. The stars stay, so the campsite's rating totals don't change.
     *
     * @param onFailure called if the removal fails.
     */
    fun removeReview(campsiteId: String, rating: CampsiteRating, onFailure: (Exception) -> Unit) {
        campsitesRef.document(campsiteId).collection("ratings").document(rating.raterId)
            .update("review", REMOVED_REVIEW)
            .addOnFailureListener(onFailure)
    }

    companion object {
        /** Shown to everyone in place of a review an admin removed. */
        const val REMOVED_REVIEW = "An admin removed this review."
        private const val TAG = "CampsiteAdminController"
    }
}
