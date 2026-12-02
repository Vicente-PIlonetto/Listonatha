package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetLayoutTest {
    private val below = 48f
    private fun usedH(g: WidgetLayout.Grid) = g.rows * (g.coverH + below)
    private fun usedW(g: WidgetLayout.Grid) = g.cols * (g.coverW + 6f)

    @Test fun tallWidgetIsFilled() {
        val g = WidgetLayout.pick(5, 360f, 304f, below)!!
        assertTrue("h ${usedH(g)}", usedH(g) >= 0.7f * 304f)
        assertTrue("w ${usedW(g)}", usedW(g) >= 0.9f * 360f)
    }

    @Test fun veryTallUsesTwoRows() = assertEquals(2, WidgetLayout.pick(6, 360f, 520f, below)!!.rows)

    @Test fun shortWidgetUsesOneRow() = assertEquals(1, WidgetLayout.pick(5, 360f, 124f, below)!!.rows)

    @Test fun coversStayCoverShaped() {
        listOf(124f, 200f, 304f, 500f).forEach { h ->
            val g = WidgetLayout.pick(4, 360f, h, below)!!
            val ratio = g.coverH / g.coverW
            assertTrue("h=$h ratio=$ratio", ratio in 1.24f..1.61f)
        }
    }

    @Test fun neverMoreThanAvailable() = assertTrue(WidgetLayout.pick(2, 360f, 304f, below)!!.count <= 2)
    @Test fun capsAtSix() = assertEquals(6, WidgetLayout.pick(9, 360f, 700f, below)!!.count)
    @Test fun emptyIsNull() = assertEquals(null, WidgetLayout.pick(0, 360f, 304f, below))
    @Test fun coversNotTiny() = assertTrue(WidgetLayout.pick(6, 250f, 160f, below)!!.coverW >= 56f)
}
