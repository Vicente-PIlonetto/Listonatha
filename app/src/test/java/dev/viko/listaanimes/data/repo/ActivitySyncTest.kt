package dev.viko.listaanimes.data.repo

import dev.viko.listaanimes.data.db.ActivitySyncState
import dev.viko.listaanimes.data.db.ListActivityEntity
import dev.viko.listaanimes.domain.MediaKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ActivitySyncTest {
    private val utc = ZoneOffset.UTC
    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atStartOfDay(utc).toEpochSecond()

    private fun act(id: Long, at: Long, progress: String = "1", account: Int = 7) = ListActivityEntity(
        id = id, accountId = account, mediaId = id.toInt(), kind = MediaKind.ANIME, status = "watched episode",
        progress = progress, createdAt = at, total = 12, duration = 24, titleRomaji = "T$id", titleEnglish = null, cover = null,
    )

    private class MemoryStore : ActivityStore {
        val items = linkedMapOf<Long, ListActivityEntity>()
        var st: ActivitySyncState? = null
        override suspend fun state(accountId: Int) = st
        override suspend fun save(items: List<ListActivityEntity>, state: ActivitySyncState) {
            items.forEach { this.items[it.id] = it }; st = state
        }
    }

    /** Servidor falso: mais nova primeiro, 2 por página e, como o AniList, sem página além da [cap]. */
    private class FakeServer(var all: List<ListActivityEntity>, val cap: Int = 3) {
        val calls = mutableListOf<Triple<Int, Long?, Long?>>()
        suspend fun fetch(page: Int, after: Long?, before: Long?): ActivityPage {
            calls += Triple(page, after, before)
            val f = all.filter { (after == null || it.createdAt > after) && (before == null || it.createdAt < before) }
                .sortedByDescending { it.createdAt }
            if (page > cap) return ActivityPage(emptyList(), false)
            val chunk = f.drop((page - 1) * 2).take(2)
            return ActivityPage(chunk, f.size > page * 2 && page < cap)
        }
    }

    @Test fun firstSyncStopsOncePastJanuaryFirst() = runBlocking {
        val server = FakeServer(listOf(
            act(1, day(2026, 12, 1)), act(2, day(2026, 6, 1)), act(3, day(2026, 1, 2)),
            act(4, day(2025, 12, 20)), act(5, day(2025, 6, 1)), act(6, day(2024, 1, 1)),
        ))
        val store = MemoryStore()
        val cov = ActivitySync(store, server::fetch, now = { 0 }).refresh(7, 2026, utc)
        assertTrue(cov.complete)
        // Para assim que passa de 1º de janeiro: 5 e 6 nunca são pedidas.
        assertEquals(setOf(1L, 2L, 3L, 4L), store.items.keys)
    }

    @Test fun shortHistoryIsCompleteWhenTheServerHasNoMorePages() = runBlocking {
        val server = FakeServer(listOf(act(1, day(2026, 12, 1)), act(2, day(2026, 3, 1))))
        val store = MemoryStore()
        val cov = ActivitySync(store, server::fetch, now = { 0 }).refresh(7, 2026, utc)
        assertTrue(cov.complete)
        assertTrue(store.st!!.reachedEnd)
    }

    @Test fun nextSyncOnlyAsksForNewOnesAndRefreshesMergedRanges() = runBlocking {
        val server = FakeServer(listOf(act(1, day(2026, 12, 1)), act(2, day(2025, 12, 1))))
        val store = MemoryStore()
        val sync = ActivitySync(store, server::fetch, now = { 0 })
        sync.refresh(7, 2026, utc)
        server.calls.clear()
        // O AniList juntou mais episódios na atividade 1 e criou a 9.
        server.all = listOf(act(9, day(2026, 12, 10)), act(1, day(2026, 12, 1), progress = "1 - 4"), act(2, day(2025, 12, 1)))
        sync.refresh(7, 2026, utc)
        assertEquals("1 - 4", store.items[1L]!!.progress)
        assertTrue(9L in store.items)
        // Só o pedido de novidades; o ano já estava coberto.
        assertEquals(1, server.calls.size)
        assertEquals(day(2026, 12, 1) - ActivitySync.OVERLAP_S, server.calls.single().second)
    }

    @Test fun pagesAlreadySavedSurviveACancelledSync() = runBlocking {
        val all = (1..10L).map { act(it, day(2026, 12, 20) - it * 86400) }
        val store = MemoryStore()
        var n = 0
        val fetch: suspend (Int, Long?, Long?) -> ActivityPage = { p, a, b ->
            if (++n == 3) throw CancellationException("saiu da tela")
            FakeServer(all).fetch(p, a, b)
        }
        try { ActivitySync(store, fetch, now = { 0 }).refresh(7, 2026, utc); fail() } catch (_: CancellationException) {}
        assertTrue(store.items.size >= 3)
        assertFalse(store.st!!.reachedEnd)
        // Continua de onde parou.
        val server = FakeServer(all)
        ActivitySync(store, server::fetch, now = { 0 }).refresh(7, 2026, utc)
        assertEquals(10, store.items.size)
    }

    @Test fun walksPastTheServersPageCapWithADateCursor() = runBlocking {
        val all = (1..20L).map { act(it, day(2026, 12, 20) - it * 86400) } + act(99, day(2025, 1, 1))
        val store = MemoryStore()
        val server = FakeServer(all, cap = 2)
        val cov = ActivitySync(store, server::fetch, now = { 0 }).refresh(7, 2026, utc)
        assertTrue(cov.complete)
        assertEquals(21, store.items.size)
        assertTrue(server.calls.all { it.first == 1 })
    }

    @Test fun manyActivitiesInTheSameSecondDoNotLoopForever() = runBlocking {
        val same = day(2026, 6, 1)
        val all = (1..5L).map { act(it, same) } + act(9, day(2025, 6, 1))
        val store = MemoryStore()
        val cov = ActivitySync(store, FakeServer(all)::fetch, now = { 0 }, maxPages = 20).refresh(7, 2026, utc)
        assertTrue(cov.complete)
        assertTrue(9L in store.items)
    }

    @Test fun maxPagesBoundsTheWork() = runBlocking {
        val all = (1..50L).map { act(it, day(2026, 12, 20) - it * 3600) }
        val server = FakeServer(all)
        val cov = ActivitySync(MemoryStore(), server::fetch, now = { 0 }, maxPages = 3).refresh(7, 2026, utc)
        assertEquals(3, server.calls.size)
        assertFalse(cov.complete)
    }
}
