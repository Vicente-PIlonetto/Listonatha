package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LalalaTest {
    @Test fun oneInTenThousand() = assertEquals(1, (0 until Lalala.ODDS).count { Lalala.plays(always = false, roll = it) })
    @Test fun oddsAre001Percent() = assertEquals(10_000, Lalala.ODDS)
    @Test fun alwaysForRatoAquatico() {
        assertTrue(Lalala.isAlways("RatoAquatico"))
        assertTrue((0 until Lalala.ODDS).all { Lalala.plays(always = true, roll = it) })
        assertEquals(false, Lalala.isAlways("Amendoim007"))
        assertEquals(false, Lalala.isAlways(null))
    }
    @Test fun syllablesAreInOrderAndDoNotOverlap() {
        assertEquals("LA LA LA LA PI PI PI PI LA LA LA LA PI PI PI PI", Lalala.notes.joinToString(" ") { it.word })
        Lalala.notes.zipWithNext().forEach { (a, b) -> assertTrue(a.startMs + a.ms <= b.startMs) }
    }
    @Test fun soundFitsTheScoreAndNeverClips() {
        val pcm = Lalala.pcm(22_050)
        assertEquals(22_050L * Lalala.totalMs / 1000, pcm.size.toLong())
        assertTrue(pcm.any { it > 3000 })
        assertTrue(pcm.all { it in -20_000..20_000 })
        assertEquals(0, pcm.last().toInt())
    }
    @Test fun pagePlaysTheMemeInTheOfficialPlayer() {
        val page = Lalala.page("https://app.exemplo")
        assertTrue("videoId:'ACgZ1Dx7_Ek'" in page && "origin:'https://app.exemplo'" in page)
        assertTrue("https://www.youtube.com/iframe_api" in page)
        listOf("playing", "ended", "failed").forEach { assertTrue(it, "Lalala.$it()" in page) }
    }
}
