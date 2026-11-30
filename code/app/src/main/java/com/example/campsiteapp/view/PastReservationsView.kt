/*
 * Screen listing an entrant's past reservations, including cancelled, rejected
 * and expired ones.
 *
 * Completed stays can be rated and reviewed (US 01.13.01–02); the review is shown to
 * everyone on the campsite's details screen.
 */
package com.example.campsiteapp.view

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.campsiteapp.controller.EntrantCampsiteController
import com.example.campsiteapp.controller.ReservationController
import com.example.campsiteapp.controller.ReviewController
import com.example.campsiteapp.model.CampsiteReview
import com.example.campsiteapp.view.components.ReviewForm
import com.example.campsiteapp.data.DeviceIDs

import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationStatus
import com.example.campsiteapp.ui.theme.CampsiteAppTheme
import com.example.campsiteapp.view.components.ScreenScaffold
import kotlinx.coroutines.launch

/**
 * Activity that shows [PastReservationsView].
 */
class PastReservationsScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        var reservationController by mutableStateOf<ReservationController?>(null)
        var entrantId by mutableStateOf("")
        lifecycleScope.launch {
            val deviceIds = DeviceIDs(applicationContext)
            entrantId = deviceIds.fetchDeviceId() ?: deviceIds.registerDeviceId()
            reservationController = ReservationController(entrantId)
        }
        setContent {
            CampsiteAppTheme {
                PastReservationsView(
                    reservationController?.pastReservations.orEmpty(),
                    onBack = ::finish,
                    deviceID = entrantId,
                )
            }
        }
    }
}

/**
 * List of past reservations.
 *
 * @param reservations reservations to show.
 * @param onBack called when Back is pressed.
 * @param deviceID device ID of the entrant, used to save ratings.
 */
@Composable
fun PastReservationsView(reservations: List<Reservation>, onBack: () -> Unit, deviceID: String) {
    ScreenScaffold(title = "Your past reservations", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(reservations, key = { it.id }) { reservation ->
                ReservationCard(reservation, deviceID)
            }
        }
    }
}

@Composable
private fun ReservationCard(reservation: Reservation, deviceID: String) {
    val campsite = EntrantCampsiteController.getCampsiteById(reservation.campsiteId)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .border(1.dp, Color.LightGray, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(campsite?.name ?: "", fontSize = 18.sp)
        Text(campsite?.address ?: "", fontSize = 12.sp, color = Color.Gray)
        val guests = when (reservation.guestCount) { 0 -> ""; 1 -> ", 1 person"; else -> ", ${reservation.guestCount} people" }
        Text("Camped ${reservation.startDate} - ${reservation.endDate}$guests", fontSize = 12.sp)
        Text(
            reservation.status.displayText,
            fontSize = 12.sp,
            color = if (reservation.status == ReservationStatus.COMPLETED) Color.Gray else Color.Red,
        )

        val averageRating = campsite?.takeIf { it.ratingCount > 0 }
            ?.let { "%.1f".format(it.ratingSum.toDouble() / it.ratingCount) } ?: "0.0"
        Text(text = "$averageRating/5 stars", fontSize = 12.sp)

        if (ReviewController.canReview(reservation)) {
            ReviewSection(reservation.campsiteId, deviceID)
        }
    }
}

/** Loads the entrant's review of [campsiteId] and shows the form to post or edit it. */
@Composable
private fun ReviewSection(campsiteId: String, deviceID: String) {
    var myReview by remember { mutableStateOf<CampsiteReview?>(null) }
    var posting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(campsiteId, deviceID) {
        myReview = ReviewController.getMyReview(campsiteId, deviceID)
    }

    ReviewForm(
        existing = myReview,
        posting = posting,
        error = error,
        onPost = { stars, text ->
            posting = true
            error = null
            scope.launch {
                runCatching { ReviewController.postReview(campsiteId, deviceID, stars, text) }
                    .onSuccess { myReview = ReviewController.getMyReview(campsiteId, deviceID) }
                    .onFailure { error = "Couldn't post your review. Try again." }
                posting = false
            }
        },
    )
}
