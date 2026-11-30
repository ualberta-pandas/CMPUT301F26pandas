/*
 * Admin access to the notification log: every notification sent in the app.
 *
 * Outstanding issues:
 * - Reads the "notifications" collection field by field since the Notification
 *   model stores dateSent as a String, while notifications are sent with a Timestamp.
 * - Notifications don't record their lottery or campsite, so the log can't link to them.
 */
package com.example.campsiteapp.controller

import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.firestore

/**
 * A notification in the notification log.
 *
 * @property id id of its notification document.
 * @property senderId device ID of the user who sent it.
 * @property receiverId device ID of the user it was sent to.
 * @property description text of the notification.
 * @property sentAt when it was sent, or null if unknown.
 */
data class LoggedNotification(
    val id: String,
    val senderId: String,
    val receiverId: String,
    val description: String,
    val sentAt: Timestamp?,
)

/**
 * Lets an admin browse every notification that has been sent.
 */
class NotificationAdminController {
    private val _notifications = mutableStateListOf<LoggedNotification>()

    /** All notifications, newest first. Updates when the collection changes. */
    val notifications: List<LoggedNotification>
        get() = _notifications

    init {
        Firebase.firestore.collection("notifications").addSnapshotListener { snapshots, error ->
            if (error != null) {
                Log.w(TAG, "Could not load notifications", error)
                return@addSnapshotListener
            }
            val loaded = snapshots?.documents.orEmpty().map { document ->
                LoggedNotification(
                    id = document.id,
                    senderId = document.get("sender") as? String ?: "",
                    receiverId = document.get("receiver") as? String ?: "",
                    description = document.get("description") as? String ?: "",
                    sentAt = document.get("dateSent") as? Timestamp,
                )
            }
            _notifications.clear()
            _notifications.addAll(loaded.sortedByDescending { it.sentAt })
        }
    }

    private companion object {
        const val TAG = "NotificationAdminController"
    }
}
