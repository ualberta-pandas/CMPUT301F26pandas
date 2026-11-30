package com.example.campsiteapp.view

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.core.content.IntentCompat
import com.example.campsiteapp.controller.BookingAvailability
import com.example.campsiteapp.controller.EntrantOfferController
import com.example.campsiteapp.data.DeviceIDs
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.ui.theme.CampsiteAppTheme
import com.example.campsiteapp.view.components.cards.CampsiteDetailsCard
import com.example.campsiteapp.view.components.DateRangeDialog
import com.example.campsiteapp.view.components.EntrantScreenHeader
import com.example.campsiteapp.view.components.GuestCountDialog
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

import com.example.campsiteapp.model.Campsite

private val pill = RoundedCornerShape(50)

class EntrantOfferScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // TODO: get these from your controllers / intent
        val lottery = IntentCompat.getSerializableExtra(intent, "lottery", Lottery::class.java)
            ?: error("EntrantOfferScreen needs a lottery extra")

        val campsite = IntentCompat.getSerializableExtra(intent, "campsite", Campsite::class.java)
            ?: error("EntrantOfferScreen needs a campsite extra")

        val hasOffer = intent.getBooleanExtra("hasOffer", false)


        setContent {
            val context = LocalContext.current
            val deviceId by produceState(initialValue = "") {
                value = DeviceIDs(context).fetchDeviceId() ?: ""
            }
            var bookedDays by remember { mutableStateOf(emptySet<String>()) }
            LaunchedEffect(deviceId) {
                if (deviceId.isNotEmpty() && hasOffer) {
                    EntrantOfferController.loadBookedDays(lottery, campsite, deviceId) { bookedDays = it }
                }
            }

            CampsiteAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    if (deviceId.isNotEmpty()) EntrantOfferView(
                        lottery = lottery,
                        campsite = campsite,
                        hasOffer = hasOffer,
                        deviceId = deviceId,

                        bookedDays = bookedDays,
                        acceptUserOffer = { deviceId, lottery, campsite, startDate, endDate, guestCount ->
                            EntrantOfferController.entrantAcceptOfferHandler(deviceId, lottery, campsite, startDate, endDate, guestCount)
                        },


                        rejectUserOffer = {deviceId, lottery ->
                            EntrantOfferController.entrantRejectOfferHandler(deviceId, lottery)
                            // TODO: Controller here to reject the user offer
                        },

                        downloadUserOffer = { deviceId, reservation ->
                            val saved = EntrantOfferController.downloadUserOffer(this@EntrantOfferScreen, deviceId, reservation)
                            Toast.makeText(
                                this@EntrantOfferScreen,
                                if (saved != null) "Confirmation saved to Downloads" else "Couldn't save the CSV",
                                Toast.LENGTH_SHORT
                            ).show()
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
    campsite: Campsite,
    hasOffer: Boolean,
    deviceId: String,

    acceptUserOffer: (deviceId: String, lottery: Lottery, campsite: Campsite, startDate: String, endDate: String, guestCount: Int) -> Reservation,
    rejectUserOffer: (deviceId: String, lottery: Lottery) -> Unit,
    downloadUserOffer: (deviceId: String, reservation: Reservation) -> Unit,

    modifier: Modifier = Modifier,
    bookedDays: Set<String> = emptySet(),
) {

    val offerAccepted = remember { mutableStateOf(false) }
    val offerRejected = remember { mutableStateOf(false) }

    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }
    var selectedCount by remember { mutableIntStateOf(0) }

    var showReviewRulesPopup by remember { mutableStateOf(false) }
    var rulesReviewed by remember { mutableStateOf(false) }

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
            lottery = lottery,
            ExitHandler = {
                context.finish()
            },
            campsite
        )

        val reservation = remember { mutableStateOf<Reservation?>(null) }

        if (hasOffer && !offerAccepted.value && !offerRejected.value){
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
            ){
                var showPicker by remember { mutableStateOf(false) }
                var showGuestCount by remember { mutableStateOf(false)}

                var selectedDates by remember { mutableStateOf("Select Dates") }

                // A campsite without an occupancy set shouldn't cap guests at 0.
                val maxCount: Int = campsite.occupancy.toInt().takeIf { it > 0 } ?: Int.MAX_VALUE

                Text(
                    text = selectedDates,
                    modifier = Modifier
                        .border(1.dp, Color.Black, pill)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clickable {
                            showPicker = true
                        },
                    fontSize = 13.sp
                )

                if (showPicker) {
                    val (startLimit, endLimit) = BookingAvailability.bookableRange(lottery, campsite)
                    DateRangeDialog(
                        startLimit = startLimit,
                        endLimit = endLimit,
                        bookedDays = bookedDays,
                        onDismiss = { showPicker = false },
                        onConfirm = { start, end ->
                            startDate = start
                            endDate = end
                            selectedDates = "$start - $end"
                        }
                    )
                }

                Text(
                    text = if (selectedCount == 0) "Select Guest Count" else "Guest Count: $selectedCount",
                    modifier = Modifier
                        .border(1.dp, Color.Black, pill)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clickable {
                            showGuestCount = true
                        },

                    fontSize = 13.sp
                )

                if (showGuestCount){
                    GuestCountDialog(
                        onDismiss = { showGuestCount = false},
                        onCountChange = { selectedCount = it.coerceAtMost(maxCount) },
                        count = selectedCount
                    )
                }
            }

            val selectionError = BookingAvailability.offerSelectionError(
                startDate, endDate, selectedCount, lottery, campsite, bookedDays
            )
            if (selectionError != null) {
                Text(
                    text = selectionError,
                    color = Color.Gray,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().testTag("offerSelectionHint")
                )
            }

            AcceptRejectOffer(lottery, campsite, acceptUserOffer, rejectUserOffer,
                offerAccepted = offerAccepted,
                offerRejected = offerRejected,
                deviceId = deviceId,
                reservation = reservation,
                startDate = startDate,
                endDate = endDate,
                guestCount = selectedCount,
                canAccept = selectionError == null,
                reviewRulesPopup = {
                    showReviewRulesPopup = true
                },
                rulesReviewed = rulesReviewed
            )
        }

        if (showReviewRulesPopup){
            ReviewRulesPopup(
                campsite.rules,
                {
                    rulesReviewed = true
                    showReviewRulesPopup = false
                },
                {
                    rulesReviewed = false
                    showReviewRulesPopup = false
                }
            )
        }

        // After accepting, show what was booked (mockup: "Offer Accepted").
        val booked = reservation.value
        if (offerAccepted.value && booked != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
            ) {
                listOf(
                    "${booked.startDate} - ${booked.endDate}",
                    if (booked.guestCount == 1) "1 Guest" else "${booked.guestCount} Guests"
                ).forEach {
                    Text(
                        text = it,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .border(1.dp, Color.Black, pill)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (offerAccepted.value || offerRejected.value){
            DownloadOffer(
                downloadUserOffer,
                offerRejected,
                deviceId = deviceId,
                reservation = reservation
                )
        }
    }
}

@Composable
fun AcceptRejectOffer(
    lottery: Lottery,
    campsite: Campsite,
    acceptUserOffer: (deviceId: String, lottery: Lottery, campsite: Campsite, startDate: String, endDate: String, guestCount: Int) -> Reservation,
    rejectUserOffer: (String, Lottery) -> Unit,

    offerAccepted: MutableState<Boolean>,
    offerRejected: MutableState<Boolean>,
    reservation: MutableState<Reservation?>,
    startDate: String,
    endDate: String,
    deviceId: String,
    guestCount: Int = 0,
    canAccept: Boolean = true,
    reviewRulesPopup: () -> Unit,
    rulesReviewed: Boolean
){
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Offer Deadline ${lottery.bookingEndDate}",
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
    // Color(0xFFC0392B)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal= 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
    ) {

        var acceptClicked by remember { mutableStateOf(false) }
        Button(
            onClick = {
                reviewRulesPopup()
                acceptClicked = true
            },
            enabled = canAccept,
            shape = pill,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB5C7BE)),
            modifier = Modifier
                .testTag("acceptOfferButton")
                .weight(1f)
                .padding(8.dp)
                .height(40.dp)
        ) {
            Text(
                text = "Accept Offer",
                fontSize = 16.sp
            )
        }
        if ( rulesReviewed && acceptClicked ){
            offerAccepted.value = true
            offerRejected.value = false
            reservation.value = acceptUserOffer(deviceId, lottery, campsite, startDate, endDate, guestCount)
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
            Text(
                text = "Reject Offer",
                fontSize = 16.sp
            )
        }
    }
}

@Composable
fun DownloadOffer(
    downloadUserOffer: (deviceId: String, reservation: Reservation) -> Unit,
    offerRejected: MutableState<Boolean>,

    deviceId: String,
    reservation: MutableState<Reservation?>
){
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
    ){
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
                    reservation.value?.let { downloadUserOffer(deviceId, it) } // to handle the NULL value
                },
                shape = pill,
                modifier = Modifier
                    .testTag("downloadConfirmationCsv")
                    .padding(8.dp)
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null)
                Text("  download confirmation CSV", fontSize = 14.sp)
            }
        }
    }
}

/**
 * Displays popup prompting user confirmation
 *
 * Shows campsite rules and prompts user to confirm they have read them
 * Has different behavior for clicking off (not confirming) and pressing the confirm button
 *
 * @param rules the rules of the associated campsite
 * @param onConfirm callback for behavior upon confirming
 * @param onDismiss callback for behavior upon clicking off
 */
@Composable
fun ReviewRulesPopup(
    rules: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
){
    val modifier = Modifier
    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.3f))
    )
    Popup(
        alignment = Alignment.Center,
        //this does not confirm
        onDismissRequest = {
            onDismiss()
        }
    ) {
        Box(
            modifier
                .padding(16.dp)
                .fillMaxWidth()
                .background(Color.White, shape = RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier
                    .padding(16.dp)
            ) {
                Box(
                    modifier
                        .fillMaxWidth()
                ) {
                    Text(
                        "Review Campsite Rules",
                        modifier
                            .padding(4.dp)
                            .align(Alignment.Center)
                    )
                }

                Row(
                    modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(25.dp)
                    ) {
                        Text(
                            rules
                        )
                    }
                }
                Row(
                    modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    //confirm and close popup
                    Button(
                        onClick = {
                            onConfirm()
                        },
                        modifier.padding(4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.DarkGray,
                            contentColor = Color.White
                        )
                    ) {
                        Text("I have read the campsite rules")
                    }
                }
            }
        }
    }
}