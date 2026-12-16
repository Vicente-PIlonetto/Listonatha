package dev.viko.listaanimes.domain.recap

import dev.viko.listaanimes.domain.MediaKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class ActivityHistoryTest {
    private val sp = ZoneId.of("America/Sao_Paulo")
    private fun at(y: Int, m: Int, d: Int, h: Int = 12, zone: ZoneId = sp) = LocalDateTime.of(y, m, d, h, 0).atZone(zone).toEpochSecond()

    private fun act(id: Int, status: String?, progress: String?, time: Long, kind: MediaKind = MediaKind.ANIME) =
        ListProgress(id, kind, status, progress, time)

    private fun sum(vararg a: ListProgress, kind: MediaKind = MediaKind.ANIME, reached: Boolean = true, completed: Int = 0, durations: Map<Int, Int> = emptyMap()) =
        ActivityHistory.consumption(a.toList(), kind, 2026, sp, reached, completed, durations)

    // --- texto do progresso ---

    @Test fun singleValueIsOne() = assertEquals(1, ActivityHistory.units("5"))
    @Test fun rangeIsInclusive() = assertEquals(3, ActivityHistory.units("5 - 7"))
    @Test fun rangeWithoutSpaces() = assertEquals(3, ActivityHistory.units("5-7"))
    @Test fun sameStartAndEnd() = assertEquals(1, ActivityHistory.units("4 - 4"))
    @Test fun invertedRangeIsIgnored() = assertNull(ActivityHistory.units("7 - 5"))
    @Test fun decimalsAreIgnored() = assertNull(ActivityHistory.units("10.5"))
    @Test fun emptyIsIgnored() { assertNull(ActivityHistory.units("")); assertNull(ActivityHistory.units(null)); assertNull(ActivityHistory.units("  ")) }
    @Test fun textIsIgnored() = assertNull(ActivityHistory.units("episódio 5"))
    @Test fun zeroIsIgnored() { assertNull(ActivityHistory.units("0")); assertNull(ActivityHistory.units("0 - 3")) }
    @Test fun tooManyPartsIgnored() = assertNull(ActivityHistory.units("1 - 2 - 3"))

    // --- tipo de atividade ---

    @Test fun progressStatuses() {
        assertTrue(ActivityHistory.isProgress("watched episode", MediaKind.ANIME))
        assertTrue(ActivityHistory.isProgress("Rewatched episode", MediaKind.ANIME))
        assertTrue(ActivityHistory.isProgress("read chapter", MediaKind.MANGA))
        assertTrue(ActivityHistory.isProgress("reread chapter", MediaKind.MANGA))
    }

    @Test fun statusChangesAreNotProgress() {
        assertFalse(ActivityHistory.isProgress("completed", MediaKind.ANIME))
        assertFalse(ActivityHistory.isProgress("plans to watch", MediaKind.ANIME))
        assertFalse(ActivityHistory.isProgress("dropped", MediaKind.MANGA))
        assertFalse(ActivityHistory.isProgress(null, MediaKind.ANIME))
    }

    @Test fun wrongKindIsNotProgress() = assertFalse(ActivityHistory.isProgress("read chapter", MediaKind.ANIME))

    // --- soma do ano ---

    @Test fun sumsPerMediaInTheYear() {
        val c = sum(
            act(1, "watched episode", "1 - 3", at(2026, 2, 1)),
            act(1, "watched episode", "4", at(2026, 2, 2)),
            act(2, "rewatched episode", "1 - 12", at(2026, 6, 1)),
        )
        assertEquals(mapOf(1 to 4, 2 to 12), c.perMedia)
        assertTrue(c.available)
    }

    @Test fun otherYearsAreIgnored() {
        val c = sum(act(1, "watched episode", "1 - 3", at(2025, 12, 31)), act(1, "watched episode", "4", at(2027, 1, 1)))
        assertTrue(c.perMedia.isEmpty())
    }

    @Test fun yearUsesTheUsersTimeZone() {
        // 31/12/2025 23h em São Paulo já é 2026 em UTC: conta como 2025 para quem está no Brasil.
        val t = at(2025, 12, 31, 23)
        assertEquals(2025, ActivityHistory.yearOf(t, sp))
        assertEquals(2026, ActivityHistory.yearOf(t, ZoneOffset.UTC))
        assertTrue(sum(act(1, "watched episode", "1", t)).perMedia.isEmpty())
    }

    @Test fun statusOnlyActivitiesAddNothing() =
        assertTrue(sum(act(1, "completed", null, at(2026, 3, 1))).perMedia.isEmpty())

    @Test fun otherKindIsIgnored() =
        assertTrue(sum(act(1, "read chapter", "1 - 9", at(2026, 3, 1), MediaKind.MANGA)).perMedia.isEmpty())

    @Test fun mangaChapters() =
        assertEquals(mapOf(1 to 9), sum(act(1, "read chapter", "1 - 9", at(2026, 3, 1), MediaKind.MANGA), kind = MediaKind.MANGA).perMedia)

    @Test fun malformedProgressIsSkippedNotGuessed() {
        val c = sum(act(1, "watched episode", "??", at(2026, 3, 1)), act(1, "watched episode", "2", at(2026, 3, 2)))
        assertEquals(mapOf(1 to 1), c.perMedia)
    }

    @Test fun durationsKeptOnlyForMediaWatched() {
        val c = sum(act(1, "watched episode", "1", at(2026, 3, 1)), durations = mapOf(1 to 24, 2 to 50))
        assertEquals(mapOf(1 to 24), c.durations)
    }

    // --- cobertura ---

    @Test fun unavailableWhenPaginationStoppedEarly() =
        assertFalse(sum(act(1, "watched episode", "1", at(2026, 9, 1)), reached = false).available)

    @Test fun unavailableWhenListHasCompletionsButNoHistory() =
        assertFalse(sum(act(1, "completed", null, at(2026, 3, 1)), completed = 4).available)

    @Test fun emptyYearWithNothingCompletedIsAvailableZero() {
        val c = sum(completed = 0)
        assertTrue(c.available)
        assertTrue(c.perMedia.isEmpty())
    }

    @Test fun reachedYearStartRules() {
        assertTrue(ActivityHistory.reachedYearStart(at(2025, 12, 20), hasNextPage = true, year = 2026, zone = sp))
        assertFalse(ActivityHistory.reachedYearStart(at(2026, 1, 5), hasNextPage = true, year = 2026, zone = sp))
        assertTrue(ActivityHistory.reachedYearStart(at(2026, 5, 1), hasNextPage = false, year = 2026, zone = sp))
        assertTrue(ActivityHistory.reachedYearStart(null, hasNextPage = false, year = 2026, zone = sp))
        assertFalse(ActivityHistory.reachedYearStart(null, hasNextPage = true, year = 2026, zone = sp))
    }

    // --- com o motor ---

    @Test fun feedsTheEngine() {
        val c = sum(act(1, "watched episode", "1 - 10", at(2026, 3, 1)), durations = mapOf(1 to 24))
        val r = RecapEngine.compute(2026, emptyList(), emptyMap(), consumption = mapOf(MediaKind.ANIME to c))
        assertEquals(10, r.anime.unitsConsumed.value)
        assertEquals(240L, r.anime.minutes.value!!.minutes)
        assertEquals(Certainty.ESTIMATE, r.anime.minutes.certainty)
    }
}
