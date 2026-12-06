package `in`.satishyadav.ragaradio.data.remote

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RadioBrowserApiTest {

    private lateinit var server: MockWebServer
    private lateinit var api: RadioBrowserApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = NetworkModule.createRadioBrowserApi(
            baseUrl = server.url("/").toString(),
            okHttpClient = OkHttpClient()
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun searchStations_parsesHttpAndHlsStationsWithUnknownFields() = runTest {
        val body = """
            [
              {
                "stationuuid": "uuid-1",
                "name": "Morning Bhairav Radio",
                "url": "http://legacy.radio.example:8000/stream",
                "url_resolved": "http://legacy.radio.example:8000/stream",
                "favicon": "https://radio.example/icon.png",
                "country": "India",
                "language": "Hindi",
                "tags": "raga,hindustani",
                "codec": "MP3",
                "bitrate": 128,
                "hls": 0,
                "extra_unmapped_field": "ignored"
              },
              {
                "stationuuid": "uuid-2",
                "name": "Carnatic HLS",
                "url": "https://cdn.example/live/playlist.m3u8",
                "url_resolved": "",
                "country": "India",
                "tags": "carnatic",
                "codec": "AAC",
                "bitrate": 64,
                "hls": 1
              }
            ]
        """.trimIndent()

        server.enqueue(MockResponse().setResponseCode(200).setBody(body))

        val dtos = api.searchStations(tag = "raga")
        val stations = dtos.mapNotNull { it.toDomain() }

        assertEquals(2, stations.size)
        assertEquals("http://legacy.radio.example:8000/stream", stations[0].streamUrl)
        assertFalse(stations[0].isHls)
        assertEquals("https://cdn.example/live/playlist.m3u8", stations[1].streamUrl)
        assertTrue(stations[1].isHls)

        val request = server.takeRequest()
        assertTrue(request.path!!.contains("json/stations/search"))
        assertTrue(request.path!!.contains("tag=raga"))
    }
}
