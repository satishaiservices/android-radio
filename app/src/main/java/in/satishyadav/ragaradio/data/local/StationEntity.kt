package `in`.satishyadav.ragaradio.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import `in`.satishyadav.ragaradio.data.model.RadioStation

@Entity(tableName = "stations")
data class StationEntity(
    @PrimaryKey val stationUuid: String,
    val name: String,
    val streamUrl: String,
    val faviconUrl: String,
    val country: String,
    val language: String,
    val tags: String,
    val codec: String,
    val bitrate: Int,
    val isHls: Boolean,
    val isFavorite: Boolean,
    val isCustom: Boolean,
    val lastPlayedAt: Long
) {
    fun toDomain(): RadioStation = RadioStation(
        uuid = stationUuid,
        name = name,
        streamUrl = streamUrl,
        faviconUrl = faviconUrl,
        country = country,
        language = language,
        tags = tags,
        codec = codec,
        bitrate = bitrate,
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
            faviconUrl = station.faviconUrl,
            country = station.country,
            language = station.language,
            tags = station.tags,
            codec = station.codec,
            bitrate = station.bitrate,
            isHls = station.isHls,
            isFavorite = station.isFavorite,
            isCustom = station.isCustom,
            lastPlayedAt = station.lastPlayedAt
        )
    }
}
