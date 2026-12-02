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
}
