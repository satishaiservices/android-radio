package `in`.satishyadav.ragaradio.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SleepTimerState(
    val isActive: Boolean = false,
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val volumeFactor: Float = 1.0f,
    val isFadingOut: Boolean = false
) {
    val formattedRemaining: String
        get() {
            val mins = (remainingSeconds / 60).coerceAtLeast(0)
            val secs = (remainingSeconds % 60).coerceAtLeast(0)
            return "%02d:%02d".format(mins, secs)
        }
}

/**
 * Manages preset sleep timer countdowns (Off, 15, 30, 45, 60, 90 min) with live mm:ss
 * formatting and a smooth 5-second volume fade-out before pausing playback and releasing
 * the wake lock at 00:00.
 */
class SleepTimerController(
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {
    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var volumeCallback: ((Float) -> Unit)? = null

    fun startMinutes(
        minutes: Int?,
        onVolumeChanged: (Float) -> Unit,
        onTimerExpired: () -> Unit
    ) {
        if (minutes == null || minutes <= 0) {
            cancel(onVolumeChanged)
            return
        }
        startSeconds(minutes * 60, onVolumeChanged, onTimerExpired)
    }

    internal fun startSeconds(
        totalSeconds: Int,
        onVolumeChanged: (Float) -> Unit,
        onTimerExpired: () -> Unit
    ) {
        timerJob?.cancel()
        if (totalSeconds <= 0) {
            cancel(onVolumeChanged)
            return
        }

        volumeCallback = onVolumeChanged
        onVolumeChanged(1.0f)
        _state.value = SleepTimerState(
            isActive = true,
            totalSeconds = totalSeconds,
            remainingSeconds = totalSeconds,
            volumeFactor = 1.0f,
            isFadingOut = totalSeconds <= FADE_DURATION_SECONDS
        )

        timerJob = scope.launch {
            for (remaining in totalSeconds downTo 1) {
                val fading = remaining <= FADE_DURATION_SECONDS
                _state.update {
                    it.copy(
                        isActive = true,
                        remainingSeconds = remaining,
                        isFadingOut = fading
                    )
                }

                if (fading) {
                    // 4 smooth 250ms fade steps per second over the final 5 seconds (20 steps total)
                    val totalSteps = FADE_DURATION_SECONDS * SUB_STEPS_PER_SECOND
                    val elapsedFadeSeconds = FADE_DURATION_SECONDS - remaining
                    for (subStep in 0 until SUB_STEPS_PER_SECOND) {
                        val completedSteps = elapsedFadeSeconds * SUB_STEPS_PER_SECOND + subStep
                        val factor = (1.0f - (completedSteps.toFloat() / totalSteps.toFloat()))
                            .coerceIn(0f, 1f)
                        _state.update { it.copy(volumeFactor = factor) }
                        onVolumeChanged(factor)
                        delay(SUB_STEP_MS)
                    }
                } else {
                    delay(1_000L)
                }
            }

            // Reached 00:00: mute, pause playback & release wake lock, then restore volume
            _state.update {
                it.copy(
                    remainingSeconds = 0,
                    volumeFactor = 0f,
                    isFadingOut = true
                )
            }
            onVolumeChanged(0f)
            onTimerExpired()
            _state.value = SleepTimerState()
            onVolumeChanged(1.0f)
        }
    }

    fun cancel(onVolumeChanged: ((Float) -> Unit)? = volumeCallback) {
        timerJob?.cancel()
        timerJob = null
        _state.value = SleepTimerState()
        onVolumeChanged?.invoke(1.0f)
    }

    companion object {
        const val FADE_DURATION_SECONDS = 5
        private const val SUB_STEPS_PER_SECOND = 4
        private const val SUB_STEP_MS = 250L
        val PRESET_MINUTES: List<Int> = listOf(15, 30, 45, 60, 90)
    }
}
