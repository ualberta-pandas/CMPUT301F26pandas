package com.example.campsiteapp.view

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.campsiteapp.controller.OwnerCampsiteController
import com.example.campsiteapp.data.DeviceIDs
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationDatabase
import com.example.campsiteapp.model.ReservationStatus

@RequiresApi(Build.VERSION_CODES.O)
class OwnerCampsiteListScreen {

    val ownerController = OwnerCampsiteController()
    val allReservations = ReservationDatabase().reservations



    @Composable
    fun CampsitesList(
        campsites: List<Campsite>,
        onAddCampsite: (Campsite) -> Unit,
        onEditCampsite: (Campsite, Campsite) -> Unit,
        reservations: List<Reservation> = emptyList()
    ) {




        var showDetails by remember { mutableStateOf(false) }
        var selectedCampsite by remember { mutableStateOf<Campsite?>(null) }
        var showRegistration by remember { mutableStateOf(false) }

        Box(modifier = Modifier.fillMaxSize()) {

            if(campsites.isEmpty()) {
                Text(
                    text = "No campsites yet",
                    modifier = Modifier
                        .align(Alignment.Center)
                        .testTag("no-campsites")
                )
            } else {


            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campsiteList")
            ) {
                itemsIndexed(campsites) { index, campsite ->

                    val bookedCount = remember(campsite.id, allReservations) {
                        allReservations.count {
                            (it.campsiteId == campsite.id || it.campsite.id == campsite.id) &&
                                    it.status == ReservationStatus.ACCEPTED
                        }
                    }
                    val availableSlots = (campsite.occupancy - bookedCount).coerceAtLeast(0.0)
                    val isAvailable = availableSlots > 0
                    val statusText = if (isAvailable) "Available" else "Full"
                    val statusColor = if (isAvailable) Color(0xFF4CAF50) else Color(0xFFE53935)

                    Spacer(modifier = Modifier.height(30.dp))
                    Row(
                        modifier = Modifier
                            .testTag("campsiteRow_$index")
                            .fillMaxWidth()
                            .padding(10.dp)
                            .border(
                                width = 2.dp,
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Black
                            )
                            .padding(vertical = 20.dp)
                            .combinedClickable(
                                onDoubleClick = {},
                                onClick = {
                                    selectedCampsite = campsite
                                    showDetails = true
                                }
                            ),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {

                        Column(
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Text(
                                text = campsite.name,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("campsiteName_$index")
                            )

                            Text(
                                text = campsite.location,
                                modifier = Modifier.testTag("campsiteLocation_$index")
                            )

                            Text(
                                text = campsite.occupancy.toString(),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("campsiteOccupancy_$index")
                            )

                            Text(
                                text = if (isAvailable) {
                                    "$availableSlots / ${campsite.occupancy} slots"
                                } else {
                                    "0 / ${campsite.occupancy} slots (Full)"
                                },
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("campsiteOccupancy_$index")
                            )

                            Text(
                                text = statusText,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .testTag("campsiteStatus_$index")
                                    .background(statusColor, shape = RoundedCornerShape(20.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )

                        }

                        Spacer(modifier = Modifier.width(80.dp))

                        val url = campsite.image
                        Column {
                            AsyncImage(
                                model = url,
                                contentDescription = "Campsite image",
                                modifier = Modifier
                                    .testTag("campsiteImage_$index")
                                    .fillMaxWidth()
                                    .height(200.dp),
                                contentScale = ContentScale.Crop
                            )
                        }

                        if (index < campsites.lastIndex) {
                            HorizontalDivider()
                        }
                    }
                }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Bottom
            ) {
                FloatingActionButton(
                    onClick = { showRegistration = true },
                    modifier = Modifier.testTag("addCampsiteButton")

                ) { Text(text = "+", fontSize = 20.sp) }
            }

            if (showRegistration) {
                Dialog(
                    onDismissRequest = { showRegistration = false },
                    properties = DialogProperties(
                        usePlatformDefaultWidth = false
                    )
                ) {
                    Box(modifier = Modifier.testTag("registrationDialog")) {
                        ownerController.RegisterCampsite(
                            onDismissRequest = { showRegistration = false },
                            onAddCampsite = onAddCampsite
                        )
                    }
                }
            }

            if (showDetails && selectedCampsite != null) {
                Dialog(
                    onDismissRequest = { showDetails = false },
                    properties = DialogProperties(
                        usePlatformDefaultWidth = false
                    )
                ) {
                    val bookedForSite = remember(selectedCampsite, allReservations) {
                        val siteId = selectedCampsite?.id.orEmpty()
                        allReservations.filter {
                            (it.campsiteId == siteId || it.campsite.id == siteId) &&
                                    it.status == ReservationStatus.ACCEPTED
                        }
                    }

                    OwnerCampsiteDetailsScreen().CampsiteDetailsScreen(
                        selectedCampsiteDetails = selectedCampsite,
                        onEditCampsite = onEditCampsite,
                        bookedReservations = bookedForSite,
                        onDismissRequest = {
                            showDetails = false
                            selectedCampsite = null
                        }
                    )
                }
            }
        }
    }
}