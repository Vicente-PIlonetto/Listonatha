package dev.viko.listaanimes.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MinimalTest {
    private val s = Settings(vytraStyle = true, mimiEggs = true, detailTint = true, coverColors = true, gridLayout = true)

    @Test fun offChangesNothing() = assertEquals(s, s.shown())
    @Test fun onTurnsTheDecorationOffWithoutLosingTheChoices() {
        val m = s.copy(minimal = true)
        val shown = m.shown()
        assertFalse(shown.vytraStyle); assertFalse(shown.mimiEggs); assertFalse(shown.detailTint); assertFalse(shown.coverColors)
        assertEquals(true, shown.gridLayout)
        assertEquals("desligar devolve o que estava", s, m.copy(minimal = false).shown())
    }
    @Test fun startsOff() = assertFalse(Settings().minimal)
}
