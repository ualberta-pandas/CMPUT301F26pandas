package com.example.campsiteapp.model

/**
 * An entrant's rating and written review of a campsite they stayed at.
 *
 * Stored in `campsites/{campsiteId}/ratings/{raterId}`, so each entrant has at most one
 * review per campsite and posting again replaces it.
 *
 * @property raterId device ID of the reviewer (also the rating document's id).
 * @property stars 1 to 5.
 * @property review the written review; blank if they only left stars.
 * @property reviewerName name from the reviewer's profile when they posted, or blank.
 * @property postedOn day the review was last posted, as yyyy-MM-dd, or blank if unknown.
 */
data class CampsiteReview(
    val raterId: String = "",
    val stars: Int = 0,
    val review: String = "",
    val reviewerName: String = "",
    val postedOn: String = "",
)
