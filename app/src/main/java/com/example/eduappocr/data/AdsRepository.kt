package com.example.eduappocr.data

class AdsRepository(private val dao: AdsAnalyticsDao) {

    companion object {
        private const val HOUR_MS = 3600_000L
        private const val FREE_OCR_PER_HOUR = 2
    }

    // Flow emitting current analytics once (can be improved later with Room Flow)
    fun getCurrentAnalytics() = dao.getAnalyticsOnce() ?: AdsAnalytics()

    /**
     * Records ad watch duration.
     * For every full hour watched, awards 2 free OCR usages.
     * Returns how many free OCRs awarded in this call.
     */
    suspend fun recordAdWatched(durationMillis: Long): Int {
        val current = getCurrentAnalytics()

        val accumulatedWatchTime = current.totalWatchTimeMillis + durationMillis
        val awardedFreeOcrs = (accumulatedWatchTime / HOUR_MS).toInt() * FREE_OCR_PER_HOUR
        val remainingWatchTime = accumulatedWatchTime % HOUR_MS

        // Add awarded free OCR, update total ads count, update residual watch time
        val updated = current.copy(
            totalWatchTimeMillis = remainingWatchTime,
            totalAdsCount = current.totalAdsCount + 1,
            freeOcrRemaining = current.freeOcrRemaining + awardedFreeOcrs
        )
        dao.insert(updated)
        return awardedFreeOcrs
    }

    /**
     * Consumes one free OCR usage if available.
     * Returns true if free usage consumed (ad-free),
     * false if no free usage left (ads required).
     */
    suspend fun consumeFreeOcrIfAvailable(): Boolean {
        val current = getCurrentAnalytics()
        return if (current.freeOcrRemaining > 0) {
            dao.insert(current.copy(freeOcrRemaining = current.freeOcrRemaining - 1))
            true
        } else {
            false
        }
    }
}
