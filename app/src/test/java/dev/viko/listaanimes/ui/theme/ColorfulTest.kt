package dev.viko.listaanimes.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import dev.viko.listaanimes.data.settings.Accent
import dev.viko.listaanimes.data.settings.Glass
import dev.viko.listaanimes.data.settings.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorfulTest {
    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    @Test fun offGivesTheSamePaletteEverywhere() {
        val p = basePalette(true, Accent.TERRACOTA, black = false)
        (0..50).forEach { assertEquals(p, p.at(it)) }
    }

    @Test fun neighborsNeverRepeatAColor() {
        val p = basePalette(true, Accent.TERRACOTA, black = false).copy(colorful = true)
        assertEquals(8, (0 until 8).map { p.at(it).accent }.toSet().size)
        assertEquals(p.at(3), p.at(11))
        assertEquals(p.at(7), p.at(-1))
    }

    @Test fun everythingStaysReadable() {
        val low = mutableListOf<String>()
        for (dark in listOf(true, false)) for (black in listOf(false, true)) for (glass in listOf(null) + Glass.entries) {
            val base = basePalette(dark, Accent.TERRACOTA, black).let { if (glass == null) it else it.vytraStyled(dark, glass) }.copy(colorful = true)
            for (i in 0 until 8) {
                val p = base.at(i)
                for (bg in listOfNotNull(p.background, p.backdrop)) for (under in listOf(bg, p.surfaceAlt.compositeOver(bg))) {
                    for ((n, c) in listOf("destaque" to p.accent, "texto" to p.text, "apoio" to p.textSecondary)) {
                        val k = contrast(c, under)
                        if (k < 4.5f) low += "$n cor=$i dark=$dark black=$black $glass %.2f".format(k)
                    }
                }
            }
        }
        assertTrue(low.joinToString("\n"), low.isEmpty())
    }

    @Test fun minimalistTurnsItOff() {
        assertTrue(Settings(colorful = true).shown().colorful)
        assertFalse(Settings(colorful = true, minimal = true).shown().colorful)
        assertFalse(Settings().colorful)
    }
}
