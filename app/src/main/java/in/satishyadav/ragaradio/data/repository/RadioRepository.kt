package `in`.satishyadav.ragaradio.data.repository

import `in`.satishyadav.ragaradio.data.CuratedStations
import `in`.satishyadav.ragaradio.data.local.StationDao
import `in`.satishyadav.ragaradio.data.local.StationEntity
import `in`.satishyadav.ragaradio.data.model.RadioStation
import `in`.satishyadav.ragaradio.data.remote.RadioBrowserApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class RadioRepository(
    private val stationDao: StationDao,
    private val api: RadioBrowserApi
) {
    fun observeFavorites(): Flow<List<RadioStation>> =
        stationDao.observeFavorites().map { entities -> entities.map { it.toDomain() } }

    fun observeRecentlyPlayed(): Flow<List<RadioStation>> =
        stationDao.observeRecentlyPlayed().map { entities -> entities.map { it.toDomain() } }

    suspend fun ensureSeeded() {
        val existingFavorites = stationDao.getFavoriteIds().toSet()
        val seeded = CuratedStations.stations.map { station ->
            val existing = stationDao.getById(station.uuid)
            StationEntity.fromDomain(
                station.copy(
                    isFavorite = existing?.isFavorite ?: existingFavorites.contains(station.uuid),
                    lastPlayedAt = existing?.lastPlayedAt ?: 0L
                )
            )
        }
        stationDao.upsertStations(seeded)
    }

    /**
     * Fetches stations from Radio Browser API and merges local favorite/recency flags.
     * Falls back seamlessly to curated + cached stations when offline.
     */
    suspend fun discoverStations(
        query: String = "",
        genreTag: String = "indian"
    ): Result<List<RadioStation>> {
        val favoriteIds = stationDao.getFavoriteIds().toSet()
        val cleanQuery = query.trim().takeIf { it.isNotEmpty() }
        val cleanTag = genreTag.trim().lowercase().takeIf { it.isNotEmpty() && it != "all" }

        return runCatching {
            val remoteDtos = if (cleanQuery != null || cleanTag != null) {
                api.searchStations(
                    name = cleanQuery,
                    tag = cleanTag,
                    limit = 50
                )
            } else {
                api.getTopClickedStations(limit = 50)
            }

            val remoteStations = remoteDtos.mapNotNull { dto ->
                val existing = stationDao.getById(dto.stationUuid)
                dto.toDomain(
                    isFavorite = existing?.isFavorite ?: favoriteIds.contains(dto.stationUuid),
                    lastPlayedAt = existing?.lastPlayedAt ?: 0L
                )
            }.distinctBy { it.streamUrl }

            if (remoteStations.isNotEmpty()) {
                stationDao.upsertStations(remoteStations.map { StationEntity.fromDomain(it) })
            }

            mergeWithCurated(remoteStations, query, genreTag, favoriteIds)
        }.recoverCatching {
            // Offline or API error fallback: filter curated stations
            mergeWithCurated(emptyList(), query, genreTag, favoriteIds)
        }
    }

    private fun mergeWithCurated(
        remote: List<RadioStation>,
        query: String,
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
                val matchesTag = genreTag.isBlank() ||
                    genreTag.equals("all", ignoreCase = true) ||
                    station.tags.contains(genreTag, ignoreCase = true)
                matchesQuery && matchesTag
            }

        return (curatedFiltered + remote).distinctBy { it.uuid }
    }

    suspend fun toggleFavorite(station: RadioStation): Boolean {
        val existing = stationDao.getById(station.uuid)
        val nextFavorite = !(existing?.isFavorite ?: station.isFavorite)
        if (existing == null) {
            stationDao.upsertStation(StationEntity.fromDomain(station.copy(isFavorite = nextFavorite)))
        } else {
            stationDao.updateFavorite(station.uuid, nextFavorite)
        }
        return nextFavorite
    }

    suspend fun markPlayed(station: RadioStation) {
        val now = System.currentTimeMillis()
        val existing = stationDao.getById(station.uuid)
        if (existing == null) {
            stationDao.upsertStation(StationEntity.fromDomain(station.copy(lastPlayedAt = now)))
        } else {
            stationDao.updateLastPlayed(station.uuid, now)
        }
        runCatching {
            if (!station.isCustom && !station.uuid.startsWith("curated-")) {
                api.registerStationClick(station.uuid)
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
            language = "",
            tags = tags.ifBlank { "custom,radio" },
            codec = if (cleanUrl.contains(".m3u8", ignoreCase = true)) "HLS" else "STREAM",
            bitrate = 0,
            isHls = cleanUrl.contains(".m3u8", ignoreCase = true),
            isFavorite = true,
            isCustom = true
        )
        stationDao.upsertStation(StationEntity.fromDomain(station))
        return station
    }
}
