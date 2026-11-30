/*
 * Root of the admin screens: the admin menu and navigation between screens.
 */
package com.example.campsiteapp.view

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.campsiteapp.data.CampsitesDatabase
import com.example.campsiteapp.R
import com.example.campsiteapp.controller.CampsiteAdminController
import com.example.campsiteapp.controller.ImageAdminController
import com.example.campsiteapp.controller.MessageAdminController
import com.example.campsiteapp.controller.NotificationAdminController
import com.example.campsiteapp.controller.ProfileAdminController
import com.example.campsiteapp.view.components.ScreenScaffold

private sealed interface Destination {
    data object Menu : Destination
    data object Campsites : Destination
    data object Profiles : Destination
    data object Images : Destination
    data object NotificationLog : Destination
    data object MessageLogs : Destination
    data class Profile(val deviceId: String) : Destination
}

/**
 * The admin UI, starting at the admin menu.
 *
 * @param campsitesDatabase where campsites are stored.
 * @param onUseAsEntrant called when the admin chooses to use the app as an entrant.
 * @param onUseAsOwner called when the admin chooses to use the app as an owner.
 * @param onBack called when Back is pressed on the admin menu.
 */
@Composable
fun AdminApp(
    campsitesDatabase: CampsitesDatabase,
    onUseAsEntrant: () -> Unit,
    onUseAsOwner: () -> Unit,
    onBack: () -> Unit,
) {
    val campsiteAdminController = remember { CampsiteAdminController(campsitesDatabase) }
    val profileAdminController = remember { ProfileAdminController(campsitesDatabase) }
    val imageAdminController = remember { ImageAdminController() }
    val messageAdminController = remember { MessageAdminController() }
    val notificationAdminController = remember { NotificationAdminController() }
    var backStack by remember { mutableStateOf(listOf<Destination>(Destination.Menu)) }
    val navigate = { destination: Destination -> backStack = backStack + destination }
    val goBack = { backStack = backStack.dropLast(1) }
    val context = LocalContext.current
    val showRemoveFailed = { _: Exception ->
        Toast.makeText(context, R.string.remove_failed, Toast.LENGTH_SHORT).show()
    }

    BackHandler(enabled = backStack.size > 1, onBack = goBack)

    when (val destination = backStack.last()) {
        Destination.Menu -> AdminMenu(
            onBrowseCampsites = { navigate(Destination.Campsites) },
            onBrowseProfiles = { navigate(Destination.Profiles) },
            onBrowseImages = { navigate(Destination.Images) },
            onBrowseNotificationLog = { navigate(Destination.NotificationLog) },
            onBrowseMessageLogs = { navigate(Destination.MessageLogs) },
            onUseAsEntrant = onUseAsEntrant,
            onUseAsOwner = onUseAsOwner,
            onBack = onBack,
        )

        Destination.Campsites -> AdminCampsiteListScreen(
            campsites = campsiteAdminController.campsites,
            onRemoveCampsite = { campsiteAdminController.removeCampsite(it.id, showRemoveFailed) },
            onBack = goBack,
            ratings = campsiteAdminController.ratings,
            profiles = profileAdminController.profiles,
            onShowRatings = { campsiteAdminController.showRatings(it.id) },
            onHideRatings = campsiteAdminController::hideRatings,
            onRemoveRating = { campsite, rating -> campsiteAdminController.removeRating(campsite.id, rating, showRemoveFailed) },
            onRemoveReview = { campsite, rating -> campsiteAdminController.removeReview(campsite.id, rating, showRemoveFailed) },
        )

        Destination.Profiles -> AdminProfileListScreen(
            profiles = profileAdminController.profiles,
            onProfileClick = { navigate(Destination.Profile(it.deviceId)) },
            onBack = goBack,
        )

        Destination.Images -> AdminImageListScreen(
            images = imageAdminController.images,
            profiles = profileAdminController.profiles,
            onUploaderClick = { navigate(Destination.Profile(it.deviceId)) },
            onRemoveImage = { imageAdminController.removeImage(it, showRemoveFailed) },
            onBack = goBack,
        )

        Destination.NotificationLog -> AdminNotificationLogScreen(
            notifications = notificationAdminController.notifications,
            profiles = profileAdminController.profiles,
            onUserClick = { navigate(Destination.Profile(it.deviceId)) },
            onBack = goBack,
        )

        Destination.MessageLogs -> AdminMessageLogScreen(
            chats = messageAdminController.chats,
            profiles = profileAdminController.profiles,
            messages = messageAdminController.messages,
            onOpenChat = messageAdminController::openChat,
            onCloseChat = messageAdminController::closeChat,
            onSenderClick = { navigate(Destination.Profile(it.deviceId)) },
            onBack = goBack,
        )

        is Destination.Profile -> {
            val profile = profileAdminController.profiles.find { it.deviceId == destination.deviceId }
            if (profile == null) {
                // The profile was removed on another device.
                LaunchedEffect(destination) { goBack() }
            } else {
                AdminProfileScreen(
                    profile = profile,
                    ownedCampsiteCount = profileAdminController.campsitesOwnedBy(profile.deviceId).size,
                    onRemove = {
                        profileAdminController.removeProfile(profile.deviceId, showRemoveFailed)
                        goBack()
                    },
                    onBack = goBack,
                )
            }
        }
    }
}

/**
 * Admin menu linking to the browse screens and to the entrant and owner sides of the app.
 */
@Composable
private fun AdminMenu(
    onBrowseCampsites: () -> Unit,
    onBrowseProfiles: () -> Unit,
    onBrowseImages: () -> Unit,
    onBrowseNotificationLog: () -> Unit,
    onBrowseMessageLogs: () -> Unit,
    onUseAsEntrant: () -> Unit,
    onUseAsOwner: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenScaffold(title = stringResource(R.string.admin_title), onBack = onBack) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            MenuItem(stringResource(R.string.browse_campsites), "browseCampsites", onBrowseCampsites)
            MenuItem(stringResource(R.string.browse_profiles), "browseProfiles", onBrowseProfiles)
            MenuItem(stringResource(R.string.browse_images), "browseImages", onBrowseImages)
            MenuItem(stringResource(R.string.notification_log_title), "browseNotificationLog", onBrowseNotificationLog)
            MenuItem(stringResource(R.string.message_logs_title), "browseMessageLogs", onBrowseMessageLogs)
            MenuItem(stringResource(R.string.use_as_entrant), "useAsEntrant", onUseAsEntrant)
            MenuItem(stringResource(R.string.use_as_owner), "useAsOwner", onUseAsOwner)
        }
    }
}

@Composable
private fun MenuItem(text: String, testTag: String, onClick: () -> Unit) {
    Text(
        text,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(testTag),
    )
    HorizontalDivider()
}
