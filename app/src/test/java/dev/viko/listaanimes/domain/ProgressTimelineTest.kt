package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTimelineTest {
    private val day = 86_400L
    private val t0 = 1_800_000_000L

    private fun act(range: IntRange, at: Long, media: Int = 1, repeat: Boolean = false) =
        ConsumedUnits(media, MediaKind.ANIME, range, at, repeat, UnitSource.ACTIVITY)
    private fun app(from: Int, to: Int, at: Long, media: Int = 1) = LocalProgress(media, MediaKind.ANIME, from, to, at)
    private fun List<TimelineItem>.ranges() = map { it.range }

    @Test fun newestFirstFromBothSources() {
        val r = ProgressTimeline.merge(listOf(act(1..3, t0)), listOf(app(3, 4, t0 + 30 * day)))
        assertEquals(listOf(4..4, 1..3), r.ranges())
    }

    @Test fun theSameEpisodeFromTheAppAndAniListAppearsOnce() {
        val r = ProgressTimeline.merge(listOf(act(5..5, t0 + 3)), listOf(app(4, 5, t0)))
        assertEquals(listOf(5..5), r.ranges())
        assertEquals("vale a hora marcada no app", t0, r.single().at)
    }

    @Test fun mergedActivityKeepsOnlyWhatTheAppDidNotRecord() {
        // O AniList juntou 5 a 8 numa atividade; o app marcou só o 6.
        val r = ProgressTimeline.merge(listOf(act(5..8, t0)), listOf(app(5, 6, t0 + 60)))
        assertEquals(setOf(6..6, 5..5, 7..8), r.ranges().toSet())
    }

    @Test fun rewatchMonthsLaterIsNotADuplicate() {
        val r = ProgressTimeline.merge(listOf(act(1..1, t0 + 200 * day, repeat = true)), listOf(app(0, 1, t0)))
        assertEquals(2, r.size)
        assertTrue(r.first().repeat)
    }

    @Test fun anotherTitleIsNotADuplicate() =
        assertEquals(2, ProgressTimeline.merge(listOf(act(1..1, t0, media = 2)), listOf(app(0, 1, t0))).size)

    @Test fun quickCorrectionIsNotAnEpisodeWatched() {
        // Marcou o 6 sem querer e voltou para o 5: nem o app nem a atividade contam.
        val r = ProgressTimeline.merge(listOf(act(6..6, t0)), listOf(app(5, 6, t0), app(6, 5, t0 + 20)))
        assertTrue(r.isEmpty())
    }

    @Test fun restartingTheTitleKeepsWhatWasWatched() {
        val r = ProgressTimeline.merge(emptyList(), listOf(app(0, 12, t0), app(12, 0, t0 + 90 * day), app(0, 1, t0 + 91 * day)))
        assertEquals(listOf(1..1, 1..12), r.ranges())
    }

    @Test fun nothingInNothingOut() = assertTrue(ProgressTimeline.merge(emptyList(), emptyList()).isEmpty())

    @Test fun oneRowPerTitleAndDayWithJoinedRanges() {
        val utc = java.time.ZoneOffset.UTC
        val noon = java.time.LocalDate.of(2026, 12, 28).atTime(12, 0).toEpochSecond(utc)
        val items = ProgressTimeline.merge(emptyList(), listOf(
            app(4, 5, noon), app(5, 7, noon + 60), app(8, 9, noon + 120), app(0, 1, noon + 30, media = 2), app(3, 4, noon - day),
        ))
        val days = ProgressTimeline.byDay(items, utc)
        assertEquals(listOf(java.time.LocalDate.of(2026, 12, 28), java.time.LocalDate.of(2026, 12, 27)), days.map { it.date })
        val first = days.first()
        assertEquals(listOf(1, 2), first.titles.map { it.mediaId })
        assertEquals(listOf(5..7, 9..9), first.titles.first().ranges)
        assertEquals(noon + 120, first.titles.first().lastAt)
        assertEquals(5, first.episodes)
        assertEquals(0, first.chapters)
    }
}
