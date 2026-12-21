package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SixSevenTest {
    private fun taps(c: SixSeven.Counter, vararg at: Long) = at.map { c.tap(it) }

    @Test fun soNota67() { assertTrue(SixSeven.isTarget(67)); assertFalse(SixSeven.isTarget(66)); assertFalse(SixSeven.isTarget(null)) }

    @Test fun seisToquesSeguidosSoltam() =
        assertEquals(listOf(false, false, false, false, false, true), taps(SixSeven.Counter(), 0, 300, 600, 900, 1200, 1500))

    @Test fun setimoToqueNaoRepete() = assertFalse(taps(SixSeven.Counter(), 0, 200, 400, 600, 800, 1000, 1200).last())

    @Test fun pausaLongaRecomeca() {
        val c = SixSeven.Counter()
        assertTrue(taps(c, 0, 100, 200, 300, 400).none { it })
        assertFalse(c.tap(5_000)) // recomeçou: este é o 1º
        assertTrue(taps(c, 5_100, 5_200, 5_300, 5_400, 5_500).last())
    }
}
