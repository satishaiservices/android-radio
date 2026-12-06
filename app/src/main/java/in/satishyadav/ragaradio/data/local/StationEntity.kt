package `in`.satishyadav.ragaradio.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import `in`.satishyadav.ragaradio.data.model.RadioStation

@Entity(
    tableName = "stations",
    indices = [Index(value = ["lastPlayedAt"])]
)
data class StationEntity(
    @PrimaryKey val stationUuid: String,
    val name: String,
    val streamUrl: String,
    val primaryUrl: String = streamUrl,
    val faviconUrl: String,
    val country: String,
    val countryCode: String,
    val language: String,
    val tags: String,
    val codec: String,
    val bitrate: Int,
    val votes: Int,
    val clickCount: Int,
    val isHls: Boolean,
    val isCustom: Boolean,
    val lastPlayedAt: Long
) {
    fun toDomain(isFavorite: Boolean = false): RadioStation = RadioStation(
        uuid = stationUuid,
        name = name,
        streamUrl = streamUrl,
        primaryUrl = primaryUrl,
        faviconUrl = faviconUrl,
        country = country,
        countryCode = countryCode,
        language = language,
        tags = tags,
        codec = codec,
        bitrate = bitrate,
        votes = votes,
        clickCount = clickCount,
        isHls = isHls,
        isFavorite = isFavorite,
        isCustom = isCustom,
        lastPlayedAt = lastPlayedAt
    )

    companion object {
        fun fromDomain(station: RadioStation): StationEntity = StationEntity(
            stationUuid = station.uuid,
            name = station.name,
            streamUrl = station.streamUrl,
            primaryUrl = station.primaryUrl,
            faviconUrl = station.faviconUrl,
            country = station.country,
            countryCode = station.countryCode,
            language = station.language,
            tags = station.tags,
            codec = station.codec,
            bitrate = station.bitrate,
            votes = station.votes,
            clickCount = station.clickCount,
            isHls = station.isHls,
            isCustom = station.isCustom,
            lastPlayedAt = station.lastPlayedAt
        )
    }
}
