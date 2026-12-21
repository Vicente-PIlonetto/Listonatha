package dev.viko.listaanimes.data.repo

import dev.viko.listaanimes.domain.ListEntry
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalStatsTest {
    private fun anime(id: Int, eps: Int, dur: Int, status: ListStatus, progress: Int, score: Int = 0, repeat: Int = 0, genres: List<String> = listOf("Drama")) =
        ListEntry(mediaId = id, kind = MediaKind.ANIME, status = status, scoreRaw = score, progress = progress, repeat = repeat) to
            Media(id = id, kind = MediaKind.ANIME, episodes = eps, duration = dur, format = "TV", genres = genres)

    @Test fun sumsMinutesEpisodesAndPlanned() {
        val s = LocalStats.build(MediaKind.ANIME, listOf(
            anime(1, 12, 24, ListStatus.COMPLETED, 12, score = 80, repeat = 1),
            anime(2, 2, 30, ListStatus.PLANNING, 0),
            anime(3, 4, 20, ListStatus.CURRENT, 2, score = 60),
        ))
        assertEquals(3, s.count)
        assertEquals(12 + 12 + 2, s.secondary) // 12 vistos + revisão de 12 + 2
        assertEquals(24 * 24 + 2 * 20, s.progress)
        assertEquals(60, s.planned)
        assertEquals(70.0, s.meanScore, 0.001)
        assertEquals(listOf("2-6" to 2, "7-16" to 1), s.lengths)
        assertEquals("Drama" to 3, s.genres.first().let { it.first to it.second })
    }

    @Test fun emptyListHasZeros() {
        val s = LocalStats.build(MediaKind.MANGA, emptyList())
        assertEquals(0, s.count); assertEquals(0.0, s.meanScore, 0.0); assertEquals(emptyList<Pair<String, Int>>(), s.lengths)
    }
}
