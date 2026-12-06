package `in`.satishyadav.ragaradio.player

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SleepTimerControllerTest {

    @Test
    fun sleepTimerState_formatsMmSsAndExposesAllPresets() {
        assertEquals(listOf(15, 30, 45, 60, 90), SleepTimerController.PRESET_MINUTES)
        assertEquals("15:00", SleepTimerState(isActive = true, remainingSeconds = 900).formattedRemaining)
        assertEquals("00:05", SleepTimerState(isActive = true, remainingSeconds = 5).formattedRemaining)
        assertEquals("00:00", SleepTimerState(isActive = false, remainingSeconds = 0).formattedRemaining)
    }

    @Test
    fun sleepTimer_fadesVolumeOverFinal5SecondsAndPausesAtZero() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val timerScope = TestScope(dispatcher)
        val controller = SleepTimerController(scope = timerScope)

        val observedVolumes = mutableListOf<Float>()
        var expiredCount = 0

        controller.startSeconds(
            totalSeconds = 8,
            onVolumeChanged = { observedVolumes += it },
            onTimerExpired = { expiredCount++ }
        )

        // Advance 3 seconds (8 -> 7 -> 6 -> 5): not fading yet
        timerScope.advanceTimeBy(3_001)
        assertTrue(controller.state.value.isActive)
        assertEquals(5, controller.state.value.remainingSeconds)
        assertTrue(controller.state.value.isFadingOut)
        assertTrue(controller.state.value.volumeFactor <= 1.0f)

        // Advance past final 5 seconds -> reaches 00:00
        timerScope.advanceTimeBy(5_500)
        assertEquals(1, expiredCount)
        assertFalse(controller.state.value.isActive)
        // Fade sequence decreased below 1.0f down to 0.0f, then restored 1.0f after pausing
        assertTrue(observedVolumes.any { it in 0.05f..0.95f })
        assertTrue(observedVolumes.contains(0.0f))
        assertEquals(1.0f, observedVolumes.last(), 0.001f)
    }
}
