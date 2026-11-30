/*
Display messages in a specific chat
Automatically opened when attempting to message another user
Outstanding issues:
- uses database time and not local time
- database access/send failures not handled
 */
package com.example.campsiteapp.view

import android.content.Context
import android.net.Uri
import android.text.Layout
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.campsiteapp.controller.ImageUploadService
import com.example.campsiteapp.data.MessagesDatabase
import com.example.campsiteapp.data.ProfileDatabase
import com.example.campsiteapp.model.Chat
import com.example.campsiteapp.model.Message
import com.example.campsiteapp.model.User
import com.example.campsiteapp.ui.theme.themeDarkGreen
import com.example.campsiteapp.view.components.ProfilePicture
import com.example.campsiteapp.view.components.ProfilePictureOptionButton
import com.example.campsiteapp.view.components.ScreenScaffold
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Displays messages belonging to particular chat, interface for message sending and receiving
 *
 * Gets or creates chat in database for [userDeviceId] and [recipientDeviceId]
 * Displays messages contained in chat, user can send new messages
 * Updated in real time
 *
 * @param onBack behavior upon pressing back button
 * @param userDeviceId the unique device id associated with the user
 * @param recipientDeviceId the unique device id associated with the user being messaged/ non-active user
 */
@Composable
fun ChatScreen(
    onBack: () -> Unit,
    userDeviceId: String,
    recipientDeviceId: String
){
    val messagesDatabase = remember { MessagesDatabase() }
    val profileDatabase = remember {  ProfileDatabase() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var userProfile: User? by remember { mutableStateOf(User()) }
    var recipientProfile: User? by remember { mutableStateOf(User()) }

    var showImagePicker by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    val imageUploadService = remember {
        ImageUploadService()
    }


    val context = LocalContext.current
    val initialChat by produceState(Chat(), context ){
        userProfile = profileDatabase.getProfile(userDeviceId)
        recipientProfile = profileDatabase.getProfile(recipientDeviceId)
        //need to get or create chat, reference id later
        value = messagesDatabase.openChat(
            listOf(userDeviceId, recipientDeviceId),
            listOf(userProfile?.profileImage ?: "", recipientProfile?.profileImage ?: ""),
            listOf(userProfile?.name ?: "", recipientProfile?.name ?: "")

        )
    }
    if (initialChat.chatId!="") {
        //only display composables after some info is retrieved
        val chatTitle = recipientProfile?.name ?: "User"

        //both chat and messages are updated in real time
        val messagesFlow = remember(initialChat.chatId) {
            messagesDatabase.messagesListener(initialChat.chatId)
        }
        val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = null)
        val chatUpdateFlow = remember(initialChat.chatId) {
            messagesDatabase.chatUpdateListener(initialChat.chatId)
        }
        //chat needs to be maintained so it can be updated more easily
        val chat by chatUpdateFlow.collectAsStateWithLifecycle(initialValue = initialChat)

            //scroll to newest message when a message is added
            LaunchedEffect(
                messages?.lastOrNull()?.messageId
            ) {
                if (!messages.isNullOrEmpty()) {
                    listState.animateScrollToItem(messages!!.lastIndex)
                }
            }

            fun onImageRemove() {
                imageUri = null
            }

            fun onImageSelected(uri: Uri?) {
                imageUri = uri
            }

            val imagePicker =
                rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    onImageSelected(uri)
                }

            var messageText by remember { mutableStateOf("") }
            ScreenScaffold(
                chatTitle,
                {
                    if ((messages!=null)&&(messages!!.isEmpty())) {
                        messagesDatabase.deleteEmptyChat(chat)
                    }
                    messagesDatabase.removeListener()
                    onBack()
                },
                {},
                {
                    if (messages != null) {
                        Column(
                            modifier = Modifier
                                .padding(top = TopAppBarDefaults.TopAppBarExpandedHeight)
                        ) {

                            LazyColumn(
                                state = listState,
                                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom),
                                contentPadding = PaddingValues(
                                    top = TopAppBarDefaults.TopAppBarExpandedHeight,
                                    bottom = 8.dp
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                items(
                                    items = messages?:emptyList(),
                                    key = { item -> item.messageId }
                                ) { message ->

                                    //preloaded fields for message so database accesses aren't triggered on recomposition
                                    var profileImage = ""
                                    var name = ""
                                    if ((message.senderId == userDeviceId)) {
                                        if (userProfile != null) {
                                            profileImage = userProfile!!.profileImage
                                        }
                                        name = "You"
                                    } else if ((message.senderId == recipientDeviceId) && (recipientProfile != null)) {
                                        profileImage = recipientProfile!!.profileImage
                                        name = recipientProfile!!.name
                                    }
                                    if (name == "") {
                                        name = "User"
                                    }

                                    DisplayMessage(
                                        profileImage,
                                        message.messageText,
                                        name,
                                        message.timestamp?.toDate().toString(),
                                        message.image
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .imePadding()
                                    .padding(10.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                OutlinedTextField(
                                    value = messageText,
                                    onValueChange = { messageText = it },
                                    placeholder = { Text("Message $chatTitle") },
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp)
                                )

                                //click to change image/open image picker
                                FilledIconButton(
                                    onClick = {
                                        imagePicker.launch(
                                            PickVisualMediaRequest(
                                                ActivityResultContracts.PickVisualMedia.ImageOnly
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        //.weight(1f)
                                        .size(36.dp)
                                        .align(Alignment.CenterVertically),
                                    shape = CircleShape,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = Color.DarkGray,
                                        contentColor = Color.White,
                                    ),

                                    ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        "Add image button",
                                        modifier = Modifier
                                            .size(36.dp)
                                            .padding(6.dp)
                                    )
                                }
                                Spacer(
                                    modifier = Modifier
                                        .width(6.dp)
                                )

                                val context = LocalContext.current
                                //Click to send the message
                                FilledIconButton(
                                    onClick = {
                                        if ((messageText.isNotBlank()) || (imageUri != null)) {
                                            val message = Message()
                                            message.messageText = messageText
                                            message.senderId = userDeviceId
                                            message.senderName = userProfile?.name ?: "User"
                                            val messageUri = imageUri

                                            scope.launch {
                                                try {
                                                    //Upload image if one was chosen
                                                    if (messageUri != null) {
                                                        message.image =
                                                            imageUploadService.uploadImage(
                                                                context,
                                                                messageUri,
                                                                userDeviceId
                                                            )
                                                    }
                                                    messagesDatabase.addMessageToChat(chat, message)
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (e: Exception) {
                                                    Log.e(
                                                        "ChatScreen",
                                                        "Could not send message. Error: ${e.localizedMessage}",
                                                        e
                                                    )
                                                }
                                            }
                                            messageText = ""
                                            imageUri = null
                                        }
                                    },
                                    modifier = Modifier
                                        //.weight(1f)
                                        .size(36.dp)
                                        .align(Alignment.CenterVertically),
                                    shape = CircleShape,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = themeDarkGreen,
                                        contentColor = Color.White,
                                    ),

                                    ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        "Send button",
                                        modifier = Modifier
                                            .size(36.dp)
                                            .padding(6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            )
            //show when an image is selected
            if (imageUri != null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(
                            top = TopAppBarDefaults.TopAppBarExpandedHeight,
                            start = 15.dp,
                            end = 15.dp,
                            bottom = 85.dp
                        )
                        .imePadding()
                ) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                        ) {
                            val context = LocalContext.current
                            Image(
                                painter = rememberAsyncImagePainter(
                                    model = ImageRequest.Builder(context)
                                        .data(imageUri.toString())
                                        .build()
                                ),
                                contentDescription = "Selected image",
                                Modifier
                                    .fillMaxWidth(0.9f)
                                    .wrapContentHeight()
                                    .align(Alignment.Center)
                                    .heightIn(max = 400.dp)
                                    .shadow(
                                        elevation = 6.dp,
                                        shape = RoundedCornerShape(16)
                                    )
                                    .clip(shape = RoundedCornerShape(16)),
                                contentScale = ContentScale.FillWidth
                            )

                            IconButton(
                                {
                                    onImageRemove()
                                },
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.LightGray)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    "Close button",
                                    tint = Color.DarkGray
                                )
                            }
                        }
                    }
                }
            }
        }
        //appears if option to change profile image is selected
        if (showImagePicker) {
            imageUploadService.ImagePicker(
                imageUri = imageUri,
                onImageSelected = { uri ->
                    imageUri = uri
                    showImagePicker = false
                }
            )
        }

}

/**
 * Displays message
 *
 * Formats relevant profile info of sender and message contents and timestamp into a readable list entry
 *
 * @param profileImage profile image of sender
 * @param messageText the text contained in the message
 * @param username name of sender
 * @param timestamp the time the message was added to the database
 * @param image image attached to the message
 */
@Composable
fun DisplayMessage(
    profileImage: String,
    messageText: String,
    username: String,
    timestamp: String,
    image: String
){
        Row(
            modifier = Modifier
               .padding(15.dp)
        ) {
            ProfilePicture(
                modifier = Modifier
                    .align(Alignment.Top)
                    .offset(y = 2.dp),
                profileImage,
                36.dp,
                "${username}'s Profile image"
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
                        username,
                        modifier = Modifier
                            .padding(horizontal = 5.dp, vertical = 0.dp)
                            .weight(1f),
                        textAlign = TextAlign.Left,
                        fontSize = 16.sp,
                        color = Color.DarkGray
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
                if (messageText != "") {
                    Row(
                        modifier = Modifier,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            messageText,
                            modifier = Modifier
                                .padding(start = 5.dp, end = 5.dp, top = 4.dp),
                            textAlign = TextAlign.Left,
                            fontSize = 18.sp,
                            color = Color.Black
                        )
                    }
                }
                if (image != "") {
                    Row(
                        modifier = Modifier,
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            Modifier
                                .padding(top = 16.dp)
                                .fillMaxWidth(),
                        ) {
                            val context = LocalContext.current
                            Image(
                                painter = rememberAsyncImagePainter(
                                    model = ImageRequest.Builder(context)
                                        .data(image)
                                        .build()
                                ),
                                contentDescription = "Selected image",
                                Modifier
                                    .fillMaxWidth(0.9f)
                                    .wrapContentHeight()
                                    .align(Alignment.Center)
                                    .heightIn(max = 400.dp)
                                    .clip(shape = RoundedCornerShape(16)),
                                contentScale = ContentScale.FillWidth
                            )
                        }
                    }
                }
            }
        }
    Spacer(
        modifier = Modifier
            .height(4.dp)
    )
}