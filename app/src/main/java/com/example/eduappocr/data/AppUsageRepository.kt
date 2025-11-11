package com.example.eduappocr.data

class AppUsageRepository(private val appUsageDao: AppUsageDao) {
    // Insert or update app usage record by aggregating the values
    suspend fun upsertAggregating(
        date: String,
        openedInc: Int = 0,
        closedInc: Int = 0,
        activeAdd: Long = 0L,
        passiveAdd: Long = 0L
    ) = appUsageDao.upsertAggregating(date, openedInc, closedInc, activeAdd, passiveAdd)

}
