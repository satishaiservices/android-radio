package `in`.satishyadav.ragaradio.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Curated color tokens for either the Daylight or Night variant of a [ThemeFamily].
 */
data class ThemePaletteTokens(
    val variantName: String,
    val background: Color,
    val surface: Color,
    val primary: Color,
    val onSurface: Color,
    val onPrimary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val outline: Color
)

/**
 * 5 curated Material 3 theme families, each pairing a Daylight theme (06:00 - 17:59)
 * and a Night theme (18:00 - 05:59).
 */
enum class ThemeFamily(
    val displayName: String,
    val daylight: ThemePaletteTokens,
    val night: ThemePaletteTokens
) {
    COFFEE(
        displayName = "Coffee",
        daylight = ThemePaletteTokens(
            variantName = "Latte",
            background = Color(0xFFFAF4EE),
            surface = Color(0xFFEFE4D8),
            primary = Color(0xFF5C341E),
            onSurface = Color(0xFF23150D),
            onPrimary = Color(0xFFFFF8F3),
            secondaryContainer = Color(0xFFE4D1BE),
            onSecondaryContainer = Color(0xFF3A2112),
            surfaceVariant = Color(0xFFE6D8C8),
            onSurfaceVariant = Color(0xFF5A4334),
            outline = Color(0xFFB59E8A)
        ),
        night = ThemePaletteTokens(
            variantName = "Espresso",
            background = Color(0xFF18110D),
            surface = Color(0xFF261B14),
            primary = Color(0xFFDFB48C),
            onSurface = Color(0xFFF4ECE4),
            onPrimary = Color(0xFF2D190A),
            secondaryContainer = Color(0xFF3E2B1E),
            onSecondaryContainer = Color(0xFFF4DFCA),
            surfaceVariant = Color(0xFF33251C),
            onSurfaceVariant = Color(0xFFCBB6A4),
            outline = Color(0xFF6B5241)
        )
    ),
    AQUATIC_BLUE(
        displayName = "Aquatic Blue",
        daylight = ThemePaletteTokens(
            variantName = "Mist",
            background = Color(0xFFF2F5F8),
            surface = Color(0xFFE1E8EF),
            primary = Color(0xFF0277BD),
            onSurface = Color(0xFF102027),
            onPrimary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFCCE3F5),
            onSecondaryContainer = Color(0xFF093652),
            surfaceVariant = Color(0xFFD5E0EA),
            onSurfaceVariant = Color(0xFF425866),
            outline = Color(0xFF93A8B8)
        ),
        night = ThemePaletteTokens(
            variantName = "Abyss",
            background = Color(0xFF0E151B),
            surface = Color(0xFF18242E),
            primary = Color(0xFF4FC3F7),
            onSurface = Color(0xFFE8F1F5),
            onPrimary = Color(0xFF052433),
            secondaryContainer = Color(0xFF1F384A),
            onSecondaryContainer = Color(0xFFC9ECFD),
            surfaceVariant = Color(0xFF21313D),
            onSurfaceVariant = Color(0xFFA2BAC9),
            outline = Color(0xFF476275)
        )
    ),
    LAVENDER(
        displayName = "Lavender",
        daylight = ThemePaletteTokens(
            variantName = "Lilac",
            background = Color(0xFFF6F3FA),
            surface = Color(0xFFEAE2F5),
            primary = Color(0xFF6A1B9A),
            onSurface = Color(0xFF1E102B),
            onPrimary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFDFC8F2),
            onSecondaryContainer = Color(0xFF3D0C5C),
            surfaceVariant = Color(0xFFE0D4EE),
            onSurfaceVariant = Color(0xFF56426B),
            outline = Color(0xFFA690BF)
        ),
        night = ThemePaletteTokens(
            variantName = "Velvet",
            background = Color(0xFF16121E),
            surface = Color(0xFF231C30),
            primary = Color(0xFFCE93D8),
            onSurface = Color(0xFFF2ECF8),
            onPrimary = Color(0xFF2E0D38),
            secondaryContainer = Color(0xFF3A294D),
            onSecondaryContainer = Color(0xFFEED5F5),
            surfaceVariant = Color(0xFF2E2440),
            onSurfaceVariant = Color(0xFFBBA8CF),
            outline = Color(0xFF5E4B73)
        )
    ),
    EMERALD_SAGE(
        displayName = "Emerald Sage",
        daylight = ThemePaletteTokens(
            variantName = "Mint",
            background = Color(0xFFF1F6F3),
            surface = Color(0xFFE0ECE5),
            primary = Color(0xFF1B5E20),
            onSurface = Color(0xFF0E2412),
            onPrimary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFC5E3CB),
            onSecondaryContainer = Color(0xFF0E3B14),
            surfaceVariant = Color(0xFFD2E2D8),
            onSurfaceVariant = Color(0xFF3F5B46),
            outline = Color(0xFF8CA894)
        ),
        night = ThemePaletteTokens(
            variantName = "Forest",
            background = Color(0xFF0F1713),
            surface = Color(0xFF192720),
            primary = Color(0xFF81C784),
            onSurface = Color(0xFFE6F2EA),
            onPrimary = Color(0xFF0A290D),
            secondaryContainer = Color(0xFF243D2D),
            onSecondaryContainer = Color(0xFFCDEFD0),
            surfaceVariant = Color(0xFF22342A),
            onSurfaceVariant = Color(0xFFA3C0AC),
            outline = Color(0xFF4A6955)
        )
    ),
    CRIMSON_SLATE(
        displayName = "Crimson Slate",
        daylight = ThemePaletteTokens(
            variantName = "Alabaster",
            background = Color(0xFFF7F3F3),
            surface = Color(0xFFECE2E3),
            primary = Color(0xFF9A1B2E),
            onSurface = Color(0xFF261013),
            onPrimary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF1CDD2),
            onSecondaryContainer = Color(0xFF4F0B16),
            surfaceVariant = Color(0xFFE2D3D5),
            onSurfaceVariant = Color(0xFF624649),
            outline = Color(0xFFB29396)
        ),
        night = ThemePaletteTokens(
            variantName = "Obsidian",
            background = Color(0xFF171112),
            surface = Color(0xFF261C1D),
            primary = Color(0xFFEF9A9A),
            onSurface = Color(0xFFF5EBEB),
            onPrimary = Color(0xFF3B0B11),
            secondaryContainer = Color(0xFF45282B),
            onSecondaryContainer = Color(0xFFFCE0E0),
            surfaceVariant = Color(0xFF332426),
            onSurfaceVariant = Color(0xFFCBB0B3),
            outline = Color(0xFF6B4C50)
        )
    );

    fun colorScheme(isDaylight: Boolean): ColorScheme {
        val tokens = if (isDaylight) daylight else night
        return if (isDaylight) {
            lightColorScheme(
                primary = tokens.primary,
                onPrimary = tokens.onPrimary,
                primaryContainer = tokens.secondaryContainer,
                onPrimaryContainer = tokens.onSecondaryContainer,
                secondary = tokens.primary,
                onSecondary = tokens.onPrimary,
                secondaryContainer = tokens.secondaryContainer,
                onSecondaryContainer = tokens.onSecondaryContainer,
                background = tokens.background,
                onBackground = tokens.onSurface,
                surface = tokens.surface,
                onSurface = tokens.onSurface,
                surfaceContainer = tokens.surface,
                surfaceContainerLow = tokens.background,
                surfaceContainerHigh = tokens.surfaceVariant,
                surfaceVariant = tokens.surfaceVariant,
                onSurfaceVariant = tokens.onSurfaceVariant,
                outline = tokens.outline
            )
        } else {
            darkColorScheme(
                primary = tokens.primary,
                onPrimary = tokens.onPrimary,
                primaryContainer = tokens.secondaryContainer,
                onPrimaryContainer = tokens.onSecondaryContainer,
                secondary = tokens.primary,
                onSecondary = tokens.onPrimary,
                secondaryContainer = tokens.secondaryContainer,
                onSecondaryContainer = tokens.onSecondaryContainer,
                background = tokens.background,
                onBackground = tokens.onSurface,
                surface = tokens.surface,
                onSurface = tokens.onSurface,
                surfaceContainer = tokens.surface,
                surfaceContainerLow = tokens.background,
                surfaceContainerHigh = tokens.surfaceVariant,
                surfaceVariant = tokens.surfaceVariant,
                onSurfaceVariant = tokens.onSurfaceVariant,
                outline = tokens.outline
            )
        }
    }

    fun activeVariantName(isDaylight: Boolean): String =
        if (isDaylight) daylight.variantName else night.variantName

    companion object {
        val DEFAULT: ThemeFamily = COFFEE

        fun fromStorageName(raw: String?): ThemeFamily =
            entries.firstOrNull { it.name == raw } ?: DEFAULT
    }
}
