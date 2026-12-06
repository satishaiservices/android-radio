package `in`.satishyadav.ragaradio.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class ThemeEngineTest {

    @Test
    fun defaultThemeFamily_isCoffee() {
        assertEquals(ThemeFamily.COFFEE, ThemeFamily.DEFAULT)
        assertEquals(5, ThemeFamily.entries.size)
    }

    @Test
    fun schedulerBoundaries_switchAllFiveFamiliesAt0559_0600_1759_1800() {
        val boundary0559 = DayNightScheduler.isDaylight(LocalTime.of(5, 59))
        val boundary0600 = DayNightScheduler.isDaylight(LocalTime.of(6, 0))
        val boundary1759 = DayNightScheduler.isDaylight(LocalTime.of(17, 59))
        val boundary1800 = DayNightScheduler.isDaylight(LocalTime.of(18, 0))

        ThemeFamily.entries.forEach { family ->
            assertEquals(family.night.background, family.colorScheme(boundary0559).background)
            assertEquals(family.daylight.background, family.colorScheme(boundary0600).background)
            assertEquals(family.daylight.primary, family.colorScheme(boundary1759).primary)
            assertEquals(family.night.primary, family.colorScheme(boundary1800).primary)
        }
    }

    @Test
    fun allFiveFamilies_matchSpecifiedDayAndNightPaletteHexValues() {
        assertTokens(
            ThemeFamily.COFFEE.daylight,
            bg = 0xFFFAF4EE, surface = 0xFFEFE4D8, primary = 0xFF5C341E, onSurface = 0xFF23150D
        )
        assertTokens(
            ThemeFamily.COFFEE.night,
            bg = 0xFF18110D, surface = 0xFF261B14, primary = 0xFFDFB48C, onSurface = 0xFFF4ECE4
        )

        assertTokens(
            ThemeFamily.AQUATIC_BLUE.daylight,
            bg = 0xFFF2F5F8, surface = 0xFFE1E8EF, primary = 0xFF0277BD, onSurface = 0xFF102027
        )
        assertTokens(
            ThemeFamily.AQUATIC_BLUE.night,
            bg = 0xFF0E151B, surface = 0xFF18242E, primary = 0xFF4FC3F7, onSurface = 0xFFE8F1F5
        )

        assertTokens(
            ThemeFamily.LAVENDER.daylight,
            bg = 0xFFF6F3FA, surface = 0xFFEAE2F5, primary = 0xFF6A1B9A, onSurface = 0xFF1E102B
        )
        assertTokens(
            ThemeFamily.LAVENDER.night,
            bg = 0xFF16121E, surface = 0xFF231C30, primary = 0xFFCE93D8, onSurface = 0xFFF2ECF8
        )

        assertTokens(
            ThemeFamily.EMERALD_SAGE.daylight,
            bg = 0xFFF1F6F3, surface = 0xFFE0ECE5, primary = 0xFF1B5E20, onSurface = 0xFF0E2412
        )
        assertTokens(
            ThemeFamily.EMERALD_SAGE.night,
            bg = 0xFF0F1713, surface = 0xFF192720, primary = 0xFF81C784, onSurface = 0xFFE6F2EA
        )

        assertTokens(
            ThemeFamily.CRIMSON_SLATE.daylight,
            bg = 0xFFF7F3F3, surface = 0xFFECE2E3, primary = 0xFF9A1B2E, onSurface = 0xFF261013
        )
        assertTokens(
            ThemeFamily.CRIMSON_SLATE.night,
            bg = 0xFF171112, surface = 0xFF261C1D, primary = 0xFFEF9A9A, onSurface = 0xFFF5EBEB
        )
    }

    private fun assertTokens(
        tokens: ThemePaletteTokens,
        bg: Long,
        surface: Long,
        primary: Long,
        onSurface: Long
    ) {
        assertEquals(Color(bg), tokens.background)
        assertEquals(Color(surface), tokens.surface)
        assertEquals(Color(primary), tokens.primary)
        assertEquals(Color(onSurface), tokens.onSurface)
    }
}
