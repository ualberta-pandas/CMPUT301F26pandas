/*
 * Admin access to the message logs: every chat between two users and the
 * messages sent in it.
 *
 * Outstanding issues:
 * - Reads the "chats" collection directly since MessagesDatabase only lists
 *   the chats of one user.
 */
package com.example.campsiteapp.controller

import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import com.example.campsiteapp.model.Chat
import com.example.campsiteapp.model.Message
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore

/**
 * Lets an admin browse every chat and read its messages.
 */
class MessageAdminController {
    private val chatsRef = Firebase.firestore.collection("chats")
    private val _chats = mutableStateListOf<Chat>()
    private val _messages = mutableStateListOf<Message>()
    private var messagesListener: ListenerRegistration? = null

    /** All chats, most recently active first. Updates when the collection changes. */
    val chats: List<Chat>
        get() = _chats

    /** Messages of the chat opened with [openChat], oldest first. */
    val messages: List<Message>
        get() = _messages

    init {
        chatsRef.orderBy("lastMessageTimestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.w(TAG, "Could not load chats", error)
                    return@addSnapshotListener
                }
                _chats.clear()
                snapshots?.documents?.forEach { document -> document.toModel<Chat>()?.let { _chats.add(it) } }
            }
    }

    /**
     * Starts listening to the messages of [chat], replacing any chat opened before.
     */
    fun openChat(chat: Chat) {
        closeChat()
        messagesListener = chatsRef.document(chat.chatId).collection("messages")
            .orderBy("timestamp")
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.w(TAG, "Could not load messages of ${chat.chatId}", error)
                    return@addSnapshotListener
                }
                _messages.clear()
                snapshots?.documents?.forEach { document -> document.toModel<Message>()?.let { _messages.add(it) } }
            }
    }

    /**
     * Stops listening to the opened chat and clears its messages.
     */
    fun closeChat() {
        messagesListener?.remove()
        messagesListener = null
        _messages.clear()
    }

    /** Converts this document, skipping it instead of crashing the screen if it is malformed. */
    private inline fun <reified T> DocumentSnapshot.toModel(): T? =
        runCatching { toObject(T::class.java) }
            .onFailure { Log.w(TAG, "Skipping malformed document $id", it) }
            .getOrNull()

    private companion object {
        const val TAG = "MessageAdminController"
    }
}
