package dev.viko.listaanimes.domain

import dev.viko.listaanimes.data.db.EntryWithMedia
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class ListOrderingTest {
    private val zone: ZoneId = ZoneOffset.UTC
    private val now = LocalDateTime.of(2026, 12, 2, 10, 0).toEpochSecond(ZoneOffset.UTC)
    private fun row(id: Int, progress: Int, next: Int?, at: Long?, updated: Long = 0) = EntryWithMedia(
        ListEntry(mediaId = id, kind = MediaKind.ANIME, status = ListStatus.CURRENT, progress = progress, updatedAt = updated),
        Media(id = id, kind = MediaKind.ANIME, episodes = 24, status = "RELEASING", nextEpisode = next, nextAiringAt = at), null,
    )

    @Test fun todayFirstByTimeThenBehindThenRest() {
        val tonight = row(1, 4, 5, now + 10 * 3600)            // 20:00 hoje
        val noon = row(2, 2, 3, now + 2 * 3600)                // 12:00 hoje
        val tomorrow = row(3, 7, 8, now + 30 * 3600, updated = 50)
        val behind = row(4, 1, 6, now + 5 * 86400)             // já saíram eps que não vi
        val r = ListOrdering.airingToday(listOf(tomorrow, behind, tonight, noon), now, zone).map { it.entry.mediaId }
        assertEquals(listOf(2, 1, 4, 3), r)
    }

    private fun rel(id: Int, date: Int?, year: Int? = null) = EntryWithMedia(
        ListEntry(mediaId = id, kind = MediaKind.ANIME, status = ListStatus.CURRENT),
        Media(id = id, kind = MediaKind.ANIME, titleRomaji = "T$id", startDate = date, startYear = year), null,
    )

    @Test fun releaseNewestFirstUnknownLast() {
        val r = ListOrdering.byRelease(listOf(rel(1, 20200405), rel(2, null), rel(3, 20231001), rel(4, null, 2021)), true) { it.media!!.titleRomaji!! }
        assertEquals(listOf(3, 4, 1, 2), r.map { it.entry.mediaId })
    }

    @Test fun releaseOldestFirstUnknownStillLast() {
        val r = ListOrdering.byRelease(listOf(rel(2, null), rel(1, 20200405), rel(3, 20200400)), false) { it.media!!.titleRomaji!! }
        assertEquals(listOf(3, 1, 2), r.map { it.entry.mediaId })
    }
}
