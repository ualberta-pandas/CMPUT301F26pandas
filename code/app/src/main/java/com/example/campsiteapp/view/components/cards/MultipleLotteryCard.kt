package com.example.campsiteapp.view.components.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery

@Composable
fun MultipleLotteryCard(
    lottery: Lottery,
    campsites: List<Campsite>,
    onClickEvent: (Lottery) -> Unit,
    getTextAttributes: (Lottery) -> Pair<String, Color>,
) {
    val status = getTextAttributes(lottery)
    val maxGuests = campsites.maxOfOrNull { it.occupancy }?.toInt() ?: 0
    val totalCount = campsites.sumOf { it.ratingCount }
    val ratingText = if (totalCount > 0)
        "%.1f/5".format(campsites.sumOf { it.ratingSum }.toDouble() / totalCount)
    else "No rating yet"

    Box(
        modifier = Modifier
            .size(width = 350.dp, height = 170.dp)
            .border(1.dp, Color.LightGray, RoundedCornerShape(14.dp))
            .clickable { onClickEvent(lottery) }
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("${campsites.size} campsites", fontSize = 18.sp)
            Text(
                campsites.joinToString { it.name },
                fontSize = 12.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text("Maximum up to $maxGuests - $ratingText", fontSize = 12.sp)
            Text("Available ${lottery.bookingStartDate} - ${lottery.bookingEndDate}", fontSize = 12.sp)
            Text(
                text = "${status.first} - multiple lottery",
                color = Color.Black, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .width(300.dp)
                    .height(32.dp)
                    .background(status.second, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}