/*
Display chats for a specific user
Outstanding issues:
- uses database time and not local time
- database access/send failures not handled
- profile details not updated (only updated upon opening chat)
 */
package com.example.campsiteapp.view

import android.companion.DeviceId
import android.content.Context
import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.campsiteapp.data.CampsitesDatabase
import com.example.campsiteapp.data.DeviceIDs
import com.example.campsiteapp.data.ProfileDatabase
import com.example.campsiteapp.model.User
import com.example.campsiteapp.view.components.ProfilePicture
import com.example.campsiteapp.view.components.ScreenScaffold
import com.example.campsiteapp.data.MessagesDatabase
import com.example.campsiteapp.model.Chat
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationDatabase
import com.example.campsiteapp.view.components.CustomPopup
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Displays chats belonging to particular user, interface for opening chats
 *
 * Fetches user's chats
 * Displays previews of user's chats
 * Clicking preview opens chat
 *
 * @param onBack behavior upon pressing back button
 * @param userDeviceId the unique device id associated with the user
 */
@Composable
fun MessagesScreen(
    onBack: () -> Unit,
    userDeviceId: String,
) {
    var currentChatToDisplay: Chat? by remember { mutableStateOf(null) }
    val scope = rememberCoroutineScope()
    val messagesDatabase = remember { MessagesDatabase() }
    val listState = rememberLazyListState()
    var openMessagingOptions by remember { mutableStateOf(false) }

    //chats are updated in real time
    val chatsFlow = remember(userDeviceId) {
        messagesDatabase.chatsListener(userDeviceId)
    }
    val chats by chatsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    Log.d("debug", "deviceId: $userDeviceId")

    LaunchedEffect(
        chats.size,
        //lastMessageId
    ) {
        if (chats.isNotEmpty()) {
            //listState.animateScrollToItem(0)
        }
    }


    //If no chat is currently open, show messages screen
    if (currentChatToDisplay == null){
        ScreenScaffold(
            "Messages",
            {
                messagesDatabase.removeListener()
                onBack()
            },
            {},
            {
                Column(
                    modifier = Modifier
                        .padding(top = TopAppBarDefaults.TopAppBarExpandedHeight)
                ) {

                    if (chats.isNotEmpty()) {
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top),
                            contentPadding = PaddingValues(
                                top = TopAppBarDefaults.TopAppBarExpandedHeight,
                                bottom = 8.dp
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            items(
                                items = chats,
                                key = { item -> item.chatId }
                            ) { chat ->
                                var otherUserIndex = chat.getOtherUserIndex(userDeviceId)
                                val lastMessageSenderName =
                                    if (chat.lastMessageSenderIndex == chat.getUserIndex(
                                            userDeviceId
                                        )
                                    )
                                        "You"
                                    else
                                        chat.userNames[chat.getOtherUserIndex(userDeviceId)]

                                DisplayChatPreview(
                                    chat.userProfileImages[otherUserIndex],
                                    chat.userNames[otherUserIndex],
                                    lastMessageSenderName,
                                    chat.lastMessageText,
                                    chat.lastMessageTimestamp?.toDate().toString(),
                                    onClick = {
                                        currentChatToDisplay = chat
                                    }
                                )
                            }
                        }
                    } else {
                        Text(
                            "You have no messages.",
                            Modifier
                                .padding(
                                    top = TopAppBarDefaults.TopAppBarExpandedHeight,
                                    start = 15.dp,
                                    end = 15.dp,
                                    bottom = 15.dp
                                )
                                .fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        )

        //fill screen, used to align button
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = TopAppBarDefaults.TopAppBarExpandedHeight,
                    start = 15.dp,
                    end = 15.dp,
                    bottom = 15.dp
                )
                .imePadding()
        ) {
            //click to see suggested message recipients to start a chat with
            FloatingActionButton(
                {
                    openMessagingOptions = true
                },
                Modifier
                    .align(Alignment.BottomEnd)
                    //.padding(16.dp)
                    .size(70.dp),
                containerColor = Color.DarkGray,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Filled.EditNote,
                    contentDescription = "Create chat button",
                    modifier = Modifier
                        .padding(8.dp)
                        .fillMaxSize(),
                )
            }

        }

        //if FAB is clicked, show pop up
        if(openMessagingOptions) {
            val reservationDatabase = remember { ReservationDatabase() }
            var reservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }
            LaunchedEffect(true) {
                val initialList = snapshotFlow { reservationDatabase.reservations.toList() }
                    .first { it.isNotEmpty() }
                reservations = initialList.toList()
            }

            if (reservations.isNotEmpty()) {
                val relevantUsers = getRelevantUsers(reservations, userDeviceId)
                val relevantUserIds = relevantUsers.first
                val relevantUsersContext = relevantUsers.second

                CustomPopup(
                    Modifier.Companion,
                    "New Message",
                    { openMessagingOptions = !openMessagingOptions },
                    true,
                    @Composable {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                "Suggested:"
                            )
                        }
                        LazyColumn(
                            Modifier
                        ) {
                            items(
                                items = relevantUserIds
                            ) { user ->
                                //get info of user to suggest
                                var profileRetrieved by remember { mutableStateOf(false) }
                                var profile by remember { mutableStateOf<User?>(null) }
                                LaunchedEffect(user) {
                                    profile = ProfileDatabase().getProfile(user)?:User()
                                    profileRetrieved=true

                                }
                                if (profileRetrieved) {
                                    Row(
                                        Modifier.clickable(
                                            onClick = {
                                                val chat = Chat()
                                                chat.userIds = listOf(userDeviceId, user)
                                                currentChatToDisplay = chat
                                            }
                                        )
                                    ) {
                                        val name = if ((profile==null) || (profile!!.name =="")) "User" else  profile!!.name
                                        Text(
                                            "$name, ${relevantUsersContext[relevantUserIds.indexOf(user)]}"
                                         )
                                    }
                                }
                            }
                        }
                    }
                )
            }
        }

    //if a chat option is clicked, open ChatScreen
    } else {
        currentChatToDisplay?.let {
            ChatScreen(
                { currentChatToDisplay = null; openMessagingOptions = false },
                userDeviceId,
                it.userIds[it.getOtherUserIndex(userDeviceId)]
            )
        }

    }
}

/**
 * Displays chat preview
 *
 * Formats relevant info of conversation, message contents and timestamp into a readable list entry
 *
 * @param profileImage profile image of other user
 * @param username name of other user
 * @param messageSenderName name of user who sent the last message
 * @param messageText the text contained in the message
 * @param timestamp the time the message was added to the database
 * @param onClick action to perform when preview is clicked
 */
@Composable
fun DisplayChatPreview(
    profileImage: String,
    username: String,
    messageSenderName: String,
    messageText: String,
    timestamp: String,
    onClick:  () -> Unit
) {
    val name = if ( username == "" ) "User" else username
    val senderName = if ( messageSenderName == "" ) "User" else messageSenderName

    Row(
        modifier = Modifier
            .padding(15.dp)
            .clickable(true) {
                onClick()
            },
    ) {
        ProfilePicture(
            modifier = Modifier
                .align(Alignment.Top)
                .offset(y = 2.dp),
            profileImage,
            36.dp,
            "${name}'s Profile image"
        ) {
        }
        Spacer(
            modifier = Modifier
                .width(10.dp)
        )

        Column(
            modifier = Modifier
        ) {
            Row(
                modifier = Modifier,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    name,
                    modifier = Modifier
                        .padding(horizontal = 5.dp, vertical = 0.dp)
                        .weight(1f),
                    textAlign = TextAlign.Left,
                    fontSize = 18.sp,
                    color = Color.Black
                )

                Text(
                    timestamp,
                    modifier = Modifier
                        .padding(horizontal = 5.dp, vertical = 0.dp)
                        .align(Alignment.Top),
                    textAlign = TextAlign.Right,
                    fontSize = 12.sp,
                    color = Color.DarkGray,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier,
                verticalAlignment = Alignment.Top
            ) {
                val text = if (messageText!="") "$senderName: $messageText" else "$senderName sent an image"
                Text(
                    text,
                    modifier = Modifier
                        .padding(horizontal = 5.dp, vertical = 4.dp),
                    textAlign = TextAlign.Left,
                    fontSize = 16.sp,
                    color = Color.DarkGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

fun getRelevantUsers(
    reservations: List<Reservation>,
    deviceId: String
): Pair<List<String>, List<String>>{

    var myReservations = listOf<Reservation>()
    var reservationsForMyCampsites = listOf<Reservation>()
    var relevantUserIds = emptyList<String>()
    var relevantUsersContext  = emptyList<String>()

    myReservations = reservations.filter { (it.entrantId == deviceId) }

    reservationsForMyCampsites =
        reservations.filter { it.campsite.ownerId == deviceId }

    for (reservation in myReservations) {
        relevantUserIds = relevantUserIds + (reservation.campsite.ownerId)
        relevantUsersContext = relevantUsersContext + ("Owner of ${reservation.campsite.name}")
    }
    for (reservation in reservationsForMyCampsites) {
        relevantUserIds = relevantUserIds + (reservation.entrantId)
        relevantUsersContext = relevantUsersContext + ("Reserved ${reservation.campsite.name}")
    }

    Log.d("debug", "reservations: ${reservations}")
    Log.d("debug", "myReservations: ${myReservations}")
    Log.d("debug", "reservationsForMyCampsites: ${reservationsForMyCampsites}")

    return Pair(relevantUserIds, relevantUsersContext)
}