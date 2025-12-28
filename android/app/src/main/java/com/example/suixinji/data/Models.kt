package com.example.suixinji.data

data class DailyMood(
    val date: String,
    val emoji: String,
    val summary: String?
)

data class Moment(
    val id: Int,
    val content: String?,
    val image_url: String?,
    val emoji: String?,
    val created_at: String
)

data class MoodStats(
    val emoji: String,
    val count: Int
)

data class MomentRequest(
    val content: String?,
    val emoji: String?
    // Image is handled separately via Multipart
)

data class DailyMoodRequest(
    val date: String,
    val emoji: String,
    val summary: String?
)
