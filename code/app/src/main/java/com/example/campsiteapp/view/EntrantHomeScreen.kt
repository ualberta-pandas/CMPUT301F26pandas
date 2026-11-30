package com.example.campsiteapp.view

import android.util.Log
import androidx.compose.material3.TextField
import androidx.compose.foundation.layout.heightIn
import android.app.Activity
import android.content.Intent
import android.os.Bundle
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LaunchedEffect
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

import com.example.campsiteapp.view.PastReservationsView
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.data.DeviceIDs
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.ui.theme.CampsiteAppTheme
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.campsiteapp.data.CampsitesDatabase
import com.example.campsiteapp.helper.parseDate
import com.example.campsiteapp.model.Quad
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.view.components.EntrantScreenHeader
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import okhttp3.internal.format
import java.time.format.DateTimeFormatter

private val pill = RoundedCornerShape(50)

class EntrantHomeScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            CampsiteAppTheme {
                val context = LocalContext.current
                val deviceId by produceState(initialValue = "") {
                    value = DeviceIDs(context).fetchDeviceId() ?: ""
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    EntrantHomeScreenView(
                        modifier = Modifier.padding(innerPadding),
                        updateByUserSearch = { search ->
                            EntrantCampsiteController.toggleSearchResultsScreen(this@EntrantHomeScreen, search)
                        },
                        deviceId = deviceId,

                        openEntrantOfferScreen = {lottery, hasOffer ->
                            EntrantOfferController.toggleOfferScreen(this@EntrantHomeScreen, lottery, hasOffer)
                        },

                        openReservationDetailsScreen = { reservation ->
                            EntrantCampsiteController.toggleReservationDetailsScreen(this@EntrantHomeScreen, reservation)
                        },

                        openPastReservationsScreen = {
                            context.startActivity(Intent(context, PastReservationsScreen::class.java))
                        },

                        openMessages = {
                            EntrantCampsiteController.toggleMessagesScreen(this@EntrantHomeScreen, deviceId)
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
    openEntrantOfferScreen: (lottery: Lottery, hasOffer: Boolean) -> Unit,
    openReservationDetailsScreen: (Reservation) -> Unit,
    openPastReservationsScreen: () -> Unit,
    openMessages: () -> Unit
) {
    var entrantSearch by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var availableDates by remember { mutableStateOf("Select Dates") }
    var guestCount by remember { mutableIntStateOf(0) }
    val filters = Quad(entrantSearch,location,availableDates,guestCount.toString())
    var menuOpen by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showGuests by remember { mutableStateOf(false) }

    Column(modifier = modifier
        .fillMaxSize()
        .padding(top = 5.dp)) {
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
                updateByUserSearch = updateByUserSearch,

            )
            Spacer(modifier = Modifier.height(8.dp))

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




            Row() {
                TextField(
                    value = location,
                    onValueChange = {location = it},
                    label = { Text("Location") }
                )

            }

            Spacer(modifier = Modifier.height(64.dp))

            val reservations = EntrantCampsiteController.getReservationsById(deviceId)
            val lotteries = EntrantCampsiteController.getLotteriesById(deviceId)
            android.util.Log.d("HOME", "deviceId=$deviceId lotteries=${lotteries.size}")


            Text("Your Confirmed Bookings", modifier = Modifier.padding(start = 16.dp))
            DisplayBookingsAsCards(
                modifier = Modifier.fillMaxWidth(),
                reservations = reservations,
                onReservationEvent = openReservationDetailsScreen
            )

            Spacer(modifier = Modifier.height(32.dp))
            Text("Your Pending Bookings", modifier = Modifier.padding(start = 16.dp))

            DisplayPendingBookingsAsCards (
                modifier = Modifier.fillMaxWidth(),
                lotteries = lotteries,
                onClickEvent = { lottery ->
                    val hasOffer: Boolean = deviceId in lottery.winners
                    openEntrantOfferScreen(lottery, hasOffer)
                },
                getTextAttributes = { lottery ->
                    if (deviceId in lottery.winners) {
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

    val campsitesDb = remember { CampsitesDatabase() }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally,

        ){
        reservations.forEach { reservation ->
            val campsite = campsitesDb.campsites
                .find { it.id == reservation.campsite.id } ?: reservation.campsite
            Box(
                modifier = Modifier
                    .size(width = 350.dp, height = 170.dp)
                    .border(1.dp, Color.LightGray, RoundedCornerShape(14.dp))
                    .clickable { onReservationEvent(reservation) }
            ) {
                Column(
                    modifier = Modifier
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    Text(text = campsite.name, fontSize = 18.sp)
                    Text(text = campsite.address, fontSize = 12.sp, color = Color.Gray)

                    val averageRating = if (campsite.ratingCount > 0) {
                        "%.1f".format(campsite.ratingSum.toDouble() / campsite.ratingCount)
                    } else {
                        "0.0"
                    }

                    Text(
                        text = "Maximum ${campsite.occupancy} occupancy - $averageRating stars",
                        fontSize = 12.sp
                    )
                    Text(text = "Available from ${campsite.startDate}", fontSize = 12.sp)

                    val status: Pair<String, Color> = Pair(
                        "Booked - Cancel Before ${campsite.startDate}",
                        Color(0xFFB5C7BE)
                    )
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

                Spacer(modifier = Modifier.height(12.dp))
            }
        }

    }

}
@Composable
fun DisplayCampsitesAsCards(
    modifier: Modifier = Modifier,
    campsites: List<Campsite>,
    deviceId: String,
    toggleCampsiteDetailsScreen: (Campsite) -> Unit
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        campsites.forEach { campsite ->
            CampsiteCard(campsite, deviceId, toggleCampsiteDetailsScreen)
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private fun parseLotteryDate(text: String): LocalDate? {
    for (pattern in listOf("yyyy-MM-dd", "dd/MM/yyyy")) {
        try {
            return LocalDate.parse(text.trim(), DateTimeFormatter.ofPattern(pattern))
        } catch (e: Exception) { }
    }
    return null
}

suspend fun getCampsiteStatus(campsite: Campsite, deviceId: String): Pair<String, Color>? {
    val db = FirebaseFirestore.getInstance()

    // 1. Reservation made by this device for this campsite
    val reservationDoc = db.collection("reservations")
        .whereEqualTo("campsite.id", campsite.id)
        .whereEqualTo("entrantId", deviceId)
        .limit(1)
        .get()
        .await()
        .documents
        .firstOrNull()

    if (reservationDoc != null) {
        val startDateText = parseLotteryDate(campsite.startDate)
            ?.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
            ?: campsite.startDate

        return Pair("Booked - Cancel Before $startDateText", Color(0xFFB5C7BE))
    }

    // 2. All lotteries of this campsite, then pick the one to show:
    //    the newest active one, otherwise the newest one that ended
    val lotteries = db.collection("lotteries")
        .whereEqualTo("campsite.id", campsite.id)
        .get()
        .await()
        .toObjects(Lottery::class.java)

    val today = LocalDate.now()

    val lottery = lotteries
        .filter { (parseLotteryDate(it.lotteryEndDate) ?: LocalDate.MIN) >= today }
        .maxByOrNull { parseLotteryDate(it.lotteryStartDate) ?: LocalDate.MIN }
        ?: lotteries.maxByOrNull { parseLotteryDate(it.lotteryStartDate) ?: LocalDate.MIN }

    // 3. No lottery at all
    if (lottery == null) {
        return Pair("No Active Lottery", Color(0xFFD9D9D9))
    }

    // 4. User is already on the waitlist
    if (lottery.waitlist.contains(deviceId)) {
        return Pair("Entered lottery - on waitlist", Color(0xFFE6DDB0))
    }

    val endDate = parseLotteryDate(lottery.lotteryEndDate)
    val endDateText = endDate?.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        ?: lottery.lotteryEndDate

    return when {
        endDate != null && endDate.isBefore(today) -> Pair("Lottery Ended", Color(0xFFE57373))
        lottery.isFull() -> Pair("Lottery Full", Color(0xFFFFB74D))
        else -> Pair("Active - Enter Before $endDateText", Color(0xFFB5C7BE))
    }
}

@Composable
fun CampsiteCard(campsite: Campsite, deviceId: String, toggleCampsiteDetailsScreen: (Campsite) -> Unit) {

    var status by remember(campsite.id, deviceId) {
        mutableStateOf<Pair<String, Color>?>(null)
    }

    LaunchedEffect(campsite.id, deviceId) {
        status = getCampsiteStatus(campsite, deviceId)
    }

    val startDateText = runCatching {
        LocalDate.parse(campsite.startDate, DateTimeFormatter.ofPattern("yyyy-MM-dd"))
    }.recoverCatching {
        LocalDate.parse(campsite.startDate, DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    }.map {
        it.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    }.getOrDefault(campsite.startDate)

    Box(
        modifier = Modifier
            .width(350.dp)
            .heightIn(min = 170.dp)
            .border(1.dp, Color.LightGray, RoundedCornerShape(14.dp))
            .clickable(

                onClick = {toggleCampsiteDetailsScreen(campsite)}

            )
    ) {
        Column(
            modifier = Modifier.padding(16.dp, 12.dp)
        ) {
            Text(text = campsite.name, fontSize = 18.sp)
            Text(text = campsite.location, fontSize = 12.sp, color = Color.Gray)

            val averageRating = if (campsite.ratingCount > 0) {
                "%.1f".format(campsite.ratingSum.toDouble() / campsite.ratingCount)
            } else {
                "0.0"
            }

            Text(
                text = "Maximum ${campsite.occupancy} occupancy - $averageRating stars",
                fontSize = 12.sp
            )
            Text(text = "Available from $startDateText", fontSize = 12.sp)

            status?.let { (text, color) ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = text,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .background(color, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun DisplayPendingBookingsAsCards(modifier: Modifier = Modifier,
                            lotteries: List<Lottery>, onClickEvent: (Lottery) -> Unit,
                            getTextAttributes: (Lottery) -> Pair<String, Color>,
){

    val campsitesDb = remember { CampsitesDatabase() }


    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        lotteries.forEach { lottery ->
            val campsite = campsitesDb.campsites
                .find { it.id == lottery.campsite.id } ?: lottery.campsite
            val status: Pair<String, Color> = getTextAttributes(lottery)

            Box(modifier = Modifier
                .width(350.dp)
                .heightIn(min = 170.dp)
                .border(1.dp, Color.LightGray, RoundedCornerShape(14.dp))
                .clickable {
                    onClickEvent(lottery)
                }
            ){
                Column(
                    modifier = Modifier
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
                ){
                    Text(text = campsite.name, fontSize = 18.sp)
                    Text(text = campsite.address, fontSize = 12.sp, color = Color.Gray)

                    val averageRating = if(campsite.ratingCount>0){
                        "%.1f".format(campsite.ratingSum.toDouble()/campsite.ratingCount)
                    }else{
                        "0.0"
                    }


                    Text(text = "Maximum ${campsite.occupancy} occupancy - $averageRating stars",
                        fontSize = 12.sp)
                    Text(text = "Available from ${campsite.startDate}", fontSize = 12.sp)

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