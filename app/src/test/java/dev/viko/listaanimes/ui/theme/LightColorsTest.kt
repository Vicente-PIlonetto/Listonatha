package dev.viko.listaanimes.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.viko.listaanimes.data.settings.Accent
import dev.viko.listaanimes.domain.ListStatus
import org.junit.Assert.assertTrue
import org.junit.Test

/** No tema claro as cores precisam ser escuras para dar leitura, mas não foscas. */
class LightColorsTest {
    private val bg = basePalette(false, Accent.TERRACOTA, black = false).background
    private val colors = Accent.entries.filter { it != Accent.BRANCO && it != Accent.BLEACH }.associate { it.name to Color(it.light) } +
        ListStatus.entries.associate { it.name to statusColor(it, dark = false) }

    private fun saturation(c: Color): Float { val hi = maxOf(c.red, c.green, c.blue); return (hi - minOf(c.red, c.green, c.blue)) / hi }

    @Test fun colorsAreVivid() = colors.forEach { (n, c) -> assertTrue("$n %.2f".format(saturation(c)), saturation(c) >= 0.8f) }
    @Test fun andReadable() = colors.forEach { (n, c) -> val k = (bg.luminance() + 0.05f) / (c.luminance() + 0.05f); assertTrue("$n %.2f".format(k), k >= 3.5f) }
}
