/*
 * Screen showing one of the entrant's confirmed bookings, where it can be cancelled.
 *
 * Outstanding issues:
 * - Downloading a cancellation CSV is not implemented yet.
 */
package com.example.campsiteapp.view

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.IntentCompat
import com.example.campsiteapp.controller.EntrantCampsiteController
import com.example.campsiteapp.controller.EntrantCampsiteController.toggleChatScreen
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.ui.theme.CampsiteAppTheme
import com.example.campsiteapp.view.components.cards.CampsiteDetailsCard
import com.example.campsiteapp.view.components.EntrantScreenHeader

/**
 * Activity that shows [ReservationDetailsView] for the reservation and lottery passed in its intent.
 */
class ReservationDetailsScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val reservation = IntentCompat.getSerializableExtra(intent, "reservation", Reservation::class.java)
        val lottery = IntentCompat.getSerializableExtra(intent, "lottery", Lottery::class.java)
        if (reservation == null || lottery == null) {
            finish()
            return
        }

        setContent {
            CampsiteAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ReservationDetailsView(
                        lottery = lottery,
                        onCancel = { EntrantCampsiteController.cancelReservation(reservation) },
                        onBack = ::finish,
                        context = this,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}

/**
 * Details of a confirmed booking with a button to cancel it.
 *
 * @param lottery lottery the booking was won from, whose campsite is shown.
 * @param onCancel called once the entrant confirms the cancellation.
 * @param onBack called when Back is pressed.
 */
@Composable
fun ReservationDetailsView(
    lottery: Lottery,
    onCancel: () -> Unit,
    onBack: () -> Unit,
    context: Activity,
    modifier: Modifier = Modifier,
) {
    var confirming by remember { mutableStateOf(false) }
    var cancelled by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize().padding(top = 5.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(5.dp))

        EntrantScreenHeader(
            context = context,
            modifier = Modifier,
            updateByUserSearch = { EntrantCampsiteController.toggleSearchResultsScreen(context, it) },
        )

        /*
        TO-DO: CampsiteDetailsCard requires the campsite, dont want to change too much of your code
        CampsiteDetailsCard(
            modifier = Modifier.weight(1f),
            lottery = lottery,
            ExitHandler = onBack,
        )

         */

        Button(
            onClick = { confirming = true },
            enabled = !cancelled,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC0392B), contentColor = Color.White),
            modifier = Modifier.padding(16.dp),
        ) {
            Text(if (cancelled) "Cancelled" else "Cancel Reservation", fontSize = 20.sp)
        }

        val onToggleChatScreen = {
            toggleChatScreen(context, "", lottery.ownerId)
        }

        Button(
            onClick = { onToggleChatScreen() },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Gray, contentColor = Color.White),
            modifier = Modifier.padding(16.dp),
        ) {
            Text("Message Owner", fontSize = 20.sp)
        }
    }

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Are you sure?") },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text("Back") } },
            confirmButton = {
                TextButton(onClick = {
                    onCancel()
                    cancelled = true
                    confirming = false
                }) { Text("Yes") }
            },
        )
    }
}
