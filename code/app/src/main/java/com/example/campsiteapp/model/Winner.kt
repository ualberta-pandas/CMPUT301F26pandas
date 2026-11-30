package com.example.campsiteapp.model

data class Winner(
    val winnerId: String = "",
    var campsiteId: String = ""   // empty until assigned or chosen
) : java.io.Serializable
