package com.example.campsiteapp.view

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.IntentCompat
import com.example.campsiteapp.controller.EntrantCampsiteController
import com.example.campsiteapp.controller.EntrantOfferController
import com.example.campsiteapp.data.DeviceIDs
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.ui.theme.CampsiteAppTheme
import com.example.campsiteapp.view.components.cards.CampsiteCard

class MultipleLotteryScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val lottery = IntentCompat.getSerializableExtra(intent, "lottery", Lottery::class.java)
        if (lottery == null) {
            finish()
            return
        }

        setContent {
            CampsiteAppTheme {
                val context = LocalContext.current
                val deviceId by produceState(initialValue = "") {
                    value = DeviceIDs(context).fetchDeviceId() ?: ""
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MultipleLotteryView(
                        modifier = Modifier.padding(innerPadding),
                        lottery = lottery,
                        deviceId = deviceId,
                        onBack = { finish() },
                        onCampsiteClick = { campsite, hasOffer ->
                            if (hasOffer) {
                                EntrantOfferController.toggleOfferScreen(
                                    this@MultipleLotteryScreen, lottery, campsite, true
                                )
                                finish()
                            } else {
                                EntrantCampsiteController.toggleCampsiteDetailsScreen(
                                    this@MultipleLotteryScreen, lottery.id, campsite.id
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun MultipleLotteryView(
    modifier: Modifier = Modifier,
    lottery: Lottery,
    deviceId: String,
    onBack: () -> Unit,
    onCampsiteClick: (Campsite, Boolean) -> Unit
) {
    val myPick = lottery.winners.firstOrNull { it.winnerId == deviceId }?.campsiteId.orEmpty()
    val campsites: List<Campsite> = lottery.campsiteIds
        .filter { myPick.isBlank() || it == myPick }
        .mapNotNull { EntrantCampsiteController.getCampsiteById(it) }
    val hasOffer = lottery.winners.any { it.winnerId == deviceId }

    val getTextAttributes: (Lottery) -> Pair<String, Color> = {
        if (hasOffer) {
            Pair("Campsite won - pick one, respond before ${lottery.bookingEndDate}", Color(0xFFE6DDB0))
        } else {
            Pair("Entered in lottery", Color(0xFFD9D9D9))
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "‹ back",
                modifier = Modifier
                    .border(1.dp, Color.Black, RoundedCornerShape(50))
                    .clickable { onBack() }
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
            Text("Multiple Campsite Lottery", fontSize = 18.sp)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (myPick.isNotBlank()) "Your campsite:" else if (hasOffer) "Choose the campsite you want to book:" else "Campsites in this lottery:",
                modifier = Modifier.padding(start = 16.dp, bottom = 12.dp).fillMaxWidth()
            )

            campsites.forEach { campsite ->
                CampsiteCard(
                    lottery = lottery,
                    onClickEvent = { onCampsiteClick(campsite, hasOffer) },
                    getTextAttributes = getTextAttributes,
                    campsite = campsite
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}