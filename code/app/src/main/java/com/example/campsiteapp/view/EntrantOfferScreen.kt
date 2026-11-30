package com.example.campsiteapp.view

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.IntentCompat
import com.example.campsiteapp.controller.EntrantOfferController
import com.example.campsiteapp.data.DeviceIDs
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.ui.theme.CampsiteAppTheme
import com.example.campsiteapp.view.components.CampsiteDetailsCard
import com.example.campsiteapp.view.components.EntrantScreenHeader

private val pill = RoundedCornerShape(50)

class EntrantOfferScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val lottery = IntentCompat.getSerializableExtra(intent, "lottery", Lottery::class.java)
            ?: error("EntrantOfferScreen needs a lottery extra")
        val hasOffer = intent.getBooleanExtra("hasOffer", false)

        setContent {
            val context = LocalContext.current
            val deviceId by produceState(initialValue = "") {
                value = DeviceIDs(context).fetchDeviceId() ?: ""
            }

            CampsiteAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    if (deviceId.isNotEmpty()) EntrantOfferView(
                        lottery = lottery,
                        hasOffer = hasOffer,
                        deviceId = deviceId,

                        acceptUserOffer = { deviceId, lottery, startDate, endDate ->
                            EntrantOfferController.entrantAcceptOfferHandler(
                                deviceId, lottery, startDate, endDate
                            )
                        },

                        rejectUserOffer = { deviceId, lottery ->
                            EntrantOfferController.entrantRejectOfferHandler(deviceId, lottery)
                        },

                        downloadUserOffer = { deviceId, reservation ->
                            EntrantOfferController.downloadUserOffer(
                                this@EntrantOfferScreen, deviceId, reservation
                            )
                        },

                        loadBookedDays = { lottery, deviceId, onResult ->
                            EntrantOfferController.loadBookedDays(lottery, deviceId, onResult)
                        },

                        modifier = Modifier.padding(innerPadding),
                        context = this@EntrantOfferScreen
                    )
                }
            }
        }
    }
}

@Composable
fun EntrantOfferView(
    context: Activity,
    lottery: Lottery,
    hasOffer: Boolean,
    deviceId: String,

    acceptUserOffer: (deviceId: String, lottery: Lottery, startDate: String, endDate: String) -> Reservation,
    rejectUserOffer: (deviceId: String, lottery: Lottery) -> Unit,
    downloadUserOffer: (deviceId: String, reservation: Reservation) -> Unit,
    loadBookedDays: (lottery: Lottery, deviceId: String, onResult: (Set<String>) -> Unit) -> Unit,

    modifier: Modifier = Modifier
) {
    val offerAccepted = remember { mutableStateOf(false) }
    val offerRejected = remember { mutableStateOf(false) }
    val reservation = remember { mutableStateOf<Reservation?>(null) }

    // Starts as the full booking period. Replace these when you add a date picker.
    val startDate = remember { mutableStateOf(lottery.bookingStartDate) }
    val endDate = remember { mutableStateOf(lottery.bookingEndDate) }
    val bookedDays = remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(lottery.id, deviceId) {
        loadBookedDays(lottery, deviceId) { bookedDays.value = it }
    }

    Column(
        modifier = modifier.fillMaxSize()
            .padding(top = 5.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(5.dp))

        EntrantScreenHeader(
            context = context,
            modifier = Modifier,
            updateByUserSearch = {}
        )

        CampsiteDetailsCard(
            modifier = Modifier.weight(1f),
            campsite = lottery.campsite,
            ExitHandler = {}
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
        ) {
            Text(
                text = "Select Dates",
                modifier = Modifier
                    .border(1.dp, Color.Black, pill)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                fontSize = 13.sp
            )

            Text(
                text = "Select Guest Count",
                modifier = Modifier
                    .border(1.dp, Color.Black, pill)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                fontSize = 13.sp
            )
        }

        if (hasOffer && !offerAccepted.value && !offerRejected.value) {
            AcceptRejectOffer(
                lottery = lottery,
                acceptUserOffer = acceptUserOffer,
                rejectUserOffer = rejectUserOffer,
                offerAccepted = offerAccepted,
                offerRejected = offerRejected,
                reservation = reservation,
                deviceId = deviceId,
                startDate = startDate.value,
                endDate = endDate.value,
                bookedDays = bookedDays.value
            )
        }

        if (offerAccepted.value || offerRejected.value) {
            DownloadOffer(
                downloadUserOffer = downloadUserOffer,
                offerRejected = offerRejected,
                deviceId = deviceId,
                reservation = reservation
            )
        }
    }
}

@Composable
fun AcceptRejectOffer(
    lottery: Lottery,
    acceptUserOffer: (String, Lottery, String, String) -> Reservation,
    rejectUserOffer: (String, Lottery) -> Unit,

    offerAccepted: MutableState<Boolean>,
    offerRejected: MutableState<Boolean>,
    reservation: MutableState<Reservation?>,

    deviceId: String,
    startDate: String,
    endDate: String,
    bookedDays: Set<String>
) {
    val datesTaken = startDate in bookedDays || endDate in bookedDays

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Offer Deadline ${lottery.bookingEndDate}",
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }

    if (datesTaken) {
        Text(
            text = "Some of these dates are already booked by another winner.",
            modifier = Modifier.padding(horizontal = 16.dp),
            fontSize = 13.sp
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
    ) {
        Button(
            onClick = {
                offerAccepted.value = true
                offerRejected.value = false
                reservation.value = acceptUserOffer(deviceId, lottery, startDate, endDate)
            },
            enabled = !datesTaken,
            shape = pill,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB5C7BE)),
            modifier = Modifier
                .weight(1f)
                .padding(8.dp)
                .height(40.dp)
        ) {
            Text(text = "Accept Offer", fontSize = 16.sp)
        }

        Button(
            onClick = {
                offerRejected.value = true
                offerAccepted.value = false
                rejectUserOffer(deviceId, lottery)
            },
            shape = pill,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC0392B)),
            modifier = Modifier
                .weight(1f)
                .padding(8.dp)
                .height(40.dp)
        ) {
            Text(text = "Reject Offer", fontSize = 16.sp)
        }
    }
}

@Composable
fun DownloadOffer(
    downloadUserOffer: (deviceId: String, reservation: Reservation) -> Unit,
    offerRejected: MutableState<Boolean>,

    deviceId: String,
    reservation: MutableState<Reservation?>
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
    ) {
        Text(
            text = if (!offerRejected.value) "Offer Accepted" else "Offer Rejected",
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .padding(8.dp)
                .background(
                    if (!offerRejected.value) Color(0xFFB5C7BE) else Color(0xFFE5A9A9),
                    pill
                )
                .height(40.dp)
                .wrapContentHeight(Alignment.CenterVertically)
        )
    }

    if (!offerRejected.value) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
        ) {
            OutlinedButton(
                onClick = {
                    reservation.value?.let { downloadUserOffer(deviceId, it) }
                },
                shape = pill,
                modifier = Modifier
                    .width(64.dp)
                    .padding(8.dp)
                    .height(40.dp)
            ) {
                Icon(Icons.Outlined.Download, contentDescription = "download confirmation CSV")
            }
        }
    }
}