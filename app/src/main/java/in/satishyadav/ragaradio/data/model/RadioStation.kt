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
                append(" • $bitrate kbps")
            }
            if (isHls) {
                append(" • HLS")
            }
        }
}

fun countryFlagEmoji(countryCode: String): String {
    val clean = countryCode.trim().uppercase()
    if (clean.length != 2 || !clean.all { it in 'A'..'Z' }) return "🌐"
    val first = Character.toChars(0x1F1E6 + (clean[0] - 'A'))
    val second = Character.toChars(0x1F1E6 + (clean[1] - 'A'))
    return String(first) + String(second)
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
