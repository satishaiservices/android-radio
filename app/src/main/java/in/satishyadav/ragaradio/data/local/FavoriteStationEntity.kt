package `in`.satishyadav.ragaradio.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import `in`.satishyadav.ragaradio.data.model.RadioStation

@Entity(
    tableName = "favorite_stations",
    indices = [
        Index(value = ["stationuuid"], unique = true),
        Index(value = ["addedAt"])
    ]
)
data class FavoriteStationEntity(
    @PrimaryKey
    @ColumnInfo(name = "stationuuid")
    val stationUuid: String,
    val name: String,
    val streamUrl: String,
    val primaryUrl: String = streamUrl,
    val faviconUrl: String,
    val tags: String,
    val country: String,
    val countryCode: String,
    val language: String,
    val codec: String,
    val bitrate: Int,
    val votes: Int,
    val clickCount: Int,
    val isHls: Boolean,
    val isCustom: Boolean,
    @ColumnInfo(name = "addedAt")
    val addedAt: Long
) {
    fun toDomain(lastPlayedAt: Long = 0L): RadioStation = RadioStation(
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
        isFavorite = true,
        isCustom = isCustom,
        lastPlayedAt = lastPlayedAt
    )

    companion object {
        fun fromDomain(station: RadioStation, addedAt: Long = System.currentTimeMillis()): FavoriteStationEntity =
            FavoriteStationEntity(
                stationUuid = station.uuid,
                name = station.name,
                streamUrl = station.streamUrl,
                primaryUrl = station.primaryUrl,
                faviconUrl = station.faviconUrl,
                tags = station.tags,
                country = station.country,
                countryCode = station.countryCode,
                language = station.language,
                codec = station.codec,
                bitrate = station.bitrate,
                votes = station.votes,
                clickCount = station.clickCount,
                isHls = station.isHls,
                isCustom = station.isCustom,
                addedAt = addedAt
            )
    }
}
