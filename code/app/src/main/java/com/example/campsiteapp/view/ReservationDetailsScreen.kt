///*
// * Screen showing one of the entrant's confirmed bookings, where it can be cancelled
// * (US 01.04.03). After cancelling, the entrant can download a cancellation CSV and gets
// * a phone notification if they have notifications on (US 01.07.02).
// *
// * The campsite shown is the reservation's own, or looked up by its campsiteId.
// */
//package com.example.campsiteapp.view
//
//import android.Manifest
//import android.app.Activity
//import android.os.Build
//import android.os.Bundle
//import android.widget.Toast
//import androidx.activity.ComponentActivity
//import androidx.activity.compose.setContent
//import androidx.activity.enableEdgeToEdge
//import androidx.activity.result.contract.ActivityResultContracts
//import androidx.compose.foundation.background
//import androidx.compose.foundation.layout.Arrangement
//import androidx.compose.foundation.layout.Column
//import androidx.compose.foundation.layout.Spacer
//import androidx.compose.foundation.layout.fillMaxSize
//import androidx.compose.foundation.layout.fillMaxWidth
//import androidx.compose.foundation.layout.height
//import androidx.compose.foundation.layout.padding
//import androidx.compose.foundation.layout.width
//import androidx.compose.foundation.shape.RoundedCornerShape
//import androidx.compose.material.icons.Icons
//import androidx.compose.material.icons.outlined.Download
//import androidx.compose.material3.AlertDialog
//import androidx.compose.material3.Button
//import androidx.compose.material3.ButtonDefaults
//import androidx.compose.material3.Icon
//import androidx.compose.material3.OutlinedButton
//import androidx.compose.material3.Scaffold
//import androidx.compose.material3.Text
//import androidx.compose.material3.TextButton
//import androidx.compose.runtime.Composable
//import androidx.compose.runtime.getValue
//import androidx.compose.runtime.mutableStateOf
//import androidx.compose.runtime.remember
//import androidx.compose.runtime.setValue
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.graphics.Color
//import androidx.compose.ui.platform.testTag
//import androidx.compose.ui.text.style.TextAlign
//import androidx.compose.ui.unit.dp
//import androidx.compose.ui.unit.sp
//import androidx.core.content.IntentCompat
//import androidx.lifecycle.lifecycleScope
//import com.example.campsiteapp.controller.EntrantCampsiteController
//import com.example.campsiteapp.controller.EntrantCampsiteController.toggleChatScreen
//import com.example.campsiteapp.controller.ReservationCancellation
//import com.example.campsiteapp.helper.ReservationNotifications
//import com.example.campsiteapp.model.Campsite
//import com.example.campsiteapp.model.Lottery
//import com.example.campsiteapp.model.Reservation
//import com.example.campsiteapp.model.ReservationStatus
//import com.example.campsiteapp.ui.theme.CampsiteAppTheme
//import com.example.campsiteapp.view.components.cards.CampsiteDetailsCard
//import com.example.campsiteapp.view.components.EntrantScreenHeader
//import kotlinx.coroutines.launch
//
//private val pill = RoundedCornerShape(50)
//
///**
// * Activity that shows [ReservationDetailsView] for the reservation and lottery passed in its intent.
// */
//class ReservationDetailsScreen : ComponentActivity() {
//    private lateinit var reservation: Reservation
//    private lateinit var lottery: Lottery
//    private var campsite = Campsite()
//
//    /** The reservation's own campsite, or the one its campsiteId points to. */
//    private fun bookedCampsite(): Campsite =
//        reservation.campsite.takeIf { it.id.isNotBlank() || it.name.isNotBlank() }
//            ?: EntrantCampsiteController.getCampsiteById(reservation.campsiteId)
//            ?: Campsite()
//
//    /** Asks for notification permission on Android 13+, then notifies if it was granted. */
//    private val notificationPermission =
//        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
//            if (granted) notifyCancelled()
//        }
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        enableEdgeToEdge()
//
//        reservation = IntentCompat.getSerializableExtra(intent, "reservation", Reservation::class.java)
//            ?: return finish()
//        lottery = IntentCompat.getSerializableExtra(intent, "lottery", Lottery::class.java)
//            ?: return finish()
//
//        setContent {
//            // Read during composition so it updates once the live campsite list has loaded.
//            campsite = bookedCampsite()
//            CampsiteAppTheme {
//                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
//                    ReservationDetailsView(
//                        lottery = lottery,
//                        campsite = campsite,
//                        reservation = reservation,
//                        onCancel = {
//                            val cancelled = EntrantCampsiteController.cancelReservation(reservation)
//                            if (cancelled) afterCancel()
//                            cancelled
//                        },
//                        onDownloadCsv = {
//                            val saved = EntrantCampsiteController.downloadCancellationCsv(
//                                this, reservation.copy(status = ReservationStatus.CANCELLED), campsite
//                            )
//                            Toast.makeText(
//                                this,
//                                if (saved) "Cancellation saved to Downloads" else "Couldn't save the CSV",
//                                Toast.LENGTH_SHORT
//                            ).show()
//                        },
//                        onBack = ::finish,
//                        context = this,
//                        modifier = Modifier.padding(innerPadding),
//                    )
//                }
//            }
//        }
//    }
//
//    private fun afterCancel() {
//        if (ReservationNotifications.hasPermission(this)) {
//            notifyCancelled()
//        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
//            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
//        }
//    }
//
//    private fun notifyCancelled() {
//        lifecycleScope.launch {
//            EntrantCampsiteController.notifyCancellation(applicationContext, reservation, campsite)
//        }
//    }
//}
//
///**
// * Details of a confirmed booking with a button to cancel it. After cancelling, shows a
// * "Cancelled" badge and a button to download the cancellation CSV.
// *
// * @param lottery lottery the booking was won from.
// * @param campsite the booked campsite, shown in the card.
// * @param reservation the booking; decides whether it can still be cancelled.
// * @param onCancel called once the entrant confirms; returns true if the booking was cancelled.
// * @param onDownloadCsv called when the entrant taps "download cancellation CSV".
// * @param onBack called when Back is pressed.
// */
//@Composable
//fun ReservationDetailsView(
//    lottery: Lottery,
//    campsite: Campsite,
//    reservation: Reservation,
//    onCancel: () -> Boolean,
//    onDownloadCsv: () -> Unit,
//    onBack: () -> Unit,
//    context: Activity,
//    modifier: Modifier = Modifier,
//) {
//    var confirming by remember { mutableStateOf(false) }
//    var cancelled by remember { mutableStateOf(reservation.status == ReservationStatus.CANCELLED) }
//    val blockedReason = if (cancelled) null else ReservationCancellation.cancelBlockedReason(reservation)
//
//    Column(
//        modifier = modifier.fillMaxSize().padding(top = 5.dp),
//        verticalArrangement = Arrangement.Top,
//        horizontalAlignment = Alignment.CenterHorizontally,
//    ) {
//        Spacer(modifier = Modifier.height(5.dp))
//
//        EntrantScreenHeader(
//            context = context,
//            modifier = Modifier,
//            updateByUserSearch = { EntrantCampsiteController.toggleSearchResultsScreen(context, it) },
//        )
//
//        CampsiteDetailsCard(
//            modifier = Modifier.weight(1f),
//            lottery = lottery,
//            ExitHandler = onBack,
//            campsite = campsite,
//        )
//
//        if (cancelled) {
//            // Mockup "Cancelled Reservation": red badge + download cancellation CSV.
//            Text(
//                text = "Cancelled",
//                color = Color.White,
//                fontSize = 20.sp,
//                textAlign = TextAlign.Center,
//                modifier = Modifier
//                    .testTag("cancelledBadge")
//                    .padding(top = 16.dp)
//                    .width(220.dp)
//                    .background(Color(0xFFC0392B), pill)
//                    .padding(vertical = 10.dp),
//            )
//            OutlinedButton(
//                onClick = onDownloadCsv,
//                shape = pill,
//                modifier = Modifier.testTag("downloadCancellationCsv").padding(8.dp),
//            ) {
//                Icon(Icons.Outlined.Download, contentDescription = null)
//                Text("  download cancellation CSV", fontSize = 14.sp)
//            }
//        } else {
//            Button(
//                onClick = { confirming = true },
//                enabled = blockedReason == null,
//                shape = pill,
//                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC0392B), contentColor = Color.White),
//                modifier = Modifier.testTag("cancelReservationButton").padding(top = 16.dp, start = 16.dp, end = 16.dp),
//            ) {
//                Text("Cancel Reservation", fontSize = 20.sp)
//            }
//            Text(
//                text = blockedReason
//                    ?: ReservationCancellation.cancelDeadline(reservation).let {
//                        if (it.isBlank()) "" else "You can cancel until $it"
//                    },
//                color = Color.Gray,
//                fontSize = 12.sp,
//                textAlign = TextAlign.Center,
//                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("cancelHint"),
//            )
//        }
//
//        Button(
//            onClick = { toggleChatScreen(context, "", lottery.ownerId) },
//            shape = pill,
//            colors = ButtonDefaults.buttonColors(containerColor = Color.Gray, contentColor = Color.White),
//            modifier = Modifier.padding(16.dp),
//        ) {
//            Text("Message Owner", fontSize = 20.sp)
//        }
//    }
//
//    if (confirming) {
//        AlertDialog(
//            onDismissRequest = { confirming = false },
//            title = { Text("Are you sure?") },
//            dismissButton = { TextButton(onClick = { confirming = false }) { Text("Back") } },
//            confirmButton = {
//                TextButton(onClick = {
//                    cancelled = onCancel()
//                    confirming = false
//                }) { Text("Yes") }
//            },
//        )
//    }
//}
