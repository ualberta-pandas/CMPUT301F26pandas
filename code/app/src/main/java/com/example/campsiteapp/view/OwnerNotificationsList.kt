package com.example.campsiteapp.view

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.campsiteapp.data.ProfileDatabase
import com.example.campsiteapp.model.User
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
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
fun OwnerNotificationsList(deviceId: String,profiles: List<User> = emptyList()) {
    var notifications by remember { mutableStateOf(emptyList<NotificationItem>()) }
    val profilesById = remember(profiles) { profiles.associateBy { it.deviceId } }
    val dateFormatter = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    DisposableEffect(deviceId) {
        if (deviceId.isBlank()) {
            notifications = emptyList()
            return@DisposableEffect onDispose {}
        }

        val listener = FirebaseFirestore.getInstance()
            .collection("notifications")
            .whereEqualTo("sender", deviceId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    Log.e("OwnerNotificationsList", "Failed to listen to notifications", error)
                    return@addSnapshotListener
                }
                notifications = snap?.documents
                    ?.mapNotNull { it.toObject(NotificationItem::class.java)?.copy(id = it.id) }
                    ?.sortedByDescending { it.dateSent }
                    ?: emptyList()
            }
        onDispose { listener.remove() }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(notifications, key = { it.id }) { item ->
            val senderName = profilesById[item.sender]?.name?.takeIf { it.isNotBlank() }
                ?: item.sender
            val receiverName = profilesById[item.receiver]?.name?.takeIf { it.isNotBlank() }
                ?: "Unnamed Entrant"

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("From: You", style = MaterialTheme.typography.titleSmall)
                    Text("To: $receiverName", style = MaterialTheme.typography.titleSmall)
                    Text(item.description, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = item.dateSent?.toDate()?.let { dateFormatter.format(it) } ?: "",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}