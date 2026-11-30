package com.example.campsiteapp
import com.example.campsiteapp.data.MessagesDatabase
import com.example.campsiteapp.data.ProfileDatabase
import com.example.campsiteapp.model.Chat
import com.example.campsiteapp.model.User
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QueryDocumentSnapshot
import com.google.firebase.firestore.QuerySnapshot
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import android.util.Log
import com.example.campsiteapp.model.Message
import io.mockk.every
import io.mockk.mockkStatic


class MessagingTests {
    private lateinit var mockDb: FirebaseFirestore
    private lateinit var mockCollection: CollectionReference
    private lateinit var mockChatsQuery: Query
    private lateinit var mockChatDocument: DocumentReference
    private lateinit var mockMessagesCollection: CollectionReference
    private lateinit var mockMessagesQuery: Query
    private lateinit var mockSnapshot: DocumentSnapshot

    private lateinit var mockRegistration: ListenerRegistration
    private lateinit var messagesDatabase: MessagesDatabase
    private var deviceId = "TestDeviceId"
    private var otherDeviceId = "OtherTestDeviceId"
    private var chatId = "TestChatId"
    private var messageId = "TestMessageId"


    @Before
    fun setup() {
        mockkStatic(Log::class)
        every { Log.e(any(), any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0

        mockDb = mockk()
        mockCollection = mockk()
        mockChatDocument = mockk()
        mockSnapshot = mockk()
        mockChatsQuery = mockk()
        mockRegistration = mockk(relaxed = true)
        mockChatDocument = mockk()
        mockMessagesCollection = mockk()
        mockMessagesQuery = mockk()


        every { mockDb.collection("chats") } returns mockCollection
        every { mockCollection.whereArrayContains("userIds", deviceId) } returns mockChatsQuery
        every { mockChatsQuery.orderBy("lastMessageTimestamp", Query.Direction.DESCENDING) } returns mockChatsQuery

        val initRegistration = mockk<ListenerRegistration>(relaxed = true)
        every { mockCollection.addSnapshotListener(any<EventListener<QuerySnapshot>>()) } returns initRegistration

        every { mockCollection.document(chatId) } returns mockChatDocument
        every { mockChatDocument.collection("messages") } returns mockMessagesCollection
        every { mockMessagesCollection.orderBy("timestamp", Query.Direction.ASCENDING) } returns mockMessagesQuery


        messagesDatabase = MessagesDatabase(mockDb)

    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun chatsListenerEmitsListAndCloses() = runTest {
        val listenerSlot = slot<EventListener<QuerySnapshot>>()
        every { mockChatsQuery.addSnapshotListener(capture(listenerSlot))} returns mockRegistration

        val expectedChat = Chat()
        expectedChat.chatId = chatId
        expectedChat.userIds = listOf(deviceId, otherDeviceId)
        val mockDoc = mockk<QueryDocumentSnapshot>()
        val mockSnapshot = mockk<QuerySnapshot>()

        every {
            mockDoc.toObject(Chat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } returns expectedChat
        every { mockSnapshot.documents } returns listOf(mockDoc)

        val emittedList = mutableListOf<List<Chat>>()

        //coroutine so cancellation is possible
        val chatsCollect = launch(UnconfinedTestDispatcher(testScheduler)) {
            messagesDatabase.chatsListener(deviceId).collect { chats ->
                emittedList.add(chats)
            }
        }

        listenerSlot.captured.onEvent(mockSnapshot, null)

        //confirm only the expected chat was added to the flow
        assertEquals(1, emittedList.first().size)
        assertEquals(chatId, emittedList.first()[0].chatId)

        //Ensure listener registration is removed on cancel
        chatsCollect.cancelAndJoin()
        verify(exactly = 1) { mockRegistration.remove() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun messagesListenerEmitsListAndCloses() = runTest {
        val listenerSlot = slot<EventListener<QuerySnapshot>>()
        every { mockMessagesQuery.addSnapshotListener(capture(listenerSlot))} returns mockRegistration

        val expectedMessage = Message().apply{
            messageId = messageId
            senderId = deviceId
        }
        val mockDoc = mockk<QueryDocumentSnapshot>()
        val mockSnapshot = mockk<QuerySnapshot>()

        every {
            mockDoc.toObject(Message::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } returns expectedMessage
        every { mockSnapshot.documents } returns listOf(mockDoc)

        val emittedList = mutableListOf<List<Message>>()

        //coroutine so cancellation is possible
        val messagesCollect = launch(UnconfinedTestDispatcher(testScheduler)) {
            messagesDatabase.messagesListener(chatId).collect { messages ->
                emittedList.add(messages)
            }
        }

        listenerSlot.captured.onEvent(mockSnapshot, null)

        //confirm only the expected chat was added to the flow
        assertEquals(1, emittedList.size)
        assertEquals(listOf(expectedMessage), emittedList.first())

        //Ensure listener registration is removed on cancel
        messagesCollect.cancelAndJoin()
        verify(exactly = 1) { mockRegistration.remove() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun chatUpdateListenerEmitsObjectAndCloses() = runTest {
        val listenerSlot = slot<EventListener<DocumentSnapshot>>()
        every { mockChatDocument.addSnapshotListener(capture(listenerSlot))} returns mockRegistration

        val expectedChat = Chat().apply{
            chatId = chatId
            userIds = listOf(deviceId, otherDeviceId)
        }

        val mockSnapshot = mockk<DocumentSnapshot>()

        every { mockSnapshot.toObject(Chat::class.java) } returns expectedChat

        val emittedChat = mutableListOf<Chat>()

        //coroutine so cancellation is possible
        val chatCollect = launch(UnconfinedTestDispatcher(testScheduler)) {
            messagesDatabase.chatUpdateListener(chatId).collect { chat ->
                emittedChat.add(chat)
            }
        }

        listenerSlot.captured.onEvent(mockSnapshot, null)

        //confirm only the expected chat was added to the flow
        assertEquals(1, emittedChat.size)
        assertEquals(expectedChat, emittedChat.first())

        //Ensure listener registration is removed on cancel
        chatCollect.cancelAndJoin()
        verify(exactly = 1) { mockRegistration.remove() }
    }

}