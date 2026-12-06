package `in`.satishyadav.ragaradio.player

import `in`.satishyadav.ragaradio.data.model.RadioStation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
