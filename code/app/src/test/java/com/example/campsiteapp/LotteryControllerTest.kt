package com.example.campsiteapp

import com.example.campsiteapp.controller.LotteryController
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import com.example.campsiteapp.data.LotteryStorage
import com.example.campsiteapp.model.Lottery
import org.junit.Assert.assertEquals

// AI made these test-cases (no reason for manual bruh)
class LotteryControllerTest {
    // Registration Nov 10-20, 2026; booking period Dec 1-5, 2026
    private val validLottery = Lottery(
        campsiteIds = listOf("campsiteA"),
        lotteryStartDate = "2026-11-10",
        lotteryEndDate = "2026-11-20",
        bookingStartDate = "2026-12-01",
        bookingEndDate = "2026-12-05",
        numWinners = 2,
        waitlistMax = 5
    )

    @Test
    fun validate_validLottery_returnsNull() {
        assertNull(LotteryController.validate(validLottery))
    }

    @Test
    fun validate_noCampsites_returnsError() {
        assertNotNull(LotteryController.validate(validLottery.copy(campsiteIds = listOf(""))))
    }

    @Test
    fun validate_bookingEndsBeforeItStarts_returnsError() {
        assertNotNull(LotteryController.validate(validLottery.copy(bookingEndDate = "2026-11-30")))
    }

    @Test
    fun validate_registrationEndsBeforeItStarts_returnsError() {
        assertNotNull(LotteryController.validate(validLottery.copy(lotteryEndDate = "2026-11-09")))
    }

    @Test
    fun validate_registrationClosesAfterBookingStarts_returnsError() {
        assertNotNull(LotteryController.validate(validLottery.copy(lotteryEndDate = "2026-12-03")))
    }

    @Test
    fun validate_registrationClosesOnBookingStartDate_isValid() {
        assertNull(LotteryController.validate(validLottery.copy(lotteryEndDate = "2026-12-01")))
    }

    @Test
    fun validate_zeroWinners_returnsError() {
        assertNotNull(LotteryController.validate(validLottery.copy(numWinners = 0)))
    }

    @Test
    fun validate_capacityBelowWinners_returnsError() {
        assertNotNull(LotteryController.validate(validLottery.copy(waitlistMax = 1)))
    }

    @Test
    fun validate_zeroCapacity_meansNoLimitAndIsValid() {
        assertNull(LotteryController.validate(validLottery.copy(waitlistMax = 0)))
    }

    @Test
    fun createLottery_validLottery_savesItAndReturnsNull() {
        val storage = FakeLotteryStorage()

        val result = LotteryController(storage).createLottery(validLottery)

        assertNull(result)
        assertEquals(listOf(validLottery), storage.added)
    }

    @Test
    fun createLottery_invalidLottery_returnsErrorAndSavesNothing() {
        val storage = FakeLotteryStorage()

        val result = LotteryController(storage).createLottery(validLottery.copy(numWinners = 0))

        assertNotNull(result)
        assertEquals(emptyList<Lottery>(), storage.added)
    }

    @Test
    fun updateLottery_validLottery_savesChangesAndReturnsNull() {
        val storage = FakeLotteryStorage()
        val edited = validLottery.copy(id = "lottery1", numWinners = 3)

        val result = LotteryController(storage).updateLottery(edited)

        assertNull(result)
        assertEquals(listOf(edited), storage.updated)
    }

    @Test
    fun updateLottery_invalidLottery_returnsErrorAndSavesNothing() {
        val storage = FakeLotteryStorage()

        val result = LotteryController(storage).updateLottery(
            validLottery.copy(id = "lottery1", campsiteIds = listOf(""))
        )

        assertNotNull(result)
        assertEquals(emptyList<Lottery>(), storage.updated)
    }

    @Test
    fun updateLottery_lotteryWithoutId_returnsErrorAndSavesNothing() {
        val storage = FakeLotteryStorage()

        val result = LotteryController(storage).updateLottery(validLottery)

        assertNotNull(result)
        assertEquals(emptyList<Lottery>(), storage.updated)
    }

    @Test
    fun validate_registrationPeriodNotSet_returnsError() {
        assertNotNull(
            LotteryController.validate(validLottery.copy(bookingStartDate = "", bookingEndDate = ""))
        )
    }

    @Test
    fun validate_emptyCampsiteList_returnsError() {
        assertNotNull(LotteryController.validate(validLottery.copy(campsiteIds = emptyList())))
    }
}

// A stand-in for LotteryDatabase that records saves instead of talking to Firebase.
private class FakeLotteryStorage : LotteryStorage {
    val added = mutableListOf<Lottery>()
    val updated = mutableListOf<Lottery>()

    override fun addLottery(lottery: Lottery) { added.add(lottery) }
    override fun updateLottery(lottery: Lottery) { updated.add(lottery) }
}