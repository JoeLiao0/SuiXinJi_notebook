package com.example.suixinji.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MomentDao {
    @Query("SELECT * FROM moments WHERE createdAt LIKE :datePattern ORDER BY createdAt DESC")
    fun getMomentsByDate(datePattern: String): Flow<List<LocalMoment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoment(moment: LocalMoment)

    @Query("DELETE FROM moments WHERE id = :id")
    suspend fun deleteMoment(id: Int)
}

@Dao
interface DailyMoodDao {
    @Query("SELECT * FROM daily_moods WHERE date = :date")
    fun getDailyMood(date: String): Flow<LocalDailyMood?>
    
    @Query("SELECT * FROM daily_moods WHERE date LIKE :monthPattern")
    suspend fun getMonthlyMoods(monthPattern: String): List<LocalDailyMood>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyMood(dailyMood: LocalDailyMood)
}
