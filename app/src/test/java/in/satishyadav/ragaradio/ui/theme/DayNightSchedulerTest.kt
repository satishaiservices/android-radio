package `in`.satishyadav.ragaradio.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class DayNightSchedulerTest {

    @Test
    fun isDaylight_returnsTrueBetween0600And1759() {
        assertTrue(DayNightScheduler.isDaylight(LocalTime.of(6, 0)))
        assertTrue(DayNightScheduler.isDaylight(LocalTime.of(12, 30)))
        assertTrue(DayNightScheduler.isDaylight(LocalTime.of(17, 59, 59)))
    }

    @Test
    fun isDaylight_returnsFalseBetween1800And0559() {
        assertFalse(DayNightScheduler.isDaylight(LocalTime.of(18, 0)))
        assertFalse(DayNightScheduler.isDaylight(LocalTime.of(23, 59)))
        assertFalse(DayNightScheduler.isDaylight(LocalTime.of(0, 0)))
        assertFalse(DayNightScheduler.isDaylight(LocalTime.of(5, 59, 59)))
    }

    @Test
    fun millisUntilNextBoundary_computesExactDurations() {
        val beforeMorning = LocalDateTime.of(2026, 12, 6, 5, 30)
        assertEquals(30L * 60_000L, DayNightScheduler.millisUntilNextBoundary(beforeMorning))

        val afternoon = LocalDateTime.of(2026, 12, 6, 17, 45)
        assertEquals(15L * 60_000L, DayNightScheduler.millisUntilNextBoundary(afternoon))

        val lateNight = LocalDateTime.of(2026, 12, 6, 23, 0)
        assertEquals(7L * 3_600_000L, DayNightScheduler.millisUntilNextBoundary(lateNight))
    }
}
