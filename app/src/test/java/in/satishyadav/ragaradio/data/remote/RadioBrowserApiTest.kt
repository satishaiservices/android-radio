package `in`.satishyadav.ragaradio.data.remote

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RadioBrowserApiTest {

    private lateinit var primaryServer: MockWebServer
    private lateinit var secondaryServer: MockWebServer
    private lateinit var resolver: RadioMirrorResolver
    private lateinit var api: RadioBrowserApi

    @Before
    fun setUp() {
        primaryServer = MockWebServer()
        secondaryServer = MockWebServer()
        primaryServer.start()
        secondaryServer.start()

        resolver = RadioMirrorResolver()
        resolver.seedMirrors(
            listOf(
                primaryServer.url("/").toString(),
                secondaryServer.url("/").toString()
            )
        )

        val client = NetworkModule.createOkHttpClient(resolver)
        api = NetworkModule.createRadioBrowserApi(
            baseUrl = primaryServer.url("/").toString(),
            mirrorResolver = resolver,
            okHttpClient = client
        )
    }

    @After
    fun tearDown() {
        primaryServer.shutdown()
        secondaryServer.shutdown()
    }

    @Test
    fun interceptor_injectsUserAgentAndRetries5xxOnNextMirror() = runTest {
        primaryServer.enqueue(MockResponse().setResponseCode(503).setBody("Unavailable"))
        secondaryServer.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                [
                  {
                    "stationuuid": "uuid-1",
                    "name": "Morning Bhairav Radio",
                    "url": "http://fallback.example:8000/stream",
                    "url_resolved": "http://resolved.example:8000/stream",
                    "favicon": "https://radio.example/icon.png",
                    "tags": "raga,hindustani",
                    "country": "India",
                    "countrycode": "IN",
                    "language": "Hindi",
                    "codec": "MP3",
                    "bitrate": 128,
                    "votes": 420,
                    "clickcount": 1500
                  }
                ]
                """.trimIndent()
            )
        )

        val stations = api.searchStations(
            name = "Bhairav",
            countryCode = "IN",
            tag = "raga",
            offset = 0
        ).mapNotNull { it.toDomain() }

        assertEquals(1, stations.size)
        val s = stations[0]
        assertEquals("http://resolved.example:8000/stream", s.streamUrl)
        assertEquals("IN", s.countryCode)
        assertEquals(420, s.votes)
        assertEquals(1500, s.clickCount)

        val firstReq = primaryServer.takeRequest()
        assertEquals(RadioBrowserInterceptor.USER_AGENT, firstReq.getHeader("User-Agent"))
        assertTrue(firstReq.path!!.contains("json/stations/search"))
        assertTrue(firstReq.path!!.contains("countrycode=IN"))
        assertTrue(firstReq.path!!.contains("tag=raga"))
        assertTrue(firstReq.path!!.contains("hidebroken=true"))

        val secondReq = secondaryServer.takeRequest()
        assertEquals(RadioBrowserInterceptor.USER_AGENT, secondReq.getHeader("User-Agent"))
        // Healthy secondary mirror should now be cached as active
        assertEquals(
            secondaryServer.url("/").toString().trimEnd('/'),
            resolver.getActiveMirror()
        )
    }

    @Test
    fun api_supportsTopClickCountriesTagsAndClickPingEndpoints() = runTest {
        primaryServer.enqueue(MockResponse().setResponseCode(200).setBody("[]"))
        primaryServer.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """[{"name":"India","iso_3166_1":"IN","stationcount":950}]"""
            )
        )
        primaryServer.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """[{"name":"raga","stationcount":120}]"""
            )
        )
        primaryServer.enqueue(MockResponse().setResponseCode(200).setBody("{}"))

        api.getTopClickedStations()
        val countries = api.getCountries().mapNotNull { it.toDomain() }
        val tags = api.getTags().mapNotNull { it.toDomain() }
        val clickResp = api.registerStationClick("uuid-1")

        assertEquals("IN", countries.single().countryCode)
        assertEquals(950, countries.single().stationCount)
        assertEquals("raga", tags.single().name)
        assertTrue(clickResp.isSuccessful)

        val topClickReq = primaryServer.takeRequest()
        assertTrue(topClickReq.path!!.contains("json/stations/topclick/50"))
        assertTrue(topClickReq.path!!.contains("hidebroken=true"))

        val countriesReq = primaryServer.takeRequest()
        assertTrue(countriesReq.path!!.contains("json/countries"))

        val tagsReq = primaryServer.takeRequest()
        assertTrue(tagsReq.path!!.contains("json/tags"))
        assertTrue(tagsReq.path!!.contains("limit=50"))

        val pingReq = primaryServer.takeRequest()
        assertEquals("GET", pingReq.method)
        assertTrue(pingReq.path!!.contains("json/url/uuid-1"))
    }

    @Test
    fun dtoMapping_fallsBackToPrimaryUrlWhenUrlResolvedIsBlank() = runTest {
        primaryServer.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                [
                  {
                    "stationuuid": "uuid-fallback",
                    "name": "Legacy HTTP Radio",
                    "url": "http://legacy.radio.example:8000/live",
                    "url_resolved": "",
                    "country": "India",
                    "countrycode": "IN",
                    "codec": "MP3",
                    "bitrate": 128
                  }
                ]
                """.trimIndent()
            )
        )

        val stations = api.getTopClickedStations().mapNotNull { it.toDomain() }
        assertEquals(1, stations.size)
        assertEquals("http://legacy.radio.example:8000/live", stations[0].streamUrl)
        assertEquals("http://legacy.radio.example:8000/live", stations[0].primaryUrl)
    }
}
