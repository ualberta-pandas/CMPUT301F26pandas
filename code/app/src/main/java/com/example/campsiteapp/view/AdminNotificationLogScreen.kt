/*
 * Admin log of every notification sent, with who sent it and who received it.
 */
package com.example.campsiteapp.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.campsiteapp.R
import com.example.campsiteapp.controller.LoggedNotification
import com.example.campsiteapp.model.User
import com.example.campsiteapp.view.components.ScreenScaffold

/**
 * Screen listing every notification, newest first.
 *
 * @param notifications notifications to show.
 * @param profiles profiles used to name the senders and receivers.
 * @param onUserClick called when a sender or receiver is tapped.
 * @param onBack called when Back is pressed.
 */
@Composable
fun AdminNotificationLogScreen(
    notifications: List<LoggedNotification>,
    profiles: List<User>,
    onUserClick: (User) -> Unit,
    onBack: () -> Unit,
) {
    ScreenScaffold(title = stringResource(R.string.notification_log_title), onBack = onBack) { padding ->
        LazyColumn(modifier = Modifier.padding(padding)) {
            items(notifications, key = { it.id }) { notification ->
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(stringResource(R.string.quoted, notification.description))
                    Text(formatSentTime(notification.sentAt), color = Color.Gray)
                    UserLine(R.string.sent_to, notification.receiverId, profiles, onUserClick)
                    UserLine(R.string.sent_by, notification.senderId, profiles, onUserClick)
                }
                HorizontalDivider()
            }
        }
    }
}

/**
 * A label followed by the user's name in bold. The name is only tappable while the user has a profile.
 */
@Composable
private fun UserLine(label: Int, userId: String, profiles: List<User>, onUserClick: (User) -> Unit) {
    val user = profiles.find { it.deviceId == userId }
    Row {
        Text(stringResource(label))
        Text(
            user?.name?.ifBlank { null } ?: userId,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable(enabled = user != null) { user?.let(onUserClick) },
        )
    }
}
