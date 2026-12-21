package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FranchiseTest {
    private fun m(id: Int, date: Int, kind: MediaKind = MediaKind.ANIME) = Media(id = id, kind = kind, titleRomaji = "m$id", startDate = date)

    @Test
    fun releaseOrderWithMainLineAndExtras() {
        val s1 = m(1, 20040105); val movie = m(2, 20061216); val s2 = m(3, 20220110); val manga = m(9, 20010801, MediaKind.MANGA)
        val edges = mapOf(
            1 to listOf("SEQUEL" to s2, "SIDE_STORY" to movie, "SOURCE" to manga),
            3 to listOf("PREQUEL" to s1),
            2 to listOf("PARENT" to s1),
        )
        val out = Franchise.build(s2, edges)
        assertEquals(listOf(1, 2, 3), out.map { it.media.id })
        assertEquals(listOf(true, false, true), out.map { it.main })
    }

    @Test
    fun openedOnSideStoryUsesParentLine() {
        val s1 = m(1, 20040105); val ova = m(2, 20050101); val s2 = m(3, 20060101)
        val edges = mapOf(2 to listOf("PARENT" to s1), 1 to listOf("SEQUEL" to s2, "SIDE_STORY" to ova))
        val out = Franchise.build(ova, edges)
        assertEquals(listOf(true, false, true), out.map { it.main })
    }
}
