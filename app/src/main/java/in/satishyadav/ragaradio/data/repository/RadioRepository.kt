package `in`.satishyadav.ragaradio.data.repository

import `in`.satishyadav.ragaradio.data.CuratedStations
import `in`.satishyadav.ragaradio.data.local.FavoriteStationDao
import `in`.satishyadav.ragaradio.data.local.FavoriteStationEntity
import `in`.satishyadav.ragaradio.data.local.StationDao
import `in`.satishyadav.ragaradio.data.local.StationEntity
import `in`.satishyadav.ragaradio.data.model.RadioCountry
import `in`.satishyadav.ragaradio.data.model.RadioStation
import `in`.satishyadav.ragaradio.data.model.RadioTag
import `in`.satishyadav.ragaradio.data.remote.RadioBrowserApi
import `in`.satishyadav.ragaradio.data.remote.RadioMirrorResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID

class RadioRepository(
    private val favoriteDao: FavoriteStationDao,
    private val stationDao: StationDao,
    private val api: RadioBrowserApi,
    private val mirrorResolver: RadioMirrorResolver = RadioMirrorResolver(),
    private val backgroundScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {
    fun observeFavorites(query: String = ""): Flow<List<RadioStation>> {
        val clean = query.trim()
        val source = if (clean.isEmpty()) {
            favoriteDao.observeFavorites()
        } else {
            favoriteDao.searchFavorites(clean)
        }
        return source.map { list -> list.map { it.toDomain() } }
    }

    fun observeFavoriteIds(): Flow<Set<String>> =
        favoriteDao.observeFavoriteIds().map { it.toSet() }

    fun observeRecentlyPlayed(): Flow<List<RadioStation>> =
        combine(
            stationDao.observeRecentlyPlayed(),
            favoriteDao.observeFavoriteIds()
        ) { recents, favIds ->
            val favSet = favIds.toSet()
            recents.map { it.toDomain(isFavorite = favSet.contains(it.stationUuid)) }
        }

    suspend fun warmUpMirrors(): List<String> = mirrorResolver.resolveMirrors()

    suspend fun ensureSeeded() {
        val seeded = CuratedStations.stations.map { station ->
            val existing = stationDao.getById(station.uuid)
            StationEntity.fromDomain(
                station.copy(lastPlayedAt = existing?.lastPlayedAt ?: 0L)
            )
        }
        stationDao.upsertStations(seeded)
    }

    suspend fun discoverStations(
        query: String = "",
        countryCode: String? = null,
        genreTag: String = "indian",
        offset: Int = 0
    ): Result<List<RadioStation>> {
        val favoriteIds = favoriteDao.getFavoriteIds().toSet()
        val cleanQuery = query.trim().takeIf { it.isNotEmpty() }
        val cleanCountry = countryCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        val cleanTag = genreTag.trim().lowercase().takeIf { it.isNotEmpty() && it != "all" }

        return runCatching {
            mirrorResolver.resolveMirrors()
            val remoteDtos = if (cleanQuery != null || cleanCountry != null || cleanTag != null) {
                val primaryResults = api.searchStations(
                    name = cleanQuery,
                    countryCode = cleanCountry,
                    tag = cleanTag,
                    order = "clickcount",
                    reverse = true,
                    hideBroken = true,
                    limit = 60,
                    offset = offset.takeIf { it > 0 }
                )
                if (primaryResults.isEmpty() && cleanQuery != null && cleanTag == null) {
                    api.searchStations(
                        tag = cleanQuery.lowercase(),
                        countryCode = cleanCountry,
                        order = "clickcount",
                        reverse = true,
                        hideBroken = true,
                        limit = 60
                    )
                } else {
                    primaryResults
                }
            } else {
                api.getTopClickedStations(count = 50, hideBroken = true)
            }

            val remoteStations = remoteDtos.mapNotNull { dto ->
                val existing = stationDao.getById(dto.stationUuid)
                dto.toDomain(
                    isFavorite = favoriteIds.contains(dto.stationUuid),
                    lastPlayedAt = existing?.lastPlayedAt ?: 0L
                )
            }.distinctBy { it.streamUrl }

            if (remoteStations.isNotEmpty()) {
                stationDao.upsertStations(remoteStations.map { StationEntity.fromDomain(it) })
            }

            mergeWithCurated(remoteStations, query, cleanCountry, genreTag, favoriteIds)
        }.recoverCatching {
            mergeWithCurated(emptyList(), query, cleanCountry, genreTag, favoriteIds)
        }
    }

    suspend fun fetchCountries(): List<RadioCountry> = runCatching {
        mirrorResolver.resolveMirrors()
        api.getCountries()
            .mapNotNull { it.toDomain() }
            .take(40)
    }.getOrElse { DEFAULT_COUNTRIES }

    suspend fun fetchTags(): List<RadioTag> = runCatching {
        mirrorResolver.resolveMirrors()
        api.getTags(limit = 50)
            .mapNotNull { it.toDomain() }
    }.getOrElse { emptyList() }

    private fun mergeWithCurated(
        remote: List<RadioStation>,
        query: String,
        countryCode: String?,
        genreTag: String,
        favoriteIds: Set<String>
    ): List<RadioStation> {
        val curatedFiltered = CuratedStations.stations
            .map { it.copy(isFavorite = favoriteIds.contains(it.uuid)) }
            .filter { station ->
                val matchesQuery = query.isBlank() ||
                    station.name.contains(query, ignoreCase = true) ||
                    station.tags.contains(query, ignoreCase = true) ||
                    station.country.contains(query, ignoreCase = true)
                val matchesCountry = countryCode.isNullOrBlank() ||
                    (countryCode == "IN" && station.country.equals("India", ignoreCase = true)) ||
                    (countryCode == "US" && station.country.equals("United States", ignoreCase = true)) ||
                    (countryCode == "CH" && station.country.equals("Switzerland", ignoreCase = true))
                val matchesTag = genreTag.isBlank() ||
                    genreTag.equals("all", ignoreCase = true) ||
                    station.tags.contains(genreTag, ignoreCase = true)
                matchesQuery && matchesCountry && matchesTag
            }

        return (curatedFiltered + remote).distinctBy { it.uuid }
    }

    suspend fun toggleFavorite(station: RadioStation): Boolean {
        return favoriteDao.toggleFavorite(FavoriteStationEntity.fromDomain(station))
    }

    suspend fun markPlayed(station: RadioStation) {
        val now = System.currentTimeMillis()
        val existing = stationDao.getById(station.uuid)
        if (existing == null) {
            stationDao.upsertStation(StationEntity.fromDomain(station.copy(lastPlayedAt = now)))
        } else {
            stationDao.updateLastPlayed(station.uuid, now)
        }

        // Fire-and-forget Radio Browser click-counter ping per API guidelines
        if (!station.isCustom && !station.uuid.startsWith("curated-")) {
            backgroundScope.launch {
                runCatching { api.registerStationClick(station.uuid) }
            }
        }
    }

    suspend fun addCustomStation(name: String, streamUrl: String, tags: String): RadioStation {
        val cleanUrl = streamUrl.trim()
        val station = RadioStation(
            uuid = "custom-${UUID.randomUUID()}",
            name = name.trim(),
            streamUrl = cleanUrl,
            faviconUrl = "",
            country = "Custom",
            countryCode = "",
            language = "",
            tags = tags.ifBlank { "custom,radio" },
            codec = if (cleanUrl.contains(".m3u8", ignoreCase = true)) "HLS" else "STREAM",
            bitrate = 0,
            isHls = cleanUrl.contains(".m3u8", ignoreCase = true),
            isFavorite = true,
            isCustom = true
        )
        stationDao.upsertStation(StationEntity.fromDomain(station))
        favoriteDao.upsert(FavoriteStationEntity.fromDomain(station))
        return station
    }

    companion object {
        val DEFAULT_COUNTRIES = listOf(
            RadioCountry("India", "IN", 0),
            RadioCountry("United States", "US", 0),
            RadioCountry("United Kingdom", "GB", 0),
            RadioCountry("Germany", "DE", 0),
            RadioCountry("Switzerland", "CH", 0)
        )
    }
}
