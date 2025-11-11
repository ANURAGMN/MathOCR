package com.example.eduappocr.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanDao {
    // Insert a new ScanEntry
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(scan: ScanEntry): Long
    // Delete a ScanEntry
    @Delete
    fun delete(scan: ScanEntry): Int
    // Get all ScanEntries ordered by timestamp descending
    @Query("SELECT * FROM scans ORDER BY timestamp DESC")
    fun getAllScans(): Flow<List<ScanEntry>>
    // Get recent ScanEntries with a limit
    @Query("SELECT * FROM scans ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentScans(limit: Int): Flow<List<ScanEntry>>
}