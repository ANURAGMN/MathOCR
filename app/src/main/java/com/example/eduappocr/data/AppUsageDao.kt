package com.example.eduappocr.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface AppUsageDao {
    // Insert a new AppUsage entry
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(appUsage: AppUsage): Long

    // Get AppUsage entry for a specific date
    @Query("SELECT * FROM app_usage WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: String): AppUsage?

    // Increment the fields for a specific date
    @Query("""
        UPDATE app_usage
        SET appOpenedCount = appOpenedCount + :openedInc,
            appClosedCount = appClosedCount + :closedInc,
            activeSessionTime = activeSessionTime + :activeAdd,
            passiveSessionTime = passiveSessionTime + :passiveAdd
        WHERE date = :date
    """)

    //increment the fields for a specific date
    suspend fun incrementForDate(
        date: String,
        openedInc: Int,
        closedInc: Int,
        activeAdd: Long,
        passiveAdd: Long
    )

    // Upsert with aggregation
    @Transaction
    suspend fun upsertAggregating(
        date: String,
        openedInc: Int = 0,
        closedInc: Int = 0,
        activeAdd: Long = 0L,
        passiveAdd: Long = 0L
    ) {
        val insertedId = insert(
            AppUsage(
                date = date,
                appOpenedCount = openedInc,
                appClosedCount = closedInc,
                activeSessionTime = activeAdd,
                passiveSessionTime = passiveAdd
            )
        )
        if (insertedId == -1L) {
            incrementForDate(date, openedInc, closedInc, activeAdd, passiveAdd)
        }
    }
    // Delete all entries
    @Query("DELETE FROM app_usage")
    suspend fun deleteAll()
}
