package dev.viko.listaanimes.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.data.settings.Accent
import dev.viko.listaanimes.data.settings.Glass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VytraPaletteTest {
    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    @Test fun darkUsesTheVytraColors() {
        val p = vytraPalette(dark = true, black = false, glass = Glass.OFF)
        assertEquals(Color(0xFF10141C), p.background)
        assertEquals(Color(0xFF8BBCEA), p.accent)
        assertEquals(1f, p.surfaceAlt.alpha)
        assertNull(p.backdrop)
    }

    @Test fun glassMakesCardsTranslucentOverATone() {
        val light = vytraPalette(true, false, Glass.LIGHT)
        val strong = vytraPalette(true, false, Glass.STRONG)
        for (p in listOf(light, strong)) {
            assertTrue(p.surfaceAlt.alpha < 1f)
            assertNotNull(p.backdrop)
            assertEquals("menus e diálogos continuam sólidos", 1f, p.surfaceSolid.alpha)
        }
        assertTrue(strong.barAlpha < light.barAlpha)
    }

    @Test fun pureBlackIgnoresGlass() {
        val p = vytraPalette(true, black = true, glass = Glass.STRONG)
        assertEquals(Color.Black, p.background)
        assertEquals(1f, p.surfaceAlt.alpha)
        assertNull(p.backdrop)
    }

    @Test fun textStaysReadableInEveryCombination() {
        for (dark in listOf(true, false)) for (black in listOf(false, true)) for (g in Glass.entries) {
            val p = vytraPalette(dark, black, g)
            for (bg in listOfNotNull(p.background, p.backdrop)) for (under in listOf(bg, p.surfaceAlt.compositeOver(bg), p.surfaceSolid)) {
                val name = "dark=$dark black=$black glass=$g"
                assertTrue("$name texto", contrast(p.text, under) >= 7f)
                assertTrue("$name apoio", contrast(p.textSecondary, under) >= 4.5f)
                assertTrue("$name destaque", contrast(p.accent, under) >= 4.5f)
                assertTrue("$name terciário", contrast(p.textTertiary, under) >= 3f)
            }
        }
    }

    @Test fun iconFallsBackToAnExistingColor() {
        assertEquals(Accent.AZUL, Accent.VYTRA.iconBase)
        assertEquals(Accent.AZUL, Accent.VYTRA.orihimeIcon)
        assertEquals(Accent.BLEACH, Accent.BLEACH.orihimeIcon)
    }

    @Test fun glowFollowsTheTransparency() {
        for (dark in listOf(true, false)) for (black in listOf(false, true)) {
            val (off, light, strong) = Glass.entries.map { vytraPalette(dark, black, it).glow }
            assertEquals(0f, off)
            assertTrue(light > 0f)
            assertTrue(strong > light)
        }
    }

    @Test fun buttonsAndCardsHaveTheVytraShape() {
        val p = vytraPalette(true, false, Glass.OFF)
        assertEquals(4.dp, p.corner(8.dp))
        assertEquals(2.dp, p.corner(2.dp))
        assertEquals("retratos continuam redondos", 32.dp, p.corner(32.dp))
        assertNotNull(p.edge)
    }

    @Test fun otherThemesKeepTheirShape() {
        val p = Palette(Color.Red, Color.White, Color.White, Color.White, Color.Gray, Color.DarkGray, Color.Black)
        assertEquals(8.dp, p.corner(8.dp))
        assertEquals(0f, p.glow)
        assertNull(p.edge)
    }
}
