/*
 * Popup showing all of a campsite's details and ratings, with buttons to remove them.
 */
package com.example.campsiteapp.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.campsiteapp.controller.CampsiteRating
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.R
import com.example.campsiteapp.model.User
import com.example.campsiteapp.view.components.LabelledField
import com.example.campsiteapp.view.components.RemoveButton

/**
 * Campsite details popup.
 *
 * @param campsite campsite to show.
 * @param onRemove called when the admin confirms removing the campsite.
 * @param onDismiss called when the popup is closed.
 * @param ratings ratings left on the campsite.
 * @param profiles profiles used to name the raters.
 * @param onRemoveRating called when the admin confirms removing a rating.
 */
@Composable
fun AdminCampsiteDialog(
    campsite: Campsite,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    ratings: List<CampsiteRating> = emptyList(),
    profiles: List<User> = emptyList(),
    onRemoveRating: (CampsiteRating) -> Unit = {},
) {
    Dialog(onDismissRequest = onDismiss) {
        Card {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(campsite.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.close), color = Color.Gray)
                    }
                }
                AsyncImage(
                    model = campsite.image,
                    contentDescription = stringResource(R.string.campsite_image),
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    contentScale = ContentScale.Crop,
                )
                FieldRow(R.string.label_location, campsite.location, R.string.label_occupancy, campsite.occupancy.toInt().toString())
                FieldRow(R.string.label_owner, campsite.owner, R.string.label_price, campsite.price)
                FieldRow(R.string.label_available_dates, "${campsite.startDate} - ${campsite.endDate}", R.string.label_map_location, "${campsite.latitude}, ${campsite.longitude}")
                LabelledField(stringResource(R.string.label_description), campsite.description)
                LabelledField(stringResource(R.string.label_tags), campsite.tags)
                LabelledField(stringResource(R.string.label_rules), campsite.rules)
                if (ratings.isNotEmpty()) {
                    Text(stringResource(R.string.label_ratings), style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    ratings.forEach { rating -> RatingRow(rating, profiles, onRemove = { onRemoveRating(rating) }) }
                    // Keeps the campsite's remove button below from reading as another rating.
                    HorizontalDivider()
                }
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    RemoveButton(
                        title = stringResource(R.string.remove_campsite_title),
                        message = stringResource(R.string.remove_campsite_message),
                        onConfirm = onRemove,
                    )
                }
            }
        }
    }
}

/**
 * Two labelled fields side by side.
 */
@Composable
private fun FieldRow(leftLabel: Int, leftValue: String, rightLabel: Int, rightValue: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LabelledField(stringResource(leftLabel), leftValue, Modifier.weight(1f))
        LabelledField(stringResource(rightLabel), rightValue, Modifier.weight(1f))
    }
}

/**
 * Rater's name and the stars they gave, with a button to remove the rating.
 * Raters without a profile or name are shown by device ID.
 */
@Composable
private fun RatingRow(rating: CampsiteRating, profiles: List<User>, onRemove: () -> Unit) {
    val rater = profiles.find { it.deviceId == rating.raterId }?.name?.ifBlank { null } ?: rating.raterId
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.rating_by, rater, rating.stars), modifier = Modifier.weight(1f))
        RemoveButton(
            title = stringResource(R.string.remove_rating_title),
            message = stringResource(R.string.remove_rating_message),
            onConfirm = onRemove,
        )
    }
}
