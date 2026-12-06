package `in`.satishyadav.ragaradio.ui.theme

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Observes system clock boundaries (06:00 and 18:00) plus manual time/timezone changes
 * to automatically switch between Daylight (06:00 AM - 05:59 PM) and Night (06:00 PM - 05:59 AM).
 */
object DayNightScheduler {

    const val DAY_START_HOUR = 6
    const val NIGHT_START_HOUR = 18

    /**
     * Returns true when [time] falls in the Daylight window [06:00, 18:00).
     */
    fun isDaylight(time: LocalTime = LocalTime.now()): Boolean {
        val hour = time.hour
        return hour in DAY_START_HOUR until NIGHT_START_HOUR
    }

    /**
     * Computes milliseconds remaining from [now] until the next 06:00 or 18:00 boundary.
     */
    fun millisUntilNextBoundary(now: LocalDateTime = LocalDateTime.now()): Long {
        val nextBoundary = when {
            now.hour < DAY_START_HOUR -> now.toLocalDate().atTime(DAY_START_HOUR, 0)
            now.hour < NIGHT_START_HOUR -> now.toLocalDate().atTime(NIGHT_START_HOUR, 0)
            else -> now.toLocalDate().plusDays(1).atTime(DAY_START_HOUR, 0)
        }
        return Duration.between(now, nextBoundary).toMillis().coerceAtLeast(1_000L)
    }

    /**
     * Emits the current daylight state and updates precisely at 06:00 / 18:00 boundaries
     * or whenever the system time/timezone changes.
     */
    fun observeDaylight(
        context: Context,
        nowProvider: () -> LocalDateTime = { LocalDateTime.now() }
    ): Flow<Boolean> = callbackFlow {
        fun emitNow() {
            trySend(isDaylight(nowProvider().toLocalTime()))
        }

        emitNow()

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                emitNow()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        context.registerReceiver(receiver, filter)

        val tickerJob = launch {
            while (true) {
                val waitMs = millisUntilNextBoundary(nowProvider())
                delay(waitMs)
                emitNow()
            }
        }

        awaitClose {
            tickerJob.cancel()
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.distinctUntilChanged()
}
