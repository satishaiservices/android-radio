package `in`.satishyadav.ragaradio.data.remote

import `in`.satishyadav.ragaradio.data.model.RadioStation
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RadioStationDto(
    @SerialName("stationuuid") val stationUuid: String,
    val name: String = "",
    val url: String = "",
    @SerialName("url_resolved") val urlResolved: String = "",
    val favicon: String = "",
    val country: String = "",
    val language: String = "",
    val tags: String = "",
    val codec: String = "",
    val bitrate: Int = 0,
    val hls: Int = 0,
    @SerialName("clickcount") val clickCount: Int = 0
) {
    fun toDomain(isFavorite: Boolean = false, lastPlayedAt: Long = 0L): RadioStation? {
        val resolved = urlResolved.ifBlank { url }.trim()
        val cleanName = name.trim()
        if (stationUuid.isBlank() || cleanName.isBlank() || resolved.isBlank()) {
            return null
        }
        return RadioStation(
            uuid = stationUuid,
            name = cleanName,
            streamUrl = resolved,
            faviconUrl = favicon.trim(),
            country = country.trim(),
            language = language.trim(),
            tags = tags.trim(),
            codec = codec.trim(),
            bitrate = bitrate,
            isHls = hls == 1 || resolved.contains(".m3u8", ignoreCase = true),
            isFavorite = isFavorite,
            isCustom = false,
            lastPlayedAt = lastPlayedAt
        )
    }
}
