package com.example.suixinji.api

import com.example.suixinji.data.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    @GET("api/moods")
    suspend fun getMonthlyMoods(@Query("month") month: String): List<DailyMood>

    @POST("api/moods")
    suspend fun setDailyMood(@Body request: DailyMoodRequest): Response<Unit>

    @GET("api/moments")
    suspend fun getMoments(@Query("date") date: String?): List<Moment>

    @Multipart
    @POST("api/moments")
    suspend fun createMoment(
        @Part("content") content: RequestBody?,
        @Part("emoji") emoji: RequestBody?,
        @Part image: MultipartBody.Part?
    ): Moment

    @GET("api/stats/moods")
    suspend fun getMoodStats(@Query("month") month: String): List<MoodStats>
}
