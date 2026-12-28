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
    /** Na primeira abertura depois de atualizar, o nome ainda não foi guardado: vale o da conta conectada. */
    @Test fun alwaysWorksBeforeTheNameIsSaved() {
        assertTrue(Lalala.always(saved = null, account = "ratoaquatico"))
        assertTrue(Lalala.always(saved = true, account = null))
        assertEquals(false, Lalala.always(saved = false, account = "ratoaquatico"))
        assertEquals(false, Lalala.always(saved = null, account = null))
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
    /** Medido no áudio: uma sílaba a cada 150 ms; "pi" em 4,8 s e 14,4 s; nota longa a partir de 16,9 s. */
    @Test fun danceFollowsTheMusic() {
        assertEquals(Lalala.Step(Lalala.Part.LA, 0), Lalala.step(0f))
        assertEquals(Lalala.Part.LA, Lalala.step(4_700f).part)
        assertEquals(Lalala.Part.PI, Lalala.step(4_850f).part)
        assertEquals(Lalala.Part.LA, Lalala.step(7_000f).part)
        assertEquals(Lalala.Part.PI, Lalala.step(14_500f).part)
        assertEquals(Lalala.Part.LA, Lalala.step(16_500f).part)
        assertEquals(Lalala.Part.END, Lalala.step(17_500f).part)
    }
    @Test fun swaysEveryTwoSyllablesAndHopsOnEach() {
        assertEquals(listOf(0, 0, 1, 1, 0), (0..4).map { Lalala.step(145f + it * 150f).pose })
        assertEquals(listOf(0, 1, 0, 1), (0..3).map { Lalala.step(4_795f + it * 150f).pose })
    }
}
