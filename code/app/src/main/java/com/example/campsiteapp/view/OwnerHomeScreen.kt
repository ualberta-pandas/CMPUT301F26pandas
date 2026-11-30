package com.example.campsiteapp.view


import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.example.campsiteapp.controller.LotteryController
import com.example.campsiteapp.controller.OwnerReservationsController
import com.example.campsiteapp.data.CampsitesDatabase
import com.example.campsiteapp.data.DeviceIDs
import com.example.campsiteapp.data.LotteryDatabase
import com.example.campsiteapp.data.ReservationDatabase


@RequiresApi(Build.VERSION_CODES.O)
@Composable

fun OwnerHomeScreen(
    campsitesDatabase: CampsitesDatabase,
    lotteryDatabase: LotteryDatabase,
    reservationController: OwnerReservationsController,
    onBack: () -> Unit,
    deviceId: String
){

    val tabs = listOf("Manage", "Lottery", "Reservations")
    var selectedIndex by remember { mutableIntStateOf(0) }
    val lotteryController = remember(lotteryDatabase) { LotteryController(lotteryDatabase) }

    val context = LocalContext.current

    Log.d("DEVICE", "deviceId=$deviceId")

    Log.d("CHECK", "deviceId=[$deviceId] campsites=${campsitesDatabase.campsites.size} lotteries=${lotteryDatabase.lotteries.size}")

      Column(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Button(
                onClick = {
                    onBack()
                }
            ) { Text("<-") }
            Text(text = "My Campsites")

        }

        SecondaryTabRow(
            selectedTabIndex = selectedIndex,
            containerColor = Color.Transparent,
            divider = {},
            indicator = {
                Box(
                    Modifier
                        .tabIndicatorOffset(selectedIndex)
                        .padding(horizontal = 12.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF25402F))
                )
            }
        ) {
            tabs.forEachIndexed { index, label ->
                Tab(
                    selected = index == selectedIndex,
                    onClick = { selectedIndex = index },
                    text = { Text(label, fontWeight = FontWeight.SemiBold) },
                    selectedContentColor = MaterialTheme.colorScheme.onSurface,
                    unselectedContentColor =
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }

        when (selectedIndex) {
            0 -> if (deviceId.isNotEmpty()) OwnerCampsiteListScreen().CampsitesList(
                campsites = campsitesDatabase.campsites.filter { it.ownerId == deviceId },
                onAddCampsite = { campsitesDatabase.addCampsite(it) },
                onEditCampsite = { old, new ->

                    campsitesDatabase.updateCampsite(old, new)

                })

            // Owners only see and run lotteries for their own campsites.
            1 -> if (deviceId.isNotEmpty()) {
                val myCampsiteIds = campsitesDatabase.campsites
                    .filter { it.ownerId == deviceId }
                    .map { it.id }
                    .toSet()

                LotteryOwnerScreen().LotteryList(
                    lotteries = lotteryDatabase.lotteries.filter { lottery ->
                        lottery.ownerId == deviceId ||
                                lottery.campsite.ownerId == deviceId ||
                                lottery.campsiteIds.any { it in myCampsiteIds }
                    },
                    campsites = campsitesDatabase.campsites,
                    currentOwnerId = deviceId,
                    onCreateLottery = { lotteryController.createLottery(it) },
                    onUpdateLottery = { lotteryController.updateLottery(it) }
                )
            }

            2 -> if (deviceId.isNotEmpty()) OwnerReservationsList().ReservationsList(
                activeReservations = reservationController.getReservationsById(deviceId),
                pasReservations = reservationController.getPastReservationsById(deviceId),
                cancelledReservations = reservationController.getCancelledReservationsById(deviceId)
            )


        }
}}






