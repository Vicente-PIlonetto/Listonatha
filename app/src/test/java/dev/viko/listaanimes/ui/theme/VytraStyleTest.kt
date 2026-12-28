package dev.viko.listaanimes.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import dev.viko.listaanimes.data.settings.Accent
import dev.viko.listaanimes.data.settings.Glass
import dev.viko.listaanimes.data.settings.Look
import dev.viko.listaanimes.data.settings.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VytraStyleTest {
    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    @Test fun worksWithAnyAccent() {
        for (a in Accent.entries) for (dark in listOf(true, false)) {
            val plain = basePalette(dark, a, black = false)
            val p = plain.vytraStyled(dark, Glass.STRONG)
            assertEquals("a cor escolhida fica", plain.accent, p.accent)
            assertEquals(plain.background, p.background)
            assertTrue("$a", p.glow > 0f)
            assertNotNull(p.edge)
            assertNotNull(p.backdrop)
            assertTrue(p.surfaceAlt.alpha < 1f)
        }
    }

    @Test fun withoutTheStyleNothingChanges() = Accent.entries.forEach { a ->
        val p = basePalette(true, a, black = false)
        assertNull(p.edge); assertEquals(0f, p.glow); assertNull(p.backdrop)
    }

    @Test fun textKeepsItsContrastInEveryColor() {
        val low = mutableListOf<String>()
        for (a in Accent.entries) for (dark in listOf(true, false)) for (black in listOf(false, true)) for (g in Glass.entries) {
            val p = basePalette(dark, a, black).vytraStyled(dark, g)
            for (bg in listOfNotNull(p.background, p.backdrop)) for (under in listOf(bg, p.surfaceAlt.compositeOver(bg))) {
                val name = "$a dark=$dark black=$black $g"
                if (contrast(p.text, under) < 7f) low += "$name texto ${contrast(p.text, under)}"
                if (contrast(p.textSecondary, under) < 4.5f) low += "$name apoio ${contrast(p.textSecondary, under)}"
            }
        }
        assertTrue(low.joinToString("\n"), low.isEmpty())
    }

    @Test fun vytraThemeTurnsTheStyleOnAndOthersDoNotNeedIt() {
        val s = Settings(theme = Look.VYTRA.theme, accent = Look.VYTRA.accent)
        assertEquals(Look.VYTRA, Look.current(s.copy(vytraStyle = true)))
        assertEquals(null, Look.current(s.copy(vytraStyle = false)))
        assertEquals(Look.PADRAO, Look.current(Settings(vytraStyle = true)))
    }
}
