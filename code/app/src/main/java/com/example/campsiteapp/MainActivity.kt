package com.example.campsiteapp

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import com.example.campsiteapp.controller.PoolingSystem
import com.example.campsiteapp.view.EntrantHomeScreen
import com.example.campsiteapp.data.DeviceIDs
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore

class MainActivity : ComponentActivity() {
    private lateinit var deviceIds: DeviceIDs // Do not delete IMPORTANT(device id)

    /**
        Initializes the project. Checks for any lotteries that have exceeded their termination/end
        date, then starts the activity.
     **/

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        //check deviceIDs class for usage documentation
        deviceIds = DeviceIDs(applicationContext) // Do not delete IMPORTANT(device id)
        PoolingSystem.getTerminatedLotteries()

        startActivity(Intent(this, EntrantHomeScreen::class.java))
        finish()
    }
}




/*
    Entrant Issues:
    1. if the entrant isn't chosen for the lottery when the lottery ends
*/