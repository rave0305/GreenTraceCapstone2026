package com.example.greentracecapstone

data class ActivityItem(
    val id: Int,
    val name: String,
    val date: String,
    val location: String,
    val details: String,
    val imageUrl: String = "",
    val badgePrimary: String = "",
    val badgeSecondary: String = "",
    val timeStart: String = "",
    val timeEnd: String = "",
    val participantsCount: Int = 0,
    val capacity: Int = 0,
    val meetupPoint: String = ""
)
