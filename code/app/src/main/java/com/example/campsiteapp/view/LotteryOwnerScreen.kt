package com.example.campsiteapp.view

import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.campsiteapp.controller.NotificationRepository
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.User
import kotlinx.coroutines.launch

/**
 * Owner's view of lotteries
 *
 * Lists every lottery with the campsite it is for, its waitlist and
 * booking periods, number of winners, waitlist capacity, and status.
 */
class LotteryOwnerScreen {

    @Composable
    fun LotteryList(
        lotteries: List<Lottery>,
        campsites: List<Campsite>,
        onCreateLottery: (Lottery) -> String?,
        onUpdateLottery: (Lottery) -> String?,
        deviceId: String? = null,
        currentOwnerId: String = "",
        profiles: List<User> = emptyList()
    ) {
        val context = LocalContext.current

        val resolvedDeviceId = remember(currentOwnerId, deviceId, context) {
            when {
                currentOwnerId.isNotBlank() -> currentOwnerId
                !deviceId.isNullOrBlank() -> deviceId
                else -> Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ANDROID_ID
                ).orEmpty()
            }
        }

        val notificationRepo = remember { NotificationRepository() }
        val campsiteNames = campsites.associate { it.id to it.name }
        val profilesById = profiles.associateBy { it.deviceId }

        var creating by remember { mutableStateOf(false) }
        var editing by remember { mutableStateOf<Lottery?>(null) }
        var viewingWaitlistFor by remember { mutableStateOf<Lottery?>(null) }

        Box(modifier = Modifier.fillMaxSize()) {
            if (lotteries.isEmpty()) {
                Text(
                    text = "No lotteries yet",
                    modifier = Modifier
                        .align(Alignment.Center)
                        .testTag("no-lotteries")
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(lotteries, key = { it.id }) { lottery ->
                        LotteryCard(
                            lottery = lottery,
                            campsiteNames = campsiteNames,
                            deviceId = resolvedDeviceId,
                            notificationRepo = notificationRepo,
                            onClick = { editing = lottery },
                            onViewWaitlist = { viewingWaitlistFor = lottery }
                        )
                    }
                }
            }

            FloatingActionButton(
                onClick = { creating = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("createLotteryButton")
            ) {
                Text("+")
            }
        }

        if (creating || editing != null) {
            val lotteryBeingEdited = editing
            val close = { creating = false; editing = null }

            Dialog(
                onDismissRequest = close,
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                LotteryForm(
                    initial = lotteryBeingEdited,
                    campsites = campsites,
                    currentOwnerId = currentOwnerId,
                    onSave = { lottery ->
                        if (lotteryBeingEdited == null) {
                            onCreateLottery(lottery)
                        } else {
                            onUpdateLottery(lottery)
                        }
                    },
                    onClose = close
                )
            }
        }

        viewingWaitlistFor?.let { selectedLottery ->
            val siteLabels = selectedLottery.campsiteIds.joinToString {
                campsiteNames[it] ?: "Unknown campsite"
            }

            AlertDialog(
                onDismissRequest = { viewingWaitlistFor = null },
                title = {
                    Column {
                        Text("Waitlist Entrants (${selectedLottery.waitlist.size})")
                        if (siteLabels.isNotBlank()) {
                            Text(
                                text = siteLabels,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                },
                text = {
                    if (selectedLottery.waitlist.isEmpty()) {
                        Text(
                            text = "No entrants on the waitlist yet.",
                            modifier = Modifier.testTag("emptyWaitlistText")
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .heightIn(max = 360.dp)
                                .testTag("waitlistEntrantsList"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(selectedLottery.waitlist) { index, entrantId ->
                                val profile = profilesById[entrantId]
                                val displayName = profile?.name?.takeIf { it.isNotBlank() }
                                    ?: "Unnamed Entrant"

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("waitlistEntrantRow_$index")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(displayName, fontWeight = FontWeight.Bold)
                                        if (!profile?.email.isNullOrBlank()) {
                                            Text(
                                                text = profile!!.email,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        if (!profile?.phone.isNullOrBlank()) {
                                            Text(
                                                text = profile!!.phone,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Text(
                                            text = "ID: $entrantId",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { viewingWaitlistFor = null },
                        modifier = Modifier.testTag("closeWaitlistButton")
                    ) {
                        Text("Close")
                    }
                }
            )
        }
    }
}

@Composable
private fun LotteryCard(
    lottery: Lottery,
    campsiteNames: Map<String, String>,
    deviceId: String,
    notificationRepo: NotificationRepository,
    onClick: () -> Unit,
    onViewWaitlist: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isSending by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("lotteryCard")
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                lottery.campsiteIds.joinToString { campsiteNames[it] ?: "Unknown campsite" },
                fontWeight = FontWeight.Bold
            )
            Text("Registration: ${lottery.lotteryStartDate} - ${lottery.lotteryEndDate}")
            Text("Booking: ${lottery.bookingStartDate} - ${lottery.bookingEndDate}")
            Text("Winners: ${lottery.numWinners}")
            Text(
                "Waitlist: ${if (lottery.waitlistMax == 0) "No limit" else lottery.waitlistMax}",
                modifier = Modifier.testTag("lotteryWaitlist")
            )
            if (lottery.status.isNotBlank()) {
                Text("Status: ${lottery.status}")
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onViewWaitlist,
                    modifier = Modifier.testTag("viewWaitlistButton")
                ) {
                    Text("View Waitlist (${lottery.waitlist.size})")
                }

                Button(
                    onClick = {
                        scope.launch {
                            isSending = true
                            notificationRepo.notifyLotteryWaitlisters(
                                lotteryId = lottery.id,
                                ownerDeviceId = deviceId
                            ).onSuccess { count ->
                                feedbackMessage = if (count > 0) {
                                    "Notified $count waitlister(s)."
                                } else {
                                    "No matching campsites or waitlisters found."
                                }
                            }.onFailure { e ->
                                feedbackMessage = "Failed: ${e.localizedMessage}"
                            }
                            isSending = false
                        }
                    },
                    enabled = !isSending && deviceId.isNotBlank()
                ) {
                    Text(if (isSending) "Sending..." else "Notify Waitlisters")
                }
            }

            feedbackMessage?.let { msg ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LotteryListPreview() {
    LotteryOwnerScreen().LotteryList(
        lotteries = listOf(
            Lottery(
                id = "1",
                campsiteIds = listOf("a", "b"),
                lotteryStartDate = "2026-11-10",
                lotteryEndDate = "2026-11-20",
                bookingStartDate = "2026-12-01",
                bookingEndDate = "2026-12-05",
                numWinners = 2,
                waitlistMax = 10,
                status = "Registration open"
            ),
            Lottery(
                id = "2",
                campsiteIds = listOf("a"),
                lotteryStartDate = "2026-12-01",
                lotteryEndDate = "2026-12-10",
                bookingStartDate = "2027-01-05",
                bookingEndDate = "2027-01-09",
                numWinners = 1
            )
        ),
        campsites = listOf(
            Campsite(id = "a", name = "Elk Island Site"),
            Campsite(id = "b", name = "Cooking Lake Site")
        ),
        onCreateLottery = { null },
        onUpdateLottery = { null },
        deviceId = "preview_device_id"
    )
}