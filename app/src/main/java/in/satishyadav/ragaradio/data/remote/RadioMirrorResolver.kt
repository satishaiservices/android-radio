package `in`.satishyadav.ragaradio.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.net.InetAddress
import kotlin.random.Random

/**
 * Resolves live Radio Browser API mirror base URLs dynamically via DNS + reverse DNS
 * per the official Radio Browser specification, shuffling mirrors on startup and
 * caching the active healthy mirror in memory.
 */
class RadioMirrorResolver(
    private val dnsLookup: DnsLookup = SystemDnsLookup,
    private val random: Random = Random.Default
) {
    fun interface DnsLookup {
        suspend fun lookupMirrorHosts(discoveryHost: String): List<String>
    }

    private val mutex = Mutex()

    @Volatile
    private var cachedMirrors: List<String> = emptyList()

    @Volatile
    private var activeMirror: String? = null

    suspend fun resolveMirrors(forceRefresh: Boolean = false): List<String> = mutex.withLock {
        if (!forceRefresh && cachedMirrors.isNotEmpty()) {
            return@withLock orderedWithActiveFirst(cachedMirrors)
        }

        val discovered = runCatching {
            dnsLookup.lookupMirrorHosts(DISCOVERY_HOST)
        }.getOrDefault(emptyList())

        val normalized = discovered
            .mapNotNull { normalizeMirrorUrl(it) }
            .distinct()

        val finalMirrors = if (normalized.isNotEmpty()) {
            normalized.shuffled(random)
        } else {
            listOf(FALLBACK_MIRROR)
        }

        cachedMirrors = finalMirrors
        activeMirror = finalMirrors.first()
        return@withLock finalMirrors
    }

    fun getOrderedMirrorsBlocking(): List<String> {
        val current = cachedMirrors
        if (current.isNotEmpty()) {
            return orderedWithActiveFirst(current)
        }
        return runBlocking { resolveMirrors() }
    }

    fun getActiveMirror(): String =
        activeMirror ?: cachedMirrors.firstOrNull() ?: FALLBACK_MIRROR

    fun markHealthy(mirrorBaseUrl: String) {
        val normalized = normalizeMirrorUrl(mirrorBaseUrl) ?: return
        activeMirror = normalized
        if (!cachedMirrors.contains(normalized)) {
            cachedMirrors = listOf(normalized) + cachedMirrors
        }
    }

    internal fun seedMirrors(mirrors: List<String>) {
        val normalized = mirrors.mapNotNull { normalizeMirrorUrl(it) }.distinct()
        cachedMirrors = normalized.ifEmpty { listOf(FALLBACK_MIRROR) }
        activeMirror = cachedMirrors.first()
    }

    private fun orderedWithActiveFirst(mirrors: List<String>): List<String> {
        val active = activeMirror ?: return mirrors
        if (!mirrors.contains(active)) return mirrors
        return listOf(active) + mirrors.filterNot { it == active }
    }

    companion object {
        const val DISCOVERY_HOST = "all.api.radio-browser.info"
        const val FALLBACK_MIRROR = "https://de1.api.radio-browser.info"

        private val IPV4_REGEX = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

        fun isValidMirrorHostname(host: String): Boolean {
            val cleaned = host.trim().trimEnd('.')
            if (cleaned.isBlank()) return false
            if (cleaned.equals(DISCOVERY_HOST, ignoreCase = true)) return false
            if (IPV4_REGEX.matches(cleaned) || cleaned.contains(":")) return false
            return cleaned.contains(".")
        }

        fun normalizeMirrorUrl(hostOrUrl: String): String? {
            val trimmed = hostOrUrl.trim().trimEnd('/')
            if (trimmed.isBlank()) return null
            return if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else if (isValidMirrorHostname(trimmed)) {
                "https://${trimmed.trimEnd('.')}"
            } else {
                null
            }
        }
    }
}

object SystemDnsLookup : RadioMirrorResolver.DnsLookup {
    override suspend fun lookupMirrorHosts(discoveryHost: String): List<String> =
        withContext(Dispatchers.IO) {
            val addresses = InetAddress.getAllByName(discoveryHost)
            addresses.mapNotNull { address ->
                val canonical = runCatching { address.canonicalHostName }.getOrNull().orEmpty()
                canonical.takeIf { RadioMirrorResolver.isValidMirrorHostname(it) }
            }.distinct()
        }
}
