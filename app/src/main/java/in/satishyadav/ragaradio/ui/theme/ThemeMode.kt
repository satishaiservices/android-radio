package `in`.satishyadav.ragaradio.ui.theme

/**
 * Controls how Daylight vs Night theme variants are chosen.
 */
enum class ThemeMode(val label: String) {
    /** Automatically switches at 06:00 AM (Daylight) and 06:00 PM / 18:00 (Night). */
    AUTO("Auto (06:00 / 18:00)"),
    /** Pinned to the Daylight variant of the selected family. */
    DAY("Daylight"),
    /** Pinned to the Night variant of the selected family. */
    NIGHT("Night");

    companion object {
        fun fromStorageName(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: AUTO
    }
}
