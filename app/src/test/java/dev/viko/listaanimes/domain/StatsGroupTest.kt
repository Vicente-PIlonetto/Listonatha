package dev.viko.listaanimes.domain

import dev.viko.listaanimes.domain.score.ScoreSystem
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsGroupTest {
    private fun m(format: String = "TV", eps: Int? = 12, genres: List<String> = emptyList(), tags: List<String> = emptyList(), adult: Boolean = false) =
        Media(id = 1, kind = MediaKind.ANIME, format = format, episodes = eps, genres = genres, tags = tags, isAdult = adult)
    private fun e(status: ListStatus = ListStatus.COMPLETED, score: Int = 0) = ListEntry(mediaId = 1, kind = MediaKind.ANIME, status = status, scoreRaw = score)

    @Test fun scoreUsesTheSystemOfTheChart() {
        val g = StatsGroup.score(ScoreSystem.STARS_5, 4)
        assertEquals(true, g.matches(e(score = 80), m()))
        assertEquals(false, g.matches(e(score = 100), m()))
        assertEquals(false, g.matches(e(score = 0), m()))
    }
    @Test fun formatAndStatus() {
        assertEquals(true, StatsGroup(StatsGroup.Type.FORMAT, "TV").matches(e(), m()))
        assertEquals(false, StatsGroup(StatsGroup.Type.FORMAT, "MOVIE").matches(e(), m()))
        assertEquals(true, StatsGroup(StatsGroup.Type.STATUS, "PAUSED").matches(e(ListStatus.PAUSED), m()))
    }
    @Test fun plannedTitlesDoNotCountAsSeen() {
        assertEquals(true, StatsGroup(StatsGroup.Type.GENRE, "Drama").matches(e(), m(genres = listOf("Drama"))))
        assertEquals(false, StatsGroup(StatsGroup.Type.GENRE, "Drama").matches(e(ListStatus.PLANNING), m(genres = listOf("Drama"))))
        assertEquals(false, StatsGroup(StatsGroup.Type.TAG, "Isekai").matches(e(ListStatus.PLANNING), m(tags = listOf("Isekai"))))
    }
    @Test fun lengthRanges() {
        fun has(v: String, eps: Int?) = StatsGroup(StatsGroup.Type.LENGTH, v).matches(e(), m(eps = eps))
        assertEquals(true, has("1", 1)); assertEquals(true, has("7-16", 16)); assertEquals(false, has("7-16", 17))
        assertEquals(true, has("101+", 366)); assertEquals(false, has("101+", null))
    }
    @Test fun adultTabOnlyOpensAdult() = assertEquals(false, StatsGroup(StatsGroup.Type.FORMAT, "TV", adult = true).matches(e(), m()))
    @Test fun survivesTheRoute() {
        val g = StatsGroup(StatsGroup.Type.TAG, "Found Family / 50:50", adult = false)
        assertEquals(g, StatsGroup.decode(g.encode()))
        assertEquals(null, StatsGroup.decode("lixo"))
        assertEquals(null, StatsGroup.decode(null))
    }
}
