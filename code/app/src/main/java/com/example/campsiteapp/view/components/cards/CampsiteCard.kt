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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery

@Composable
fun CampsiteCard(lottery: Lottery,
                 onClickEvent: (Lottery) -> Unit,
                 getTextAttributes: (Lottery) -> Pair<String, Color>,
                 campsite: Campsite
){
    val status: Pair<String, Color> = getTextAttributes(lottery)
    val ratingText = if (campsite.ratingCount > 0)
        "%.1f/5".format(campsite.ratingSum.toDouble() / campsite.ratingCount)
    else "No rating yet"

    Box(modifier = Modifier
        .size(width = 350.dp, height = 170.dp)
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
            Text(text = "Maximum ${campsite.occupancy} - $ratingText", fontSize = 12.sp)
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
}

