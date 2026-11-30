package com.example.campsiteapp.view

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campsiteapp.model.Chat
import com.example.campsiteapp.model.Message
import com.example.campsiteapp.model.User
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tests for browsing chats and reading their message logs as an admin.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AdminMessageLogScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val owner = User().apply {
        deviceId = "device-owner"
        name = "Olivia"
    }
    private val entrant = User().apply {
        deviceId = "device-entrant"
        name = "Ethan"
    }

    private val chat = Chat(
        chatId = "chat-1",
        userIds = listOf("device-owner", "device-entrant"),
        userNames = listOf("Old Name", "Ethan"),
    )
    private val messages = listOf(
        Message(messageId = "m1", messageText = "Is the site still open?", senderId = "device-entrant"),
        Message(messageId = "m2", messageText = "Yes it is", senderId = "device-owner"),
    )

    private val opened = mutableListOf<Chat>()
    private var closed = 0
    private var tappedSender: User? = null

    private fun setScreen(
        chats: List<Chat> = listOf(chat),
        profiles: List<User> = listOf(owner, entrant),
        messages: List<Message> = this.messages,
    ) {
        composeRule.setContent {
            AdminMessageLogScreen(
                chats = chats,
                profiles = profiles,
                messages = messages,
                onOpenChat = { opened.add(it) },
                onCloseChat = { closed++ },
                onSenderClick = { tappedSender = it },
                onBack = {},
            )
        }
    }

    /** Current profile names are shown, not the names saved when the chat was created. */
    @Test
    fun chat_isNamedByItsTwoUsers() {
        setScreen()

        composeRule.onNodeWithText("Olivia and Ethan").assertExists()
    }

    /** A user whose profile was removed falls back to the name saved in the chat. */
    @Test
    fun userWithoutProfile_usesSavedName() {
        setScreen(profiles = listOf(entrant))

        composeRule.onNodeWithText("Old Name and Ethan").assertExists()
    }

    @Test
    fun tappingChat_opensItsLogWithEveryMessage() {
        setScreen()

        composeRule.onNodeWithText("Olivia and Ethan").performClick()

        assertEquals(listOf(chat), opened)
        composeRule.onNodeWithText("Is the site still open?").assertExists()
        composeRule.onNodeWithText("Yes it is").assertExists()
    }

    @Test
    fun closingLog_stopsLoadingItsMessages() {
        setScreen()

        composeRule.onNodeWithText("Olivia and Ethan").performClick()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitForIdle()

        assertEquals(1, closed)
    }

    @Test
    fun tappingSender_opensTheirProfile() {
        setScreen()

        composeRule.onNodeWithText("Olivia and Ethan").performClick()
        composeRule.onNodeWithText("Olivia").performClick()

        assertEquals(owner, tappedSender)
    }

    /** A sender whose profile was removed is still named, but has no profile to open. */
    @Test
    fun senderWithoutProfile_cannotBeOpened() {
        setScreen(profiles = listOf(entrant))

        composeRule.onNodeWithText("Old Name and Ethan").performClick()
        composeRule.onNodeWithText("device-owner").performClick()

        assertNull(tappedSender)
    }

    /** Each message in the log shows the time and date it was sent. */
    @Test
    fun message_showsTimeAndDateSent() {
        val sent = Date(1_764_500_000_000)
        setScreen(messages = listOf(Message(messageId = "m1", messageText = "Hi", senderId = "device-owner", timestamp = Timestamp(sent))))

        composeRule.onNodeWithText("Olivia and Ethan").performClick()

        val expected = SimpleDateFormat("HH:mm yyyy-MM-dd", Locale.getDefault()).format(sent)
        composeRule.onNodeWithText(expected, substring = true).assertExists()
    }

    /** A message that is only a picture still appears in the log. */
    @Test
    fun imageMessage_showsTheImage() {
        setScreen(messages = listOf(Message(messageId = "m1", senderId = "device-owner", image = "https://example.com/a.jpg")))

        composeRule.onNodeWithText("Olivia and Ethan").performClick()

        composeRule.onNodeWithContentDescription("Uploaded image").assertExists()
    }
}
