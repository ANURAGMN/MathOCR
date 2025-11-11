package com.example.eduappocr.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scans")
data class ScanEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val imageName: String,// original image file name
    val imagePath: String,// path to the image file
    val resultText: String,// recognized text result
    val timestamp: Long,// time of the scan in milliseconds since epoch
    val tag: String // "TEXT" or "MATH"
)