package `in`.satishyadav.ragaradio.data.model

data class RadioStation(
    val uuid: String,
    val name: String,
    val streamUrl: String,
    val primaryUrl: String = streamUrl,
    val faviconUrl: String,
    val country: String,
    val countryCode: String = "",
    val language: String,
    val tags: String,
    val codec: String,
    val bitrate: Int,
    val votes: Int = 0,
    val clickCount: Int = 0,
    val isHls: Boolean = false,
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
    val lastPlayedAt: Long = 0L
) {
    val primaryGenre: String
        get() = tags.split(",")
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() }
            ?.replaceFirstChar { it.uppercase() }
            ?: "Internet Radio"

    val formatBadge: String
        get() = buildString {
            append(if (codec.isNotBlank()) codec.uppercase() else "STREAM")
            if (bitrate > 0) {
                append(" • ${bitrate}k")
            }
            if (isHls) {
                append(" • HLS")
            }
        }
}

data class RadioCountry(
    val name: String,
    val countryCode: String,
    val stationCount: Int
)

data class RadioTag(
    val name: String,
    val stationCount: Int
)
