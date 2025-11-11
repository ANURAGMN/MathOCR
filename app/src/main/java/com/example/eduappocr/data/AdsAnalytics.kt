package com.example.eduappocr.data

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey

@Entity(tableName = "ads_analytics")
data class AdsAnalytics(
    @PrimaryKey(autoGenerate = true) var id: Int,

    var totalWatchTimeMillis: Long,// total time spent watching ads in milliseconds
    var totalAdsCount: Int,// total number of ads watched
    var freeOcrRemaining: Int// number of free OCR usages remaining
) {
    @Ignore
    constructor() : this(0, 0L, 0, 0)
}