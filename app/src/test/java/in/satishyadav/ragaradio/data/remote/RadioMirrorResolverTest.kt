package `in`.satishyadav.ragaradio.data.remote

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RadioMirrorResolverTest {

    @Test
    fun resolveMirrors_filtersInvalidHostsShufflesAndCachesActiveMirror() = runTest {
        var lookupCount = 0
        val resolver = RadioMirrorResolver(
            dnsLookup = RadioMirrorResolver.DnsLookup {
                lookupCount++
                listOf(
                    "de1.api.radio-browser.info",
                    "192.0.2.1",
                    "all.api.radio-browser.info",
                    "nl1.api.radio-browser.info.",
                    "fi1.api.radio-browser.info"
                )
            },
            random = Random(42)
        )

        val first = resolver.resolveMirrors()
        assertEquals(3, first.size)
        assertTrue(first.containsAll(
            listOf(
                "https://de1.api.radio-browser.info",
                "https://nl1.api.radio-browser.info",
                "https://fi1.api.radio-browser.info"
            )
        ))
        assertEquals(first.first(), resolver.getActiveMirror())

        // Second call uses in-memory cache without re-querying DNS
        val second = resolver.resolveMirrors()
        assertEquals(1, lookupCount)
        assertEquals(first, second)
    }

    @Test
    fun resolveMirrors_fallsBackToDe1WhenDnsFailsOrReturnsNoValidHosts() = runTest {
        val failingResolver = RadioMirrorResolver(
            dnsLookup = RadioMirrorResolver.DnsLookup { throw RuntimeException("DNS restricted") }
        )
        assertEquals(listOf(RadioMirrorResolver.FALLBACK_MIRROR), failingResolver.resolveMirrors())

        val ipOnlyResolver = RadioMirrorResolver(
            dnsLookup = RadioMirrorResolver.DnsLookup { listOf("91.132.145.114", "2001:db8::1") }
        )
        assertEquals(listOf(RadioMirrorResolver.FALLBACK_MIRROR), ipOnlyResolver.resolveMirrors())
    }
}
