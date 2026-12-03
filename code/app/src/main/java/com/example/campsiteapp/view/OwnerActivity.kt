package com.example.campsiteapp.view


import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.campsiteapp.controller.OwnerReservationsController
import com.example.campsiteapp.data.CampsitesDatabase
import com.example.campsiteapp.data.DeviceIDs
import com.example.campsiteapp.data.LotteryDatabase
import com.example.campsiteapp.model.ReservationDatabase
import com.example.campsiteapp.ui.theme.CampsiteAppTheme

class OwnerActivity: ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()


        val campsitesDatabase = CampsitesDatabase()
        val lotteryDatabase = LotteryDatabase()
        val reservationController = OwnerReservationsController()
        setContent {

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

            CampsiteAppTheme {

                if (deviceId.isNotEmpty()) {
                    OwnerHomeScreen(
                        campsitesDatabase,
                        lotteryDatabase,
                        deviceId = deviceId,
                        reservationController = reservationController,
                        onBack = { finish() }
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Waiting for device ID... if this never goes away, fetchDeviceId() is returning nothing.")
                    }
                }

            }
        }
    }
}