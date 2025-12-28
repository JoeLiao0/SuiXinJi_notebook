package com.example.suixinji.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "moments")
data class LocalMoment(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val content: String?,
    val imageUrl: String?,
    val emoji: String?,
    val createdAt: String
)

@Entity(tableName = "daily_moods")
data class LocalDailyMood(
    @PrimaryKey
    val date: String,
    val emoji: String,
    val summary: String?
)
