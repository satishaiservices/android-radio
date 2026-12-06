package `in`.satishyadav.ragaradio.data.remote

import `in`.satishyadav.ragaradio.data.model.RadioCountry
import `in`.satishyadav.ragaradio.data.model.RadioStation
import `in`.satishyadav.ragaradio.data.model.RadioTag
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RadioStationDto(
    @SerialName("stationuuid") val stationUuid: String,
    val name: String = "",
    val url: String = "",
    @SerialName("url_resolved") val urlResolved: String = "",
    val favicon: String = "",
    val tags: String = "",
    val country: String = "",
    @SerialName("countrycode") val countryCode: String = "",
    val language: String = "",
    val codec: String = "",
    val bitrate: Int = 0,
    val votes: Int = 0,
    @SerialName("clickcount") val clickCount: Int = 0,
    val hls: Int = 0
) {
    fun toDomain(isFavorite: Boolean = false, lastPlayedAt: Long = 0L): RadioStation? {
        val primary = url.trim()
        val resolved = urlResolved.ifBlank { primary }.trim()
        val cleanName = name.trim()
        if (stationUuid.isBlank() || cleanName.isBlank() || resolved.isBlank()) {
            return null
        }
        return RadioStation(
            uuid = stationUuid,
            name = cleanName,
            streamUrl = resolved,
            primaryUrl = primary.ifBlank { resolved },
            faviconUrl = favicon.trim(),
            country = country.trim(),
            countryCode = countryCode.trim().uppercase(),
            language = language.trim(),
            tags = tags.trim(),
            codec = codec.trim(),
            bitrate = bitrate,
            votes = votes,
            clickCount = clickCount,
            isHls = hls == 1 || resolved.contains(".m3u8", ignoreCase = true),
            isFavorite = isFavorite,
            isCustom = false,
            lastPlayedAt = lastPlayedAt
        )
    }
}

@Serializable
data class CountryDto(
    val name: String = "",
    @SerialName("iso_3166_1") val iso31661: String = "",
    @SerialName("stationcount") val stationCount: Int = 0
) {
    fun toDomain(): RadioCountry? {
        val code = iso31661.trim().uppercase()
        val cleanName = name.trim()
        if (code.isBlank() || cleanName.isBlank()) return null
        return RadioCountry(
            name = cleanName,
            countryCode = code,
            stationCount = stationCount
        )
    }
}

@Serializable
data class TagDto(
    val name: String = "",
    @SerialName("stationcount") val stationCount: Int = 0
) {
    fun toDomain(): RadioTag? {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return null
        return RadioTag(
            name = cleanName,
            stationCount = stationCount
        )
    }
}
