package com.example.eduappocr.data

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey

@Entity(tableName = "ads_analytics")
data class AdsAnalytics(
    @PrimaryKey(autoGenerate = true) var id: Int,

    var totalWatchTimeMillis: Long,
    var totalAdsCount: Int,
    var freeOcrRemaining: Int
) {
    @Ignore
    constructor() : this(0, 0L, 0, 0)
}