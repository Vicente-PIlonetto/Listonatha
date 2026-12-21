package dev.viko.listaanimes.domain.recap

import dev.viko.listaanimes.domain.FuzzyDate
import dev.viko.listaanimes.domain.ListEntry
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.score.SpecialGrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecapEngineTest {
    private fun entry(
        id: Int, done: FuzzyDate, kind: MediaKind = MediaKind.ANIME, status: ListStatus = ListStatus.COMPLETED,
        score: Int = 0, repeat: Int = 0,
    ) = ListEntry(mediaId = id, kind = kind, status = status, scoreRaw = score, repeat = repeat, completedAt = done)

    private fun d(y: Int?, m: Int? = null, day: Int? = null) = FuzzyDate(y, m, day)

    private fun media(id: Int, kind: MediaKind = MediaKind.ANIME, eps: Int? = null, dur: Int? = null, ch: Int? = null, genres: List<String> = emptyList()) =
        Media(id = id, kind = kind, episodes = eps, duration = dur, chapters = ch, genres = genres)

    private fun recap(vararg e: ListEntry, media: List<Media> = emptyList(), specials: Map<Int, Int> = emptyMap(), consumption: Map<MediaKind, Consumption> = emptyMap()) =
        RecapEngine.compute(2026, e.toList(), media.associateBy { it.id }, specials, consumption)

    // --- o que conta no ano ---

    @Test fun countsOnlyTheTargetYear() {
        val r = recap(entry(1, d(2026, 3, 1)), entry(2, d(2025, 12, 31)), entry(3, d(2027, 1, 1)))
        assertEquals(1, r.anime.completed)
    }

    @Test fun splitsByKind() {
        val r = recap(entry(1, d(2026, 3, 1)), entry(2, d(2026, 4, 1), kind = MediaKind.MANGA), entry(3, d(2026, 5, 1), kind = MediaKind.MANGA))
        assertEquals(1, r.anime.completed)
        assertEquals(2, r.manga.completed)
    }

    @Test fun partialDatesAreReportedApartNotCounted() {
        val r = recap(entry(1, d(2026)), entry(2, d(2026, 5)), entry(3, d(2026, 5, 2)))
        assertEquals(1, r.anime.completed)
        assertEquals(listOf(1, 2), r.partialDates.map { it.mediaId })
    }

    @Test fun partialDateOfAnotherYearIsIgnored() = assertTrue(recap(entry(1, d(2025, 5))).partialDates.isEmpty())

    @Test fun impossibleDateIsPartial() {
        val r = recap(entry(1, d(2026, 2, 31)))
        assertEquals(0, r.anime.completed)
        assertEquals(listOf(1), r.partialDates.map { it.mediaId })
    }

    @Test fun completedWithoutDateIsUndated() {
        val r = recap(entry(1, FuzzyDate.EMPTY), entry(2, FuzzyDate.EMPTY))
        assertEquals(2, r.undated)
        assertEquals(0, r.anime.completed)
    }

    @Test fun otherStatusesNeverCount() {
        val r = recap(
            entry(1, d(2026, 3, 1), status = ListStatus.DROPPED),
            entry(2, d(2026, 3, 1), status = ListStatus.CURRENT),
            entry(3, d(2026, 3, 1), status = ListStatus.PAUSED),
        )
        assertEquals(0, r.anime.completed)
    }

    @Test fun repeatingCountsOnceByItsDate() {
        val r = recap(entry(1, d(2026, 3, 1), status = ListStatus.REPEATING, repeat = 3))
        assertEquals(1, r.anime.completed)
    }

    @Test fun rewatchCountIsNotAddedAgain() = assertEquals(1, recap(entry(1, d(2026, 3, 1), repeat = 4)).anime.completed)

    @Test fun emptyYear() {
        val r = recap()
        assertTrue(r.isEmpty)
        assertEquals(Certainty.UNAVAILABLE, r.busiestMonths.certainty)
        assertEquals(Certainty.UNAVAILABLE, r.anime.averageScore.certainty)
        assertEquals(Certainty.UNAVAILABLE, r.anime.longest.certainty)
        assertTrue(r.genres.isEmpty())
    }

    // --- notas ---

    @Test fun topRatedByScoreThenId() {
        val r = recap(entry(1, d(2026, 1, 1), score = 70), entry(2, d(2026, 1, 1), score = 90), entry(3, d(2026, 1, 1), score = 90), entry(4, d(2026, 1, 1)))
        assertEquals(listOf(2, 3, 1), r.anime.topRated.map { it.mediaId })
    }

    @Test fun specialGradeRanksAboveSameCompressedScore() {
        val grade = SpecialGrade.entries.first()
        val r = recap(
            entry(1, d(2026, 1, 1), score = grade.compressed),
            entry(2, d(2026, 1, 1), score = grade.compressed),
            specials = mapOf(2 to grade.position),
        )
        assertEquals(listOf(2, 1), r.anime.topRated.map { it.mediaId })
        assertEquals(grade.position, r.anime.topRated.first().special)
    }

    @Test fun topRatedIsLimited() {
        val es = (1..8).map { entry(it, d(2026, 1, 1), score = 50 + it) }.toTypedArray()
        assertEquals(listOf(8, 7, 6, 5, 4), recap(*es).anime.topRated.map { it.mediaId })
    }

    @Test fun averageIgnoresUnscored() {
        val r = recap(entry(1, d(2026, 1, 1), score = 80), entry(2, d(2026, 1, 1), score = 60), entry(3, d(2026, 1, 1)))
        assertEquals(70.0, r.anime.averageScore.value!!, 0.001)
        assertEquals(Certainty.EXACT, r.anime.averageScore.certainty)
        assertEquals(listOf(80, 60), r.anime.scores)
    }

    @Test fun averageIgnoresOtherYears() {
        val r = recap(entry(1, d(2026, 1, 1), score = 80), entry(2, d(2025, 1, 1), score = 10))
        assertEquals(80.0, r.anime.averageScore.value!!, 0.001)
    }

    // --- destaques ---

    @Test fun genresWeightedByTitlesOfTheYear() {
        val r = recap(
            entry(1, d(2026, 1, 1)), entry(2, d(2026, 2, 1)), entry(3, d(2026, 3, 1), kind = MediaKind.MANGA), entry(4, d(2025, 3, 1)),
            media = listOf(
                media(1, genres = listOf("Action", "Drama")), media(2, genres = listOf("Drama")),
                media(3, MediaKind.MANGA, genres = listOf("Drama", "Comedy")), media(4, genres = listOf("Comedy", "Comedy")),
            ),
        )
        assertEquals(listOf("Drama" to 3, "Action" to 1, "Comedy" to 1), r.genres)
    }

    @Test fun busiestMonthsKeepTies() {
        val r = recap(entry(1, d(2026, 5, 1)), entry(2, d(2026, 5, 9)), entry(3, d(2026, 2, 1)), entry(4, d(2026, 2, 3)), entry(5, d(2026, 9, 1)))
        assertEquals(listOf(2, 5), r.busiestMonths.value)
        assertEquals(2, r.completionsByMonth[5])
        assertEquals(0, r.completionsByMonth[1])
    }

    @Test fun longestAnimeByTotalMinutes() {
        val r = recap(
            entry(1, d(2026, 1, 1)), entry(2, d(2026, 1, 1)), entry(3, d(2026, 1, 1)),
            media = listOf(media(1, eps = 12, dur = 24), media(2, eps = 1, dur = 400), media(3, eps = 100)),
        )
        assertEquals(2, r.anime.longest.value!!.mediaId)
    }

    @Test fun longestMangaByChapters() {
        val r = recap(
            entry(1, d(2026, 1, 1), kind = MediaKind.MANGA), entry(2, d(2026, 1, 1), kind = MediaKind.MANGA),
            media = listOf(media(1, MediaKind.MANGA, ch = 50), media(2, MediaKind.MANGA, ch = 300)),
        )
        assertEquals(2, r.manga.longest.value!!.mediaId)
    }

    @Test fun longestUnavailableWithoutSizes() = assertNull(recap(entry(1, d(2026, 1, 1))).anime.longest.value)

    // --- histórico (episódios, capítulos, tempo) ---

    @Test fun unitsUnavailableWithoutHistory() {
        val r = recap(entry(1, d(2026, 1, 1)))
        assertEquals(Certainty.UNAVAILABLE, r.anime.unitsConsumed.certainty)
        assertEquals(Certainty.UNAVAILABLE, r.anime.minutes.certainty)
    }

    @Test fun unitsUnavailableWhenCoverageIsPoor() {
        val r = recap(consumption = mapOf(MediaKind.ANIME to Consumption(mapOf(1 to 12), available = false)))
        assertFalse(r.anime.unitsConsumed.isAvailable)
        assertFalse(r.anime.minutes.isAvailable)
    }

    @Test fun unitsFromHistoryAreSummed() {
        val r = recap(consumption = mapOf(MediaKind.MANGA to Consumption(mapOf(1 to 30, 2 to 12))))
        assertEquals(42, r.manga.unitsConsumed.value)
        assertEquals(Certainty.EXACT, r.manga.unitsConsumed.certainty)
        assertFalse(r.manga.minutes.isAvailable)
    }

    @Test fun watchTimeIsAnEstimateAndSkipsMissingDuration() {
        val c = Consumption(perMedia = mapOf(1 to 10, 2 to 3, 3 to 5), durations = mapOf(1 to 24, 2 to 100))
        val r = recap(consumption = mapOf(MediaKind.ANIME to c))
        assertEquals(Certainty.ESTIMATE, r.anime.minutes.certainty)
        assertEquals(WatchTime(minutes = 10L * 24 + 3L * 100, withoutDuration = 1), r.anime.minutes.value)
        assertEquals(18, r.anime.unitsConsumed.value)
    }

    @Test fun yearIsAParameter() {
        val e = listOf(entry(1, d(2027, 6, 1)))
        assertEquals(1, RecapEngine.compute(2027, e, emptyMap()).anime.completed)
        assertEquals(0, RecapEngine.compute(2026, e, emptyMap()).anime.completed)
    }
}
