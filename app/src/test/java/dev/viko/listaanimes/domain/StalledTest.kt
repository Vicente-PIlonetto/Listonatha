package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StalledTest {
    private val now = 100L * 86400
    private val day = 86400L
    private fun e(id: Int, st: ListStatus, p: Int, daysAgo: Long) = ListEntry(mediaId = id, kind = MediaKind.ANIME, status = st, progress = p, updatedAt = now - daysAgo * day)
    private val finished = Media(id = 1, kind = MediaKind.ANIME, episodes = 12, status = "FINISHED")

    @Test fun oldWatchingIsStalled() = assertEquals(listOf(1), Stalled.find(listOf(e(1, ListStatus.CURRENT, 3, 40) to finished), now).map { it.first.mediaId })
    @Test fun recentIsNot() = assertEquals(emptyList<Int>(), Stalled.find(listOf(e(1, ListStatus.CURRENT, 3, 10) to finished), now).map { it.first.mediaId })
    @Test fun pausedIsNot() = assertEquals(emptyList<Int>(), Stalled.find(listOf(e(1, ListStatus.PAUSED, 3, 90) to finished), now).map { it.first.mediaId })
    @Test fun caughtUpAiringIsNot() {
        val airing = Media(id = 2, kind = MediaKind.ANIME, episodes = 24, status = "RELEASING", nextEpisode = 4, nextAiringAt = now + day)
        assertEquals(emptyList<Int>(), Stalled.find(listOf(e(2, ListStatus.CURRENT, 3, 60) to airing), now).map { it.first.mediaId })
    }
    @Test fun behindOnAiringIsStalled() {
        val airing = Media(id = 3, kind = MediaKind.ANIME, episodes = 24, status = "RELEASING", nextEpisode = 10, nextAiringAt = now + day)
        assertEquals(listOf(3), Stalled.find(listOf(e(3, ListStatus.CURRENT, 3, 60) to airing), now).map { it.first.mediaId })
    }
    @Test fun oldestFirst() = assertEquals(listOf(5, 4),
        Stalled.find(listOf(e(4, ListStatus.CURRENT, 1, 31) to finished.copy(id = 4), e(5, ListStatus.CURRENT, 1, 90) to finished.copy(id = 5)), now).map { it.first.mediaId })
}
