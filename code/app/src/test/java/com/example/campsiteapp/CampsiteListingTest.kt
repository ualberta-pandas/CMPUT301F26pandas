package com.example.campsiteapp

import com.example.campsiteapp.model.Campsite
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.lotteryToShow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CampsiteListingTest {

    private val campsite = Campsite(id = "campsiteA")
    private val today = "2026-11-28"

    private fun lottery(
        id: String,
        start: String,
        end: String,
        campsiteIds: List<String> = listOf("campsiteA")
    ) = Lottery(id = id, campsiteIds = campsiteIds, lotteryStartDate = start, lotteryEndDate = end)

    @Test
    fun lotteryToShow_noLotteries_returnsNull() {
        assertNull(lotteryToShow(campsite, emptyList(), today))
    }

    @Test
    fun lotteryToShow_openLottery_isReturned() {
        val open = lottery("open", "2026-11-20", "2026-12-05")

        assertEquals(open, lotteryToShow(campsite, listOf(open), today))
    }

    @Test
    fun lotteryToShow_openBeatsUpcoming() {
        val open = lottery("open", "2026-11-20", "2026-12-05")
        val upcoming = lottery("upcoming", "2026-12-10", "2026-12-20")

        assertEquals(open, lotteryToShow(campsite, listOf(upcoming, open), today))
    }

    @Test
    fun lotteryToShow_noOpenLottery_picksSoonestUpcoming() {
        val later = lottery("later", "2027-01-10", "2027-01-20")
        val sooner = lottery("sooner", "2026-12-10", "2026-12-20")

        assertEquals(sooner, lotteryToShow(campsite, listOf(later, sooner), today))
    }

    @Test
    fun lotteryToShow_onlyClosedLotteries_returnsNull() {
        val closed = lottery("closed", "2026-10-01", "2026-11-01")

        assertNull(lotteryToShow(campsite, listOf(closed), today))
    }

    @Test
    fun lotteryToShow_lotteryForAnotherCampsite_isIgnored() {
        val other = lottery("other", "2026-11-20", "2026-12-05", campsiteIds = listOf("campsiteB"))

        assertNull(lotteryToShow(campsite, listOf(other), today))
    }

    @Test
    fun lotteryToShow_matchesOnEmbeddedCampsite() {
        val embedded = lottery("embedded", "2026-11-20", "2026-12-05", campsiteIds = emptyList())
            .copy(campsite = campsite)

        assertEquals(embedded, lotteryToShow(campsite, listOf(embedded), today))
    }
}