package com.example.campsiteapp.helper

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Local (on-device) notifications about the entrant's reservations. */
object ReservationNotifications {
    private const val CHANNEL_ID = "reservations"

    /** True if the app may post notifications (always before Android 13). */
    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Shows "Reservation cancelled" for [campsiteName] (US 01.07.02). Does nothing without
     * notification permission. Callers should also check the user's notification preference.
     */
    fun notifyCancelled(context: Context, campsiteName: String, startDate: String, endDate: String) {
        if (!hasPermission(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Reservations", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val place = campsiteName.ifBlank { "your campsite" }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Reservation cancelled")
            .setContentText("Your booking at $place ($startDate to $endDate) was cancelled.")
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(("cancel-$place-$startDate").hashCode(), notification)
        } catch (e: SecurityException) {
            // Permission was revoked between the check and the call; nothing to show.
        }
    }
}
