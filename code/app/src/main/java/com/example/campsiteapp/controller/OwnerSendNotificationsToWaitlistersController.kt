package com.example.campsiteapp.controller

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class NotificationRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    /**
     * Checks if any campsite in [lotteryId] (`campsiteIds`) has `ownerId == ownerDeviceId`,
     * then writes a notification document to `notifications` for every waitlister
     * in that lottery using their stored deviceId.
     */
    suspend fun notifyLotteryWaitlisters(
        lotteryId: String,
        ownerDeviceId: String,
        customMessage: String? = null
    ): Result<Int> = runCatching {
        val lotteryDoc = db.collection("lotteries")
            .document(lotteryId)
            .get()
            .await()

        val lotteryName = lotteryDoc.getString("name") ?: lotteryId

        // 1. Resolve campsites referenced by `campsiteIds` on the lottery document
        val campsiteIds = (lotteryDoc.get("campsiteIds") as? List<*>)
            ?.filterIsInstance(String::class.java)
            ?.filter { it.isNotBlank() }
            ?: emptyList()

        val ownedCampsiteNames = mutableListOf<String>()

        if (campsiteIds.isNotEmpty()) {
            // Firestore whereIn supports up to 30 IDs per query
            for (chunk in campsiteIds.chunked(30)) {
                val snap = db.collection("campsites")
                    .whereIn(FieldPath.documentId(), chunk)
                    .get()
                    .await()

                for (doc in snap.documents) {
                    if (doc.getString("ownerId") == ownerDeviceId) {
                        ownedCampsiteNames.add(doc.getString("name") ?: doc.id)
                    }
                }
            }
        }

        // Fallback if campsites are embedded directly on the lottery document
        if (ownedCampsiteNames.isEmpty()) {
            val embedded = (lotteryDoc.get("campsites") as? List<*>)
                ?.filterIsInstance(Map::class.java)
                ?: emptyList()

            for (site in embedded) {
                if (site["ownerId"] == ownerDeviceId) {
                    val label = (site["name"] ?: site["campsiteId"] ?: site["id"])?.toString()
                    if (!label.isNullOrBlank()) ownedCampsiteNames.add(label)
                }
            }
        }

        if (ownedCampsiteNames.isEmpty()) return@runCatching 0

        // 2. Extract waitlister deviceIds from THIS lottery
        val rawWaitlist = lotteryDoc.get("waitlist") as? List<*>
        val waitlistDeviceIds: List<String> = when {
            rawWaitlist != null -> rawWaitlist.mapNotNull { entry ->
                when (entry) {
                    is String -> entry
                    is Map<*, *> -> entry["deviceId"] as? String
                    else -> null
                }
            }
            else -> db.collection("lotteries")
                .document(lotteryId)
                .collection("waitlist")
                .get()
                .await()
                .documents
                .mapNotNull { it.getString("deviceId") ?: it.id }
        }
            .distinct()
            .filter { it.isNotBlank() && it != ownerDeviceId }

        if (waitlistDeviceIds.isEmpty()) return@runCatching 0

        // 3. Batch-write notifications matching NotificationItem schema
        val campsiteLabel = ownedCampsiteNames.joinToString(", ")
        val description = customMessage?.takeIf { it.isNotBlank() }
            ?: "A spot opened up for $campsiteLabel in $lotteryName!"

        val batch = db.batch()
        val now = Timestamp.now()

        for (waitlisterDeviceId in waitlistDeviceIds) {
            val docRef = db.collection("notifications").document()
            batch.set(
                docRef,
                hashMapOf(
                    "sender" to ownerDeviceId,
                    "receiver" to waitlisterDeviceId,
                    "description" to description,
                    "dateSent" to now
                )
            )
        }

        batch.commit().await()
        waitlistDeviceIds.size
    }
}