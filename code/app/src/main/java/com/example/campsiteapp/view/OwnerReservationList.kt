package com.example.campsiteapp.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationDatabase
import com.example.campsiteapp.model.ReservationStatus

class OwnerReservationsList {

    @Composable
    fun ReservationsList(
        activeReservations: List<Reservation>,
        pasReservations: List<Reservation>,
        cancelledReservations: List<Reservation>,
        modifier: Modifier = Modifier
    ) {
        var selectedReservation by remember { mutableStateOf<Reservation?>(null) }

        LazyColumn(
            modifier = modifier
                .fillMaxWidth()
                .testTag("reservationsList")
        ) {

            // ---------- Active ----------
            item {
                Text(
                    "Active Reservations",
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp)
                )
            }

            itemsIndexed(activeReservations, key = { _, r -> r.id }) { index, reservation ->
                var showReject by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier
                        .testTag("reservationRow_$index")
                        .fillMaxWidth()
                        .padding(10.dp)
                        .border(2.dp, Color.Black, RoundedCornerShape(12.dp))
                        .padding(vertical = 20.dp)
                        .combinedClickable(
                            onDoubleClick = {},
                            onClick = { selectedReservation = reservation }
                        ),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .border(1.dp, Color.LightGray, RoundedCornerShape(14.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(reservation.campsite.name, fontSize = 18.sp)
                        Text("Booked from ${reservation.startDate} to ${reservation.endDate}", fontSize = 12.sp)
                        Text("Entrant name: ${reservation.entrantId}")
                        IconButton(
                            onClick = { showReject = true },
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color = Color.Red)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Reject reservation",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                if (showReject) {
                    Dialog(
                        onDismissRequest = { showReject = false },
                        properties = DialogProperties(usePlatformDefaultWidth = false)
                    ) {
                        Surface(shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(24.dp)) {
                                Text("Reject reservation")
                                Text("Are you sure you wanna reject reservation?")
                                Text(reservation.campsite.name, fontSize = 18.sp)
                                Text("Booked from ${reservation.startDate} to ${reservation.endDate}", fontSize = 12.sp)
                                Text("Entrant name: ${reservation.entrantId}")

                                Spacer(modifier = Modifier.height(16.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { showReject = false },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF757575),
                                            contentColor = Color.White
                                        )
                                    ) { Text("Cancel") }

                                    Button(
                                        onClick = {
                                            ReservationDatabase().deleteReservation(reservation.id)
                                            showReject = false
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFE53935),
                                            contentColor = Color.White
                                        )
                                    ) { Text("Reject") }
                                }
                            }
                        }
                    }
                }

                if (index < activeReservations.lastIndex) HorizontalDivider()
            }

            // ---------- Past ----------
            item {
                Text(
                    "Past Reservations",
                    modifier = Modifier.padding(start = 16.dp, top = 24.dp)
                )
            }

            itemsIndexed(pasReservations, key = { _, r -> r.id }) { index, reservation ->
                ReservationRow(
                    reservation = reservation,
                    index = index,
                    onClick = { selectedReservation = reservation }
                )
                if (index < pasReservations.lastIndex) HorizontalDivider()
            }

            // ---------- Cancelled ----------
            item {
                Text(
                    "Cancelled Reservations",
                    modifier = Modifier.padding(start = 16.dp, top = 24.dp)
                )
            }

            itemsIndexed(cancelledReservations, key = { _, r -> r.id }) { index, reservation ->
                ReservationRow(
                    reservation = reservation,
                    index = index,
                    onClick = { selectedReservation = reservation }
                )
                if (index < cancelledReservations.lastIndex) HorizontalDivider()
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ReservationRow(
    reservation: Reservation,
    index: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .testTag("reservationRow_$index")
            .fillMaxWidth()
            .padding(10.dp)
            .border(2.dp, Color.Black, RoundedCornerShape(12.dp))
            .padding(vertical = 20.dp)
            .combinedClickable(onDoubleClick = {}, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ReservationCard(reservation)
    }
}

@Composable
private fun ReservationCard(reservation: Reservation) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .border(1.dp, Color.LightGray, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(reservation.campsite.name, fontSize = 18.sp)
        Text(reservation.campsite.address, fontSize = 12.sp, color = Color.Gray)
        Text("Camped ${reservation.startDate} - ${reservation.endDate}", fontSize = 12.sp)
        Text(
            reservation.status.displayText,
            fontSize = 12.sp,
            color = if (reservation.status == ReservationStatus.COMPLETED) Color.Gray else Color.Red,
        )
    }
}