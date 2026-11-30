package com.example.campsiteapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.*

data class NotificationItem(
    val id: String = "",
    val sender: String = "",
    val receiver: String = "",
    val description: String = "",
    val dateSent: Timestamp? = null
)

@Composable
fun OwnerNotificationsList(deviceId: String) {
    var notifications by remember { mutableStateOf(emptyList<NotificationItem>()) }

    DisposableEffect(deviceId) {
        val listener = FirebaseFirestore.getInstance()
            .collection("notifications")
            .whereEqualTo("sender", deviceId)
            .orderBy("dateSent", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                notifications = snap?.documents?.mapNotNull {
                    it.toObject(NotificationItem::class.java)?.copy(id = it.id)
                } ?: emptyList()
            }
        onDispose { listener.remove() }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(notifications, key = { it.id }) { item ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("From: ${item.sender}", style = MaterialTheme.typography.titleSmall)
                    Text(item.description, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = item.dateSent?.toDate()?.let {
                            SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(it)
                        } ?: "",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}