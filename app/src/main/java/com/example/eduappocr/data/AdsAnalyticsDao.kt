package com.example.eduappocr.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface AdsAnalyticsDao {

    @Query("SELECT * FROM ads_analytics LIMIT 1")
    fun getAnalyticsOnce(): AdsAnalytics?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(analytics: AdsAnalytics): Long

}