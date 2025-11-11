package com.example.eduappocr.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface AdsAnalyticsDao {
    // Get the single AdsAnalytics entry
    @Query("SELECT * FROM ads_analytics LIMIT 1")
     fun getAnalyticsOnce(): AdsAnalytics?

    // Insert or update the AdsAnalytics entry
    @Insert(onConflict = OnConflictStrategy.REPLACE)
     fun insert(analytics: AdsAnalytics): Long
}
