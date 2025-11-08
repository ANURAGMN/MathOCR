package com.example.eduappocr.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scans")
data class ScanEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val imageName: String,
    val imagePath: String,
    val resultText: String,
    val timestamp: Long,
    val tag: String // "TEXT" or "MATH"
)