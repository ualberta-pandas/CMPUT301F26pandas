package com.example.campsiteapp.view

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campsiteapp.controller.EntrantCampsiteController
import com.example.campsiteapp.controller.EntrantOfferController
import com.example.campsiteapp.controller.ReservationCancellation

import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.data.DeviceIDs
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.Quad
import com.example.campsiteapp.ui.theme.CampsiteAppTheme
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.view.components.EntrantScreenHeader
import com.example.campsiteapp.view.components.cards.CampsiteCard
import com.example.campsiteapp.view.components.cards.MultipleLotteryCard
import com.google.firebase.firestore.FirebaseFirestore

private val pill = RoundedCornerShape(50)

class EntrantHomeScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            CampsiteAppTheme {
                val context = LocalContext.current
                val deviceId by produceState(initialValue = "") {
                    val id = try {
                        DeviceIDs(context).fetchDeviceId() ?: DeviceIDs(context).registerDeviceId()
                    } catch (e: Exception) {
                        Log.e("OWNER", "fetchDeviceId failed", e)
                        null
                    }
                    Log.d("OWNER", "fetchDeviceId returned: $id")
                    value = id ?: ""
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    EntrantHomeScreenView(
                        modifier = Modifier.padding(innerPadding),
                        updateByUserSearch = { search ->
                            EntrantCampsiteController.toggleSearchResultsScreen(this@EntrantHomeScreen, search)
                        },
                        deviceId = deviceId,

                        openEntrantOfferScreen = {lottery, campsite, hasOffer ->
                            EntrantOfferController.toggleOfferScreen(this@EntrantHomeScreen, lottery, campsite, hasOffer)
                        },

                        openReservationDetailsScreen = { reservation ->
                            EntrantCampsiteController.toggleReservationDetailsScreen(this@EntrantHomeScreen, reservation, reservation.campsiteId)
                        },

                        openPastReservationsScreen = {
                            context.startActivity(Intent(context, PastReservationsScreen::class.java))
                        },

                        openMessages = {
                            EntrantCampsiteController.toggleMessagesScreen(this@EntrantHomeScreen, deviceId)
                        },

                        openMultipleLotteryScreen = { lottery ->
                            EntrantCampsiteController.toggleMultipleLotteryScreen(this@EntrantHomeScreen, lottery)
                        },

                        context = this@EntrantHomeScreen,
                    )
                }
            }
        }
    }
}

@Composable
fun EntrantHomeScreenView(
    modifier: Modifier = Modifier,
    updateByUserSearch: (Quad<String, String, String, String>) -> Unit,
    deviceId: String,

    context: Activity,
    openEntrantOfferScreen: (lottery: Lottery, campsite: Campsite,  hasOffer: Boolean) -> Unit,
    openReservationDetailsScreen: (Reservation) -> Unit,
    openPastReservationsScreen: () -> Unit,
    openMessages: () -> Unit,
    openMultipleLotteryScreen: (Lottery) -> Unit
) {
    var entrantSearch by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var availableDates by remember { mutableStateOf("Select Dates") }
    var guestCount by remember { mutableIntStateOf(0) }
    val filters = Quad(entrantSearch, location, availableDates, guestCount.toString())
    var showDatePicker by remember { mutableStateOf(false) }
    var showGuests by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize().padding(top = 5.dp)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Top
        ) {

            Spacer(modifier = Modifier.height(5.dp))

            EntrantScreenHeader(
                context = context,
                modifier = Modifier,
                updateByUserSearch = updateByUserSearch
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row() {

                BasicTextField(
                    value = location,
                    onValueChange = { location = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { updateByUserSearch(filters) }),
                    textStyle = TextStyle(fontSize = 14.sp, color = Color.Black),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(1.dp, Color.LightGray, pill)
                        .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                    decorationBox = { innerTextField ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.weight(1f)) {
                                if (location.isEmpty()) {
                                    Text("campsite location", color = Color.Gray, fontSize = 14.sp)
                                }
                                innerTextField()
                            }
                        }
                    }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Text(
                    text = availableDates,
                    modifier = Modifier
                        .border(1.dp, Color.Black, pill)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clickable(
                            onClick = { showDatePicker = true }
                        )
                )


                val dateRangePickerState = rememberDateRangePickerState()
                var startDate by remember { mutableStateOf("") }
                var endDate by remember { mutableStateOf("") }

                if (showDatePicker) {
                    DatePickerDialog(
                        onDismissRequest = { showDatePicker = false },

                        confirmButton = {
                            Button(
                                onClick = {

                                    val start = dateRangePickerState.selectedStartDateMillis
                                    val end = dateRangePickerState.selectedEndDateMillis

                                    if (start != null && end != null) {
                                        val formatter = SimpleDateFormat(
                                            "dd/MM/yyyy",
                                            Locale.getDefault()
                                        )

                                        availableDates =
                                            "${formatter.format(Date(start))} - " +
                                                    formatter.format(Date(end))

                                        startDate = "${formatter.format(Date(start))}"
                                        endDate = "${formatter.format(Date(end))}"


                                    }


                                    showDatePicker = false
                                }
                            ) { Text("Ok") }
                        },

                        dismissButton = {
                            Button(
                                onClick = {
                                    showDatePicker = false
                                }
                            ) {
                                Text("Cancel")
                            }
                        }
                    ) {

                        DateRangePicker(state = dateRangePickerState)
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = "Guest Count: $guestCount",
                    modifier = Modifier
                        .border(1.dp, Color.Black, pill)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clickable(
                            onClick = { showGuests = true }
                        )
                )

                if (showGuests) {
                    Dialog(

                        onDismissRequest = { showGuests = false },
                        properties = DialogProperties(
                            usePlatformDefaultWidth = false
                        )
                    ) {
                        Surface(shape = RoundedCornerShape(16.dp)) {
                            Box(modifier = Modifier.padding(26.dp)) {

                                CounterView(
                                    count = guestCount,
                                    onCountChange = { guestCount = it },
                                    min = 1,
                                    max = 100
                                )
                            }

                        }
                    }
                }
            }




            Spacer(modifier = Modifier.height(64.dp))

            val reservations = EntrantCampsiteController.getReservationsById(deviceId)
            val lotteries = EntrantCampsiteController.getLotteriesById(deviceId)
            Log.d("HOME", "deviceId=$deviceId lotteries=${lotteries.size}")


            Text("Your Confirmed Bookings", modifier = Modifier.padding(start = 16.dp))
            DisplayBookingsAsCards(
                modifier = Modifier.fillMaxWidth(),
                reservations = reservations,
                onReservationEvent = openReservationDetailsScreen
            )

            Spacer(modifier = Modifier.height(32.dp))
            Text("Your Pending Bookings", modifier = Modifier.padding(start = 16.dp))

            DisplayCampsitesAsCards(modifier = Modifier.fillMaxWidth(), lotteries = lotteries, onClickEvent = { lottery ->
                val hasOffer: Boolean = lottery.winners.any { it.winnerId == deviceId }

                // Not a multiple lottery
                if (lottery.campsiteIds.size == 1) {
                    val campsite: Campsite? =
                        EntrantCampsiteController.getCampsiteById(lottery.campsiteIds[0])
                    if (campsite != null) {
                        openEntrantOfferScreen(lottery, campsite, hasOffer)
                    }
                } else {
                    openMultipleLotteryScreen(lottery)
                }

            },
                getTextAttributes = { lottery ->
                    if (lottery.winners.any { it.winnerId == deviceId }) {
                        Pair(
                            "Campsite won - respond before ${lottery.bookingEndDate}",
                            Color(0xFFE6DDB0)
                        )
                    } else if (lottery.lotteryEndDate <= LocalDate.now().toString()) {
                        Pair("Entered in lottery", Color(0xFFD9D9D9))
                    } else {
                        Pair("Entered in lottery", Color(0xFFD9D9D9))
                    }
                }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "See past reservations",
                modifier = Modifier
                    .border(1.dp, Color.Black, pill)
                    .clickable {
                        openPastReservationsScreen()
                    }
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )

            IconButton(onClick = {
                openMessages()
            }) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Messages"
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = "privacy policy",
                color = Color(0xFF909090),
                modifier = Modifier.clickable {}
            )

            Text(
                text = "terms & conditions",
                color = Color(0xFF909090),
                modifier = Modifier.clickable {}
            )
        }
    }
}


@Composable
fun CounterView(
    count: Int,
    onCountChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    min: Int = 0,
    max: Int = 20
) {
    Row(
        modifier = modifier
            .border(1.dp, Color.Black, pill)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { if (count > min) onCountChange(count - 1) },
            enabled = count > min
        ) {
            Icon(Icons.Default.Remove, contentDescription = "Less")
        }

        Text(text = "$count", fontSize = 16.sp)

        IconButton(
            onClick = { if (count < max) onCountChange(count + 1) },
            enabled = count < max
        ) {
            Icon(Icons.Default.Add, contentDescription = "More")
        }
    }
}
@Composable
fun DisplayBookingsAsCards(
    modifier: Modifier = Modifier,
    reservations: List<Reservation>,
    onReservationEvent: (Reservation) -> Unit,
){
    /*
        the firestore document doesn't keep the serialized object, so
        reservationDB needs to fetch the campsite using the campsiteId as a column
    */

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,

        ){
        reservations.forEach { reservation ->
            val campsite: Campsite? = EntrantCampsiteController.getCampsiteById(reservation.campsiteId)
            val ratingText = if ((campsite?.ratingCount ?: 0) > 0)
                "%.1f/5".format(campsite!!.ratingSum.toDouble() / campsite.ratingCount)
            else "No rating yet"


            Box(
                modifier = Modifier
                    .size(width = 350.dp, height = 190.dp)
                    .border(1.dp, Color.LightGray, RoundedCornerShape(14.dp))
                    .clickable { onReservationEvent(reservation) }
            ) {
                Column(
                    modifier = Modifier
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    Text(text = campsite?.name ?: "", fontSize = 18.sp)
                    Text(text = campsite?.address ?: "", fontSize = 12.sp, color = Color.Gray)
                    Text(text = "Camping ${reservation.startDate} - ${reservation.endDate}", fontSize = 12.sp)
                    Text(
                        text = "Maximum ${campsite?.occupancy ?: ""} - $ratingText",
                        fontSize = 12.sp
                    )
                    Text(text = "Available from ${campsite?.startDate ?: ""}", fontSize = 12.sp)

                    val deadline = ReservationCancellation.cancelDeadline(reservation)
                    val status: Pair<String, Color> = when {
                        deadline.isBlank() -> Pair("Booked", Color(0xFFB5C7BE))
                        ReservationCancellation.canCancel(reservation) ->
                            Pair("Booked - Cancel before $deadline", Color(0xFFB5C7BE))
                        else -> Pair("Booked - Can no longer cancel", Color(0xFFB5C7BE))
                    }
                    Text(
                        text = status.first,
                        color = Color.Black,
                        modifier = Modifier
                            .width(300.dp)
                            .height(32.dp)
                            .background(status.second, RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

}
@Composable
fun DisplayCampsitesAsCards(modifier: Modifier = Modifier,
                            lotteries: List<Lottery>, onClickEvent: (Lottery) -> Unit,
                            getTextAttributes: (Lottery) -> Pair<String, Color>,
){
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        lotteries.forEach { lottery ->
            val campsiteList: List<Campsite> = lottery.campsiteIds.mapNotNull { EntrantCampsiteController.getCampsiteById(it) }

            if (campsiteList.size == 1){
                CampsiteCard(lottery, onClickEvent, getTextAttributes, campsiteList[0])
            } else {
                MultipleLotteryCard(lottery, campsiteList, onClickEvent, getTextAttributes)
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}


fun seedTestData(ownerId: String) {
    val db = FirebaseFirestore.getInstance()

    fun campsite(name: String, lat: String, lng: String, occupancy: Double): String {
        val ref = db.collection("campsites").document()
        ref.set(hashMapOf(
            "id" to ref.id, "name" to name, "location" to "Edmonton, AB",
            "address" to "123 Test Rd, Edmonton, AB", "description" to "$name (seeded)",
            "rules" to "No loud music after 10pm.", "tags" to "test", "price" to "40",
            "status" to "Open", "image" to "", "owner" to "Test Owner", "ownerId" to ownerId,
            "latitude" to lat, "longitude" to lng,
            "startDate" to "2026-12-15", "endDate" to "2027-04-15",
            "occupancy" to occupancy, "rating" to 4.5
        ))
        return ref.id
    }

    fun lottery(campsiteIds: List<String>, winnerCampsiteId: String) {
        val ref = db.collection("lotteries").document()
        ref.set(hashMapOf(
            "id" to ref.id, "ownerId" to ownerId, "campsiteIds" to campsiteIds,
            "lotteryStartDate" to "2026-11-25", "lotteryEndDate" to "2026-12-10",
            "bookingStartDate" to "2026-12-15", "bookingEndDate" to "2027-03-31",
            "numWinners" to 1, "waitlistMax" to 0, "status" to "Open",
            "waitlist" to listOf(ownerId),
            "winners" to listOf(mapOf("winnerId" to ownerId, "campsiteId" to winnerCampsiteId))
        ))
    }

    // Test 1: single lottery, winner already tied to its one campsite
    val t1 = campsite("Test 1", "53.5461", "-113.4938", 6.0)
    lottery(listOf(t1), t1)

    // Test 2: multiple lottery, winner has not chosen a campsite yet
    val t2a = campsite("Test 2 - Campsite A", "53.5500", "-113.5000", 4.0)
    val t2b = campsite("Test 2 - Campsite B", "53.5600", "-113.5100", 8.0)
    lottery(listOf(t2a, t2b), "")
}