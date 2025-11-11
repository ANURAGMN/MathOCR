package com.example.eduappocr.data

class AdsRepository(private val dao: AdsAnalyticsDao) {

    companion object {
        private const val HOUR_MS = 3600_000L // 1 hour in milliseconds
        private const val FREE_OCR_PER_HOUR = 2 // 2 free OCRs per hour of ad watch time
    }

    fun getCurrentAnalytics(): AdsAnalytics =
        dao.getAnalyticsOnce() ?: AdsAnalytics(0, 0L, 0, 0)

    fun recordAdWatched(durationMillis: Long): Int {
        val current = getCurrentAnalytics()
        val accumulatedWatchTime = current.totalWatchTimeMillis + durationMillis

        val hours = (accumulatedWatchTime / HOUR_MS).toInt()
        val awardedFreeOcrs = hours * FREE_OCR_PER_HOUR
        val remainingWatchTime = accumulatedWatchTime % HOUR_MS

        val newFree = if (awardedFreeOcrs > 0) current.freeOcrRemaining + awardedFreeOcrs else current.freeOcrRemaining
        val updated = current.copy(
            totalWatchTimeMillis = remainingWatchTime,
            totalAdsCount = current.totalAdsCount + 1,
            freeOcrRemaining = newFree
        )
        dao.insert(updated)
        return awardedFreeOcrs
    }

    fun consumeFreeOcrIfAvailable(): Boolean {
        val current = getCurrentAnalytics()
        return if (current.freeOcrRemaining > 0) {
            dao.insert(current.copy(freeOcrRemaining = current.freeOcrRemaining - 1))
            true
        } else {
            false
        }
    }
}
