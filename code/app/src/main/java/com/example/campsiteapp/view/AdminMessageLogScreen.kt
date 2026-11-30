/*
 * Admin list of every chat between two users. Tapping one opens its message log.
 */
package com.example.campsiteapp.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.campsiteapp.R
import com.example.campsiteapp.model.Chat
import com.example.campsiteapp.model.Message
import com.example.campsiteapp.model.User
import com.example.campsiteapp.view.components.ScreenScaffold
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Screen listing every chat by the names of its two users.
 *
 * @param chats chats to show.
 * @param profiles profiles used to name the users.
 * @param messages messages of the chat that is open.
 * @param onOpenChat called when a chat is tapped, so its messages can be loaded.
 * @param onCloseChat called when the open chat is closed.
 * @param onSenderClick called when the sender of a message is tapped.
 * @param onBack called when Back is pressed.
 */
@Composable
fun AdminMessageLogScreen(
    chats: List<Chat>,
    profiles: List<User>,
    messages: List<Message>,
    onOpenChat: (Chat) -> Unit,
    onCloseChat: () -> Unit,
    onSenderClick: (User) -> Unit,
    onBack: () -> Unit,
) {
    var openChat by remember { mutableStateOf<Chat?>(null) }

    ScreenScaffold(title = stringResource(R.string.message_logs_title), onBack = onBack) { padding ->
        LazyColumn(modifier = Modifier.padding(padding)) {
            items(chats, key = { it.chatId }) { chat ->
                Text(
                    stringResource(
                        R.string.chat_between,
                        nameOf(chat.userIds.getOrElse(0) { "" }, chat.userNames.getOrElse(0) { "" }, profiles),
                        nameOf(chat.userIds.getOrElse(1) { "" }, chat.userNames.getOrElse(1) { "" }, profiles),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openChat = chat }
                        .padding(16.dp),
                )
                HorizontalDivider()
            }
        }
    }

    openChat?.let { chat ->
        DisposableEffect(chat.chatId) {
            onOpenChat(chat)
            onDispose(onCloseChat)
        }
        MessageLogDialog(
            messages = messages,
            profiles = profiles,
            onSenderClick = onSenderClick,
            onDismiss = { openChat = null },
        )
    }
}

/**
 * Popup listing each message with its sender, the time and date it was sent, and its contents.
 * A sender is only tappable while they still have a profile.
 */
@Composable
private fun MessageLogDialog(
    messages: List<Message>,
    profiles: List<User>,
    onSenderClick: (User) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.message_log_title), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.close), color = Color.Gray)
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(messages, key = { it.messageId }) { message ->
                        val sender = profiles.find { it.deviceId == message.senderId }
                        Column(modifier = Modifier.testTag("message_${message.messageId}")) {
                            Row {
                                Text(
                                    nameOf(message.senderId, message.senderName, profiles),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable(enabled = sender != null) { sender?.let(onSenderClick) },
                                )
                                Text(stringResource(R.string.sent_at, formatSentTime(message.timestamp)))
                            }
                            if (message.messageText.isNotBlank()) Text(message.messageText)
                            if (message.image.isNotBlank()) {
                                AsyncImage(
                                    model = message.image,
                                    contentDescription = stringResource(R.string.uploaded_image),
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
                                    contentScale = ContentScale.Fit,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Name of the user with [userId]: their profile name, else the name saved in the chat, else the device ID.
 */
private fun nameOf(userId: String, savedName: String, profiles: List<User>): String =
    profiles.find { it.deviceId == userId }?.name?.ifBlank { null }
        ?: savedName.ifBlank { userId }

/**
 * Formats when a message or notification was sent as its local time and date, example: 14:03 2026-11-30.
 */
internal fun formatSentTime(timestamp: Timestamp?): String =
    timestamp?.let { SimpleDateFormat("HH:mm yyyy-MM-dd", Locale.getDefault()).format(it.toDate()) } ?: ""
