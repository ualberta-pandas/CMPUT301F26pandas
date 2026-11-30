package com.example.campsiteapp.view.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campsiteapp.controller.ReviewController
import com.example.campsiteapp.model.CampsiteReview
import com.example.campsiteapp.view.StarRating

/**
 * Rate-and-review form for a completed stay (mockup "View, rate & review past booking").
 * Shows a summary with an Edit button once [existing] is posted.
 *
 * @param existing the entrant's current review of this campsite, or null.
 * @param posting true while a post is in progress (disables the button).
 * @param error message to show under the form, e.g. if posting failed.
 * @param onPost called with the chosen stars and text when the entrant taps Post Review.
 */
@Composable
fun ReviewForm(
    existing: CampsiteReview?,
    posting: Boolean,
    error: String?,
    onPost: (stars: Int, text: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editing by remember(existing) { mutableStateOf(existing == null) }
    var stars by remember(existing) { mutableIntStateOf(existing?.stars ?: 0) }
    var text by remember(existing) { mutableStateOf(existing?.review ?: "") }

    Column(modifier = modifier.fillMaxWidth().padding(top = 8.dp)) {
        if (!editing && existing != null) {
            Text("You rated ${existing.stars} star${if (existing.stars == 1) "" else "s"}", fontSize = 13.sp,
                modifier = Modifier.testTag("myReviewSummary"))
            if (existing.review.isNotBlank()) {
                Text("\"${existing.review}\"", fontSize = 13.sp, color = Color.DarkGray)
            }
            TextButton(onClick = { editing = true }, modifier = Modifier.testTag("editReviewButton")) {
                Text("Edit review")
            }
            return@Column
        }

        Text("How would you rate your experience?", fontSize = 13.sp)
        StarRating(rating = stars, onRatingChange = { stars = it }, starSize = 28.dp)
        OutlinedTextField(
            value = text,
            onValueChange = { if (it.length <= ReviewController.MAX_LENGTH) text = it },
            placeholder = { Text("Please enter a review", fontSize = 13.sp) },
            supportingText = { Text("${text.length}/${ReviewController.MAX_LENGTH}", fontSize = 11.sp) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("reviewText"),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = { onPost(stars, text) },
                enabled = !posting && ReviewController.validate(stars, text) == null,
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("postReviewButton"),
            ) { Text(if (existing == null) "Post Review" else "Update Review") }
            if (existing != null) {
                TextButton(onClick = { editing = false }) { Text("Cancel") }
            }
        }
        val hint = error ?: if (stars == 0) "Choose a star rating to post" else null
        if (hint != null) {
            Text(hint, fontSize = 12.sp, color = if (error != null) Color(0xFFC0392B) else Color.Gray,
                modifier = Modifier.testTag("reviewHint"))
        }
    }
}

/** Read-only row of [stars] filled stars out of 5. */
@Composable
fun StarsText(stars: Int, modifier: Modifier = Modifier) {
    Text("★".repeat(stars) + "☆".repeat(5 - stars), color = Color(0xFFFFB300), fontSize = 14.sp, modifier = modifier)
}

/** One review: stars, reviewer name and date, then the text. */
@Composable
fun ReviewItem(review: CampsiteReview, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StarsText(review.stars)
            Spacer(Modifier.width(8.dp))
            Text(review.reviewerName.ifBlank { "Camper" }, fontSize = 13.sp)
            if (review.postedOn.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(review.postedOn, fontSize = 12.sp, color = Color.Gray)
            }
        }
        if (review.review.isNotBlank()) Text(review.review, fontSize = 13.sp)
    }
}

/** Scrollable list of [reviews], or a message if there are none. */
@Composable
fun ReviewsList(reviews: List<CampsiteReview>, modifier: Modifier = Modifier) {
    if (reviews.isEmpty()) {
        Text("No reviews yet", color = Color.Gray, modifier = modifier.testTag("noReviews"))
        return
    }
    LazyColumn(modifier = modifier.testTag("reviewsList"), verticalArrangement = Arrangement.spacedBy(0.dp)) {
        items(reviews, key = { it.raterId }) { review ->
            ReviewItem(review)
            HorizontalDivider(color = Color(0xFFE0E0E0))
        }
    }
}

/** Dialog listing a campsite's reviews with their average. */
@Composable
fun ReviewsDialog(campsiteName: String, reviews: List<CampsiteReview>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Reviews of ${campsiteName.ifBlank { "this campsite" }}")
                ReviewController.averageStars(reviews)?.let {
                    Text("$it / 5 from ${reviews.size} review${if (reviews.size == 1) "" else "s"}",
                        fontSize = 13.sp, color = Color.Gray)
                }
            }
        },
        text = { ReviewsList(reviews, Modifier.heightIn(max = 420.dp)) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
