package com.example.campsiteapp.controller

import com.example.campsiteapp.model.Lottery
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.firestore

object EntrantWaitlistController {

    fun addEntrantToWaitlist(lottery: Lottery, deviceId: String) {
        Firebase.firestore.collection("lotteries").document(lottery.id)
            .update("waitlist", FieldValue.arrayUnion(deviceId))
        if (!lottery.waitlist.contains(deviceId)) lottery.waitlist.add(deviceId)
    }

    fun removeEntrantFromWaitlist(lottery: Lottery?, deviceId: String) {
        if (lottery == null) return
        Firebase.firestore.collection("lotteries").document(lottery.id)
            .update("waitlist", FieldValue.arrayRemove(deviceId))
        lottery.waitlist.remove(deviceId)
    }

    fun verifyUserOnWaitlist(lottery: Lottery?, deviceId: String): Boolean {
        return lottery?.waitlist?.contains(deviceId) ?: false
    }
}