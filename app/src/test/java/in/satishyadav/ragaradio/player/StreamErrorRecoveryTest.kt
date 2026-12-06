package `in`.satishyadav.ragaradio.player

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import `in`.satishyadav.ragaradio.data.model.RadioStation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StreamErrorRecoveryTest {

    private val stationWithDistinctUrls = RadioStation(
        uuid = "st-1",
        name = "Test Raga FM",
        streamUrl = "https://resolved.example/dead.mp3",
        primaryUrl = "http://primary.example:8000/live",
        faviconUrl = "",
        country = "India",
        language = "Hindi",
        tags = "raga",
        codec = "MP3",
        bitrate = 128
    )

    @Test
    fun resolveErrorAction_retriesPrimaryUrlOnceWhenDistinctFromResolvedUrl() {
        val action = RadioPlayerController.resolveErrorAction(
            station = stationWithDistinctUrls,
            currentPlayingUrl = stationWithDistinctUrls.streamUrl,
            hasAttemptedFallback = false
        )

        assertTrue(action is StreamErrorAction.RetryPrimaryUrl)
        assertEquals(
            "http://primary.example:8000/live",
            (action as StreamErrorAction.RetryPrimaryUrl).fallbackUrl
        )
    }

    @Test
    fun resolveErrorAction_resetsToIdleWithSnackbarMessageAfterFallbackOrSameUrl() {
        val afterFallback = RadioPlayerController.resolveErrorAction(
            station = stationWithDistinctUrls,
            currentPlayingUrl = stationWithDistinctUrls.primaryUrl,
            hasAttemptedFallback = true
        )
        assertTrue(afterFallback is StreamErrorAction.ResetToIdle)
        assertEquals(
            RadioPlayerController.OFFLINE_ERROR_MESSAGE,
            (afterFallback as StreamErrorAction.ResetToIdle).userMessage
        )

        val sameUrlStation = stationWithDistinctUrls.copy(
            primaryUrl = stationWithDistinctUrls.streamUrl
        )
        val noAlternate = RadioPlayerController.resolveErrorAction(
            station = sameUrlStation,
            currentPlayingUrl = sameUrlStation.streamUrl,
            hasAttemptedFallback = false
        )
        assertTrue(noAlternate is StreamErrorAction.ResetToIdle)
    }

    @Test
    fun isValidStreamUrl_rejectsMalformedAndEmptyUrls() {
        assertFalse(RadioPlayerController.isValidStreamUrl(""))
        assertFalse(RadioPlayerController.isValidStreamUrl("   "))
        assertFalse(RadioPlayerController.isValidStreamUrl("not-a-url"))
        assertFalse(RadioPlayerController.isValidStreamUrl("ftp://radio.example/stream"))
        assertFalse(RadioPlayerController.isValidStreamUrl("http://"))
        assertFalse(RadioPlayerController.isValidStreamUrl("https://bad host/stream"))

        assertTrue(RadioPlayerController.isValidStreamUrl("http://94.130.113.214:8000/schizoid"))
        assertTrue(RadioPlayerController.isValidStreamUrl("https://ice2.somafm.com/dronezone-128-mp3"))
    }

    @Test
    fun playStation_withMalformedUrlResetsToIdleAndEmitsSnackbarError() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = RadioPlayerController(
            context = context,
            sleepTimerController = SleepTimerController(scope = this)
        )

        val emittedMessages = mutableListOf<String>()
        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            emittedMessages.add(controller.snackbarEvents.first())
        }

        val badStation = stationWithDistinctUrls.copy(
            streamUrl = "   ",
            primaryUrl = "not-a-valid-url"
        )
        controller.playStation(badStation)

        assertFalse(controller.state.value.isPlaying)
        assertFalse(controller.state.value.isBuffering)
        assertEquals(RadioPlayerController.MALFORMED_URL_MESSAGE, controller.state.value.errorMessage)
        assertEquals(listOf(RadioPlayerController.MALFORMED_URL_MESSAGE), emittedMessages)
        collectJob.cancel()
        controller.release()
    }
}
