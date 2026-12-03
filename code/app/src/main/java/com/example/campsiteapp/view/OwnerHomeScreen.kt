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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import com.example.campsiteapp.controller.LotteryController
import com.example.campsiteapp.controller.OwnerReservationsController
import com.example.campsiteapp.data.CampsitesDatabase
import com.example.campsiteapp.data.DeviceIDs
import com.example.campsiteapp.data.LotteryDatabase
import com.example.campsiteapp.data.ProfileDatabase
import com.example.campsiteapp.model.Owner
import com.example.campsiteapp.model.ReservationDatabase
import com.example.campsiteapp.model.User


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
    val reservationDatabase = remember { ReservationDatabase() }
    val profileDatabase = remember { ProfileDatabase() }
    val context = LocalContext.current

    Log.d("DEVICE", "deviceId=$deviceId")

    Log.d("CHECK", "deviceId=[$deviceId] campsites=${campsitesDatabase.campsites.size} lotteries=${lotteryDatabase.lotteries.size}")

      Column(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
          // Inside OwnerHomeScreen:
          Row(
              modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
          ) {
              Button(onClick = onBack) {
                  Text("<-")
              }
              Text(
                  text = "My Campsites",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold
              )
              NotificationBellButton(deviceId, profiles = profileDatabase.getProfiles())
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

                },
                reservations = reservationDatabase.reservations
            )

            // Owners see lotteries they created or that include any of their campsites.
            1 -> if (deviceId.isNotEmpty()) LotteryOwnerScreen().LotteryList(
                lotteries = lotteryDatabase.lotteries.filter { l ->
                    l.ownerId == deviceId || l.campsiteIds.any { id ->
                        campsitesDatabase.campsites.any { it.id == id && it.ownerId == deviceId }
                    }
                },
                campsites = campsitesDatabase.campsites,
                deviceId = deviceId,
                currentOwnerId = deviceId,
                profiles = profileDatabase.getProfiles(),
                onCreateLottery = { lotteryController.createLottery(it) },
                onUpdateLottery = { lotteryController.updateLottery(it) }
            )
            2 -> if (deviceId.isNotEmpty()) OwnerReservationsList().ReservationsList(
                activeReservations = reservationController.getReservationsById(deviceId),
                pasReservations = reservationController.getPastReservationsById(deviceId),
                cancelledReservations = reservationController.getCancelledReservationsById(deviceId)
            )


        }
}}



@Composable
fun NotificationBellButton(deviceId: String, profiles: List<User> = emptyList()) {
    var showDialog by remember { mutableStateOf(false) }

    IconButton(onClick = { showDialog = true }) {
        Icon(
            imageVector = Icons.Default.Notifications,
            contentDescription = "Notifications"
        )
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Notifications") },
            text = {
                // Constrain height so the LazyColumn scrolls cleanly inside the dialog
                Surface(modifier = Modifier.heightIn(max = 400.dp)) {
                    OwnerNotificationsList(deviceId = deviceId, profiles = profiles)
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}






