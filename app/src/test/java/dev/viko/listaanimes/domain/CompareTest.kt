package dev.viko.listaanimes.domain

import dev.viko.listaanimes.data.db.EntryWithMedia
import org.junit.Assert.assertEquals
import org.junit.Test

class CompareTest {
    private fun r(id: Int, score: Int, st: ListStatus = ListStatus.COMPLETED) =
        EntryWithMedia(ListEntry(mediaId = id, kind = MediaKind.ANIME, status = st, scoreRaw = score), Media(id = id, kind = MediaKind.ANIME), null)

    private val mine = listOf(r(1, 90), r(2, 50), r(3, 0), r(4, 70))
    private val theirs = listOf(r(1, 40), r(2, 55), r(3, 80), r(5, 95), r(6, 85), r(7, 60), r(8, 90, ListStatus.PLANNING))
    private val c = Compare.of(mine, theirs)

    @Test fun commonCount() = assertEquals(3, c.common)
    @Test fun disagreementsOnlyWhenBothScoredBiggestFirst() = assertEquals(listOf(1, 2), c.disagreements.map { it.media.id })
    @Test fun disagreementKeepsBothScores() = assertEquals(90 to 40, c.disagreements.first().let { it.mine to it.theirs })
    @Test fun theirHighScoresIDontHave() = assertEquals(listOf(5, 6), c.theirPicks.map { it.media!!.id })

    @Test fun duplicatesFromCustomListsCountOnce() {
        val r = Compare.of(mine, theirs + r(1, 40) + r(5, 95))
        assertEquals(3, r.common)
        assertEquals(listOf(5, 6), r.theirPicks.map { it.media!!.id })
    }

    @org.junit.Test
    fun affinityNeedsFiveSharedScores() {
        org.junit.Assert.assertNull(Compare.affinity(List(4) { 80 to 80 }))
        org.junit.Assert.assertNull(Compare.affinity(List(9) { 80 to 0 }))
        org.junit.Assert.assertEquals(100, Compare.affinity(List(5) { 80 to 80 }))
    }

    @org.junit.Test
    fun affinityDropsTwoPercentPerPointOfDifference() {
        // Diferença média de 9 pontos: 100 - 18 = 82.
        org.junit.Assert.assertEquals(82, Compare.affinity(listOf(80 to 89, 70 to 61, 90 to 99, 60 to 51, 85 to 94)))
        org.junit.Assert.assertEquals(0, Compare.affinity(List(5) { 10 to 90 }))
    }

    @org.junit.Test
    fun agreementBands() {
        org.junit.Assert.assertEquals(Compare.Agreement.AGREE, Compare.agreement(80, 90))
        org.junit.Assert.assertEquals(Compare.Agreement.NEUTRAL, Compare.agreement(80, 60))
        org.junit.Assert.assertEquals(Compare.Agreement.DISAGREE, Compare.agreement(80, 55))
        org.junit.Assert.assertNull(Compare.agreement(0, 55))
    }
}
