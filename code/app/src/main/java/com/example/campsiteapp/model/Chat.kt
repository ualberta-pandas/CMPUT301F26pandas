package com.example.campsiteapp.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ServerTimestamp

class Chat(
    @DocumentId
    var chatId: String = "",
    var userIds: List<String> = emptyList(),
    var userNames: List<String> = emptyList(),
    var lastMessageText: String = "",
    var lastMessageSenderIndex: Int = 0,
    var userProfileImages: List<String> = emptyList(),
    @ServerTimestamp
    var lastMessageTimestamp: Timestamp? = null
){
    fun getOtherUserIndex(userId:String): Int{
        val ids = this.userIds

        if (ids.size==2) {
            return if (ids[0] == userId) {
                1
            } else {
                0
            }
        }
        return -1
    }
    fun getUserIndex(userId:String): Int{
        val ids = this.userIds

        if (ids.size==2) {
            return if (ids[0] == userId) {
                0
            } else {
                1
            }
        }
        return -1
    }
}
