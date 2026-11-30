package com.example.campsiteapp

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campsiteapp.helper.ReservationNotifications
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Tests for the "Reservation cancelled" phone notification (US 01.07.02).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ReservationNotificationsTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val manager = app.getSystemService(NotificationManager::class.java)

    @Test
    fun withPermission_postsCancelledNotification() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ReservationNotifications.notifyCancelled(app, "ABC Park", "2027-09-13", "2027-09-15")

        val posted = shadowOf(manager).allNotifications
        assertEquals(1, posted.size)
        assertEquals("Reservation cancelled", posted[0].extras.getString(Notification.EXTRA_TITLE))
        assertEquals(
            "Your booking at ABC Park (2027-09-13 to 2027-09-15) was cancelled.",
            posted[0].extras.getCharSequence(Notification.EXTRA_TEXT).toString()
        )
    }

    @Test
    fun withoutPermission_postsNothing() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ReservationNotifications.notifyCancelled(app, "ABC Park", "2027-09-13", "2027-09-15")
        assertTrue(shadowOf(manager).allNotifications.isEmpty())
    }
}
