package com.example.campsiteapp.view

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.Reservation
import com.example.campsiteapp.model.ReservationStatus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Tests for the booked reservation screen: cancelling (US 01.04.03) and the cancellation
 * CSV button (US 01.07.02).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ReservationDetailsViewTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val lottery = Lottery(id = "L1", campsiteIds = listOf("abc"))
    private val campsite = Campsite(id = "abc", name = "ABC Park")
    private val nextMonth = LocalDate.now().plusMonths(1)

    private fun booking(start: LocalDate, status: ReservationStatus = ReservationStatus.ACCEPTED) = Reservation(
        id = "r1", entrantId = "abc123", lotteryId = "L1",
        startDate = start.toString(), endDate = start.plusDays(2).toString(), status = status
    )

    private var cancels = 0
    private var downloads = 0

    private fun show(reservation: Reservation, cancelSucceeds: Boolean = true) {
        rule.setContent {
            ReservationDetailsView(
                lottery = lottery,
                campsite = campsite,
                reservation = reservation,
                onCancel = { cancels++; cancelSucceeds },
                onDownloadCsv = { downloads++ },
                onBack = {},
                context = rule.activity,
            )
        }
    }

    @Test
    fun beforeDeadline_showsDeadlineAndCancelIsEnabled() {
        show(booking(nextMonth))
        rule.onNodeWithTag("cancelReservationButton").assertIsEnabled()
        rule.onNodeWithTag("cancelHint").assertTextContains("You can cancel until ${nextMonth.minusDays(1)}")
    }

    @Test
    fun confirmingCancel_showsCancelledBadgeAndDownloadButton() {
        show(booking(nextMonth))
        rule.onNodeWithTag("cancelReservationButton").performClick()
        rule.onNodeWithText("Yes").performClick()

        assertEquals(1, cancels)
        rule.onNodeWithTag("cancelledBadge").assertIsDisplayed()
        rule.onNodeWithTag("cancelReservationButton").assertDoesNotExist()

        rule.onNodeWithTag("downloadCancellationCsv").performClick()
        assertEquals(1, downloads)
    }

    @Test
    fun choosingBack_keepsTheBooking() {
        show(booking(nextMonth))
        rule.onNodeWithTag("cancelReservationButton").performClick()
        rule.onNodeWithText("Back").performClick()

        assertEquals(0, cancels)
        rule.onNodeWithTag("cancelReservationButton").assertIsEnabled()
        rule.onNodeWithTag("cancelledBadge").assertDoesNotExist()
    }

    @Test
    fun onOrAfterStartDate_cancelIsDisabledWithReason() {
        val today = LocalDate.now()
        show(booking(today))
        rule.onNodeWithTag("cancelReservationButton").assertIsNotEnabled()
        rule.onNodeWithTag("cancelHint").assertTextContains("only be cancelled before their start date", substring = true)
    }

    @Test
    fun failedCancel_doesNotShowCancelled() {
        show(booking(nextMonth), cancelSucceeds = false)
        rule.onNodeWithTag("cancelReservationButton").performClick()
        rule.onNodeWithText("Yes").performClick()
        rule.onNodeWithTag("cancelledBadge").assertDoesNotExist()
    }

    @Test
    fun alreadyCancelledBooking_opensInCancelledState() {
        show(booking(nextMonth, ReservationStatus.CANCELLED))
        rule.onNodeWithTag("cancelledBadge").assertIsDisplayed()
        rule.onNodeWithTag("downloadCancellationCsv").assertIsDisplayed()
    }
}
