package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class HeatmapTest {
    private val utc = ZoneOffset.UTC
    private fun at(d: LocalDate, h: Int = 12) = d.atStartOfDay(utc).toEpochSecond() + h * 3600L
    private fun u(d: LocalDate, range: IntRange, kind: MediaKind = MediaKind.ANIME) =
        ConsumedUnits(1, kind, range, at(d), repeat = false, source = UnitSource.ACTIVITY)

    @Test fun countsEpisodesPerDayAndIgnoresManga() {
        val d = LocalDate.of(2026, 12, 10)
        val m = Heatmap.episodesPerDay(listOf(u(d, 1..3), u(d, 4..4), u(d, 1..20, MediaKind.MANGA), u(d.plusDays(1), 5..5)), utc)
        assertEquals(mapOf(d to 4, d.plusDays(1) to 1), m)
    }

    @Test fun weeksEndOnTodayAndStartOnSunday() {
        val today = LocalDate.of(2026, 12, 17) // quinta
        val w = Heatmap.weeks(today)
        assertEquals(53, w.size)
        assertEquals(java.time.DayOfWeek.SUNDAY, w.first().first()!!.dayOfWeek)
        assertEquals(today, w.last()[4])
        assertNull(w.last()[5])
        assertEquals(LocalDate.of(2025, 12, 14), Heatmap.firstDayShown(today))
    }

    @Test fun levels() {
        assertEquals(0, Heatmap.level(0, 10))
        assertEquals(1, Heatmap.level(1, 10))
        assertEquals(4, Heatmap.level(10, 10))
        assertEquals(2, Heatmap.level(4, 10))
        assertEquals(0, Heatmap.level(3, 0))
    }
}
