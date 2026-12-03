package com.example.campsiteapp.view

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton

import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campsiteapp.ui.theme.CampsiteAppTheme

import com.example.campsiteapp.model.Lottery

import com.example.campsiteapp.controller.EntrantCampsiteController

import com.example.campsiteapp.controller.EntrantCampsiteController.toggleSearchResultsScreen
import com.example.campsiteapp.controller.EntrantCampsiteController.toggleCampsiteDetailsScreen
import com.example.campsiteapp.view.components.EntrantScreenHeader
import java.time.LocalDate

import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Quad
import com.example.campsiteapp.view.components.cards.CampsiteCard
private val pill = RoundedCornerShape(50)

class CampsiteListScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // TODO: get these from your controllers /

        val searchResult = Quad(
            intent.getStringExtra("search") ?: "",
            intent.getStringExtra("location") ?: "",
            intent.getStringExtra("dates") ?: "",
            intent.getStringExtra("guests")?:""
        )

        // One row per unique campsite (paired with the first lottery it was found in)
        val results: List<Pair<Lottery, Campsite>> =
            EntrantCampsiteController.getLotteryResultsBySearch(searchResult)
                .flatMap { result ->
                    result.matchingCampsites.map { campsite -> Pair(result.lottery, campsite) }
                }
                .distinctBy { (_, campsite) -> campsite.id }

        setContent {
            CampsiteAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    CampsiteListView(
                        modifier = Modifier.padding(innerPadding),
                        updateByUserSearch = { newSearch ->
                            toggleSearchResultsScreen(this@CampsiteListScreen, newSearch)
                            finish()
                        },
                        onLotteryClick = { lotteryId, campsiteId ->
                            toggleCampsiteDetailsScreen(this@CampsiteListScreen, lotteryId, campsiteId)
                        },

                        results = results,
                        openProfileScreen = { EntrantCampsiteController.toggleProfileScreen(this@CampsiteListScreen) },
                        openAdminScreen = { EntrantCampsiteController.toggleAdminScreen(this@CampsiteListScreen) },
                        openOwnerScreen = { EntrantCampsiteController.toggleOwnerScreen(this@CampsiteListScreen) },
                        openMenuScreen = {EntrantCampsiteController.toggleMenuScreen(this@CampsiteListScreen)},
                        context = this@CampsiteListScreen
                    )

                }
            }
        }
    }
}




@Composable
fun CampsiteListView(
    modifier: Modifier = Modifier,
    updateByUserSearch: (search: Quad<String,String, String, String>) -> Unit,
    onLotteryClick: (lotteryId: String, campsiteId: String) -> Unit,

    openProfileScreen: () -> Unit, // confirm if the user should be able to open their profile screen from here
    openOwnerScreen: () -> Unit,
    openAdminScreen: () -> Unit,
    openMenuScreen: () -> Unit,

    results: List<Pair<Lottery, Campsite>>,
    context: Activity,
) {
    var entrantSearch by remember { mutableStateOf("") }
    var availableDates by remember { mutableStateOf("Select Dates") }
    var guestCount by remember { mutableStateOf("Guest Count") }
    var location by remember { mutableStateOf("") }
    val filters = Quad(entrantSearch,location,availableDates,guestCount)
    var menuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize()
            .padding(top = 5.dp),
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
            )

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = guestCount,
                modifier = Modifier
                    .border(1.dp, Color.Black, pill)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )

        }


        Spacer(modifier = Modifier.height(15.dp))

        val getTextAttributes: (Lottery) -> Pair<String, Color> = { lottery ->
            val currSize = lottery.waitlistMax - lottery.waitlist.size
            val limited = lottery.waitlistMax > 0
            val suffix = if (lottery.campsiteIds.size > 1) " - multiple lottery" else ""

            if (lottery.lotteryEndDate < LocalDate.now().toString()) {
                Pair("Lottery is closed", Color(0xFFD9B8B8))
            } else if (limited && currSize == 0) {
                Pair("Closed - No Space Left$suffix", Color(0xFFD9B8B8))
            } else if (limited && currSize < 2) {
                Pair("Open - 2 Spaces remaining$suffix", Color(0xFFE6DDB0))
            } else {
                Pair("Open - Many Spots$suffix", Color(0xFFB5C7BE))
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            results.forEach { (lottery, campsite) ->
                CampsiteCard(
                    lottery,
                    { if (it.lotteryEndDate >= LocalDate.now().toString()) onLotteryClick(it.id, campsite.id) },
                    getTextAttributes,
                    campsite
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}