package dev.viko.listaanimes.ui

import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.ui.components.quickInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class QuickInfoTest {
    private val now = 1_000_000L
    private val airing = Media(id = 1, kind = MediaKind.ANIME, episodes = 12, nextEpisode = 9, nextAiringAt = now + 2 * 86400 + 60)

    @Test fun remainingAndNext() = assertEquals("faltam 4 ep. · ep. 9 em 2 d", quickInfo(airing, 8, now))
    @Test fun upToDateShowsOnlyNext() = assertEquals("ep. 9 em 2 d", quickInfo(airing.copy(episodes = null), 8, now))
    @Test fun notOnListShowsOnlyNext() = assertEquals("ep. 9 em 2 d", quickInfo(airing, null, now))
    @Test fun finishedShowsRemaining() = assertEquals("faltam 2 ep.", quickInfo(Media(id = 2, kind = MediaKind.ANIME, episodes = 12), 10, now))
    @Test fun manga() = assertEquals("faltam 5 cap.", quickInfo(Media(id = 3, kind = MediaKind.MANGA, chapters = 50), 45, now))
    @Test fun nothingToSay() = assertEquals(null, quickInfo(Media(id = 4, kind = MediaKind.ANIME, episodes = 12), 12, now))
    @Test fun pastAiringIgnored() = assertEquals(null, quickInfo(airing.copy(episodes = null, nextAiringAt = now - 10), 8, now))
}
