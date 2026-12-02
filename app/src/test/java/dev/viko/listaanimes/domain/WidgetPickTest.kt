package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetPickTest {
    private fun e(id: Int, st: ListStatus, at: Long) = ListEntry(mediaId = id, kind = MediaKind.ANIME, status = st, updatedAt = at)

    @Test fun onlyWatchingAndRewatchingNewestFirst() = assertEquals(
        listOf(3, 1),
        WidgetPick.watching(listOf(e(1, ListStatus.CURRENT, 10), e(2, ListStatus.COMPLETED, 99), e(3, ListStatus.REPEATING, 20), e(4, ListStatus.PLANNING, 50))).map { it.mediaId },
    )
    @Test fun capsAtMax() = assertEquals(6, WidgetPick.watching((1..9).map { e(it, ListStatus.CURRENT, it.toLong()) }).size)
}
