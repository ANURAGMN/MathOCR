package com.example.eduappocr.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "app_usage",
    indices = [Index(value = ["date"], unique = true)]
)
data class AppUsage(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val date: String, // Format: "YYYY-MM-DD"
    val appOpenedCount: Int = 0,// number of times the app was opened
    val appClosedCount: Int = 0,// number of times the app was closed
    val activeSessionTime: Long = 0L,// total active session time in milliseconds
    val passiveSessionTime: Long = 0L// total passive session time in milliseconds
)
