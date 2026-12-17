package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ActivityHistoryTest {
    private val utc = ZoneOffset.UTC
    private fun at(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atStartOfDay(utc).toEpochSecond()

    private fun act(
        id: Long, status: String, progress: String? = null, at: Long = at(2026, 5, 1),
        media: Int = 1, kind: MediaKind = MediaKind.ANIME, total: Int? = 12,
    ) = ListActivityRecord(id, media, kind, status, progress, at, total)

    // ---- status ----

    @Test fun statusKinds() {
        assertEquals(ActivityKind.PROGRESS, ActivityHistory.kindOf("watched episode"))
        assertEquals(ActivityKind.PROGRESS, ActivityHistory.kindOf("read chapter"))
        assertEquals(ActivityKind.REPEAT_PROGRESS, ActivityHistory.kindOf("rewatched episode"))
        assertEquals(ActivityKind.REPEAT_PROGRESS, ActivityHistory.kindOf("reread chapter"))
        assertEquals(ActivityKind.COMPLETED, ActivityHistory.kindOf("completed"))
        assertEquals(ActivityKind.REPEAT_COMPLETED, ActivityHistory.kindOf("rewatched"))
        assertEquals(ActivityKind.REPEAT_COMPLETED, ActivityHistory.kindOf("reread"))
        assertEquals(ActivityKind.PLANNING, ActivityHistory.kindOf("plans to watch"))
        assertEquals(ActivityKind.PLANNING, ActivityHistory.kindOf("plans to read"))
        assertEquals(ActivityKind.PAUSED, ActivityHistory.kindOf("paused watching"))
        assertEquals(ActivityKind.DROPPED, ActivityHistory.kindOf("dropped"))
        assertEquals(ActivityKind.OTHER, ActivityHistory.kindOf("something new"))
        assertEquals(ActivityKind.PROGRESS, ActivityHistory.kindOf("  Watched Episode "))
    }

    // ---- progresso ----

    @Test fun singleValue() = assertEquals(10..10, ActivityHistory.parseRange("10"))
    @Test fun range() = assertEquals(5..7, ActivityHistory.parseRange("5 - 7"))
    @Test fun rangeWithoutSpaces() = assertEquals(5..7, ActivityHistory.parseRange("5-7"))
    @Test fun reversedRangeIsNormalized() = assertEquals(5..7, ActivityHistory.parseRange("7 - 5"))
    @Test fun malformedIsNull() {
        assertNull(ActivityHistory.parseRange(null))
        assertNull(ActivityHistory.parseRange(""))
        assertNull(ActivityHistory.parseRange("abc"))
        assertNull(ActivityHistory.parseRange("0"))
        assertNull(ActivityHistory.parseRange("1 - 2 - 3"))
        assertNull(ActivityHistory.parseRange("-3"))
    }

    // ---- consumo ----

    @Test fun progressActivitiesCountTheirRange() {
        val c = ActivityHistory.consumption(listOf(act(1, "watched episode", "1 - 3"), act(2, "watched episode", "4")))
        assertEquals(4, c.sumOf { it.count })
        assertTrue(c.all { it.source == UnitSource.ACTIVITY })
    }

    @Test fun completionAfterKnownProgressAddsTheRemainingEpisodes() {
        val c = ActivityHistory.consumption(listOf(
            act(1, "watched episode", "10", at = at(2026, 5, 1)),
            act(2, "completed", at = at(2026, 5, 2)),
        ))
        val gap = c.single { it.source == UnitSource.COMPLETION }
        assertEquals(11..12, gap.range)
        assertEquals(at(2026, 5, 2), gap.at)
    }

    @Test fun completionWithoutEarlierProgressIsNotCounted() {
        val h = ActivityHistory.consumption(listOf(act(1, "completed")))
        assertTrue(h.isEmpty())
    }

    @Test fun completionWithUnknownTotalAddsNothing() {
        val c = ActivityHistory.consumption(listOf(
            act(1, "watched episode", "10", total = null),
            act(2, "completed", total = null, at = at(2026, 5, 2)),
        ))
        assertEquals(1, c.sumOf { it.count })
    }

    @Test fun completionRightAfterLastEpisodeAddsNothing() {
        val c = ActivityHistory.consumption(listOf(
            act(1, "watched episode", "11 - 12"),
            act(2, "completed", at = at(2026, 5, 2)),
        ))
        assertEquals(2, c.sumOf { it.count })
    }

    @Test fun rewatchProgressIsKeptApartFromFirstWatch() {
        val c = ActivityHistory.consumption(listOf(
            act(1, "watched episode", "12"),
            act(2, "rewatched episode", "1 - 4", at = at(2026, 6, 1)),
        ))
        assertEquals(1, c.filter { !it.repeat }.sumOf { it.count })
        assertEquals(4, c.filter { it.repeat }.sumOf { it.count })
    }

    @Test fun duplicatedActivitiesAreCountedOnce() {
        val a = act(1, "watched episode", "1 - 3")
        assertEquals(3, ActivityHistory.consumption(listOf(a, a)).sumOf { it.count })
    }

    @Test fun orderOfInputDoesNotMatter() {
        val list = listOf(act(2, "completed", at = at(2026, 5, 2)), act(1, "watched episode", "10", at = at(2026, 5, 1)))
        assertEquals(3, ActivityHistory.consumption(list).sumOf { it.count })
    }

    @Test fun mangaCountsChapters() {
        val c = ActivityHistory.consumption(listOf(act(1, "read chapter", "20 - 29", kind = MediaKind.MANGA, total = null)))
        assertEquals(10, c.single().count)
        assertEquals(MediaKind.MANGA, c.single().kind)
    }

    // ---- ano ----

    @Test fun yearFilterUsesTheGivenZone() {
        val zone = java.time.ZoneId.of("America/Sao_Paulo")
        // 31/12/2025 23h em São Paulo = 01/01/2026 02h UTC: ainda é 2025 para quem está no Brasil.
        val lateNewYearsEve = LocalDate.of(2026, 1, 1).atTime(2, 0).toEpochSecond(utc)
        val list = listOf(act(1, "watched episode", "1", at = lateNewYearsEve))
        assertTrue(ActivityHistory.inYear(list, 2026, zone).isEmpty())
        assertEquals(1, ActivityHistory.inYear(list, 2025, zone).size)
    }

    // ---- cobertura ----

    @Test fun coverageIsCompleteOnlyWhenFetchReachedBeforeTheYear() {
        val zone = utc
        assertTrue(ActivityHistory.coverage(2026, zone, oldestFetchedAt = at(2025, 12, 30), reachedEnd = false).complete)
        assertTrue(ActivityHistory.coverage(2026, zone, oldestFetchedAt = at(2026, 3, 1), reachedEnd = true).complete)
        assertFalse(ActivityHistory.coverage(2026, zone, oldestFetchedAt = at(2026, 3, 1), reachedEnd = false).complete)
        assertFalse(ActivityHistory.coverage(2026, zone, oldestFetchedAt = null, reachedEnd = false).complete)
    }

    @Test fun completionsWithoutProgressAreReported() {
        val list = listOf(act(1, "completed", media = 1), act(2, "watched episode", "3", media = 2), act(3, "completed", media = 2, at = at(2026, 5, 2)))
        assertEquals(setOf(1), ActivityHistory.completionsWithoutProgress(list))
    }
}
