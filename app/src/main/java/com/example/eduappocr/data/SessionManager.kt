package com.example.eduappocr.data

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class SessionManager private constructor(
    private val repository: AppUsageRepository
) : DefaultLifecycleObserver {
    private var activeSessionStart: Long = 0L
    private var passiveSessionStart: Long = 0L
    private var sessionActiveTime: Long = 0L
    private var sessionPassiveTime: Long = 0L
    private var currentDateKey: String = dateKeyFromMillis(System.currentTimeMillis())

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    override fun onStart(owner: LifecycleOwner) {
        super.onStart(owner)
        val now = System.currentTimeMillis()
        val todayKey = dateKeyFromMillis(now)

        if (todayKey != currentDateKey) {
            val prevKey = currentDateKey
            if (sessionActiveTime > 0L || sessionPassiveTime > 0L) {
                val act = sessionActiveTime
                val pas = sessionPassiveTime
                scope.launch {
                    repository.upsertAggregating(prevKey, activeAdd = act, passiveAdd = pas)
                }
            }
            sessionActiveTime = 0L
            sessionPassiveTime = 0L
            currentDateKey = todayKey
        }

        if (passiveSessionStart > 0L) {
            sessionPassiveTime += now - passiveSessionStart
            passiveSessionStart = 0L
        }

        activeSessionStart = now
        scope.launch {
            repository.upsertAggregating(currentDateKey, openedInc = 1)
        }
    }

    override fun onResume(owner: LifecycleOwner) {
        super.onResume(owner)
        val now = System.currentTimeMillis()
        val todayKey = dateKeyFromMillis(now)

        if (todayKey != currentDateKey) {
            val prevKey = currentDateKey
            if (sessionActiveTime > 0L || sessionPassiveTime > 0L) {
                val act = sessionActiveTime
                val pas = sessionPassiveTime
                scope.launch {
                    repository.upsertAggregating(prevKey, activeAdd = act, passiveAdd = pas)
                }
            }
            sessionActiveTime = 0L
            sessionPassiveTime = 0L
            currentDateKey = todayKey
        }

        if (passiveSessionStart > 0L) {
            sessionPassiveTime += now - passiveSessionStart
            passiveSessionStart = 0L
        }
        activeSessionStart = now
    }

    override fun onStop(owner: LifecycleOwner) {
        super.onStop(owner)
        val now = System.currentTimeMillis()

        if (activeSessionStart > 0L) {
            sessionActiveTime += now - activeSessionStart
            activeSessionStart = 0L
        }

        val act = sessionActiveTime
        val pas = sessionPassiveTime
        scope.launch {
            repository.upsertAggregating(currentDateKey, closedInc = 1, activeAdd = act, passiveAdd = pas)
        }

        sessionActiveTime = 0L
        sessionPassiveTime = 0L

        passiveSessionStart = now
    }

    private fun dateKeyFromMillis(timeMillis: Long): String {
        val tz = TimeZone.getDefault()
        val cal = Calendar.getInstance(tz)
        cal.timeInMillis = timeMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = tz
        return sdf.format(cal.time)
    }

    companion object {
        @Volatile private var INSTANCE: SessionManager? = null

        fun getInstance(repository: AppUsageRepository) =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: SessionManager(repository).also { INSTANCE = it }
            }
    }
}
