package com.example.campsiteapp.controller

import com.example.campsiteapp.data.LotteryDatabase
import com.example.campsiteapp.model.Lottery
import com.example.campsiteapp.model.Winner
import com.google.firebase.Firebase
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PoolingSystem {
    val db = Firebase.firestore.collection("lotteries")
    private var lotteryDatabase: LotteryDatabase = LotteryDatabase()

    /**
        Runs a query to find the number of lotteries that have a termination date equal to, or less than the current date.
        Is called whenever a user calls MainActivity. The query is what we want, and the addOnSucessListener calls the query,
        and gives us the results that we can go through
     **/
    fun getTerminatedLotteries(): ArrayList<Lottery>{
        val drawnLotteries: ArrayList<Lottery> = ArrayList()

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val query: Query = db.whereLessThan("lotteryEndDate", today)

        query.get().addOnSuccessListener { result ->
            for (doc in result){
                val lottery = doc.toObject(Lottery::class.java).copy(id = doc.id)
                lottery.winners.removeAll { it.winnerId.isBlank() }
                if (lottery.winners.isNotEmpty() || lottery.waitlist.none { it.isNotBlank() }) continue

                drawnLotteries.add(lottery) // Might help when it comes to debugging

                for (i in 1..lottery.numWinners) {
                    drawLotteryWinner(lottery)
                }

                lotteryDatabase.updateLottery(lottery)
            }
        }

        return drawnLotteries
    }

    /**
        Randomly selects a winner for the lottery. Only called from the getTerminatedLotteries function,
        when it returns a list of lotteries that are past their due date
    **/
    fun drawLotteryWinner(lottery: Lottery){
        val lotteryWaitlist = lottery.waitlist
            .filter { id -> id.isNotBlank() && lottery.winners.none { it.winnerId == id } }
            .toMutableList()

        if (lotteryWaitlist.isNotEmpty()) {
            val randomDeviceId: String = lotteryWaitlist.random()
            lottery.winners.add(
                Winner(
                    winnerId = randomDeviceId,
                    campsiteId = lottery.campsiteIds.singleOrNull() ?: ""  // multi lottery: winner chooses later
                )
            )
            lotteryWaitlist.remove(randomDeviceId)
        } else {
            lottery.winners.add(Winner(winnerId = "NullPerson"))
        }
    }
}