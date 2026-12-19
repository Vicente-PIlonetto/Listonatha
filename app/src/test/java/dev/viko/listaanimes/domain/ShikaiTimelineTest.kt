package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShikaiTimelineTest {
    private val T = ShikaiTimeline

    @Test fun framesFollow24FpsAndClamp() {
        assertEquals(0, T.frameAt(0))
        assertEquals(0, T.frameAt(41))
        assertEquals(1, T.frameAt(42))
        assertEquals(23, T.frameAt(999))
        assertEquals(24, T.frameAt(1000))
        assertEquals(71, T.frameAt(2999))
        assertEquals(71, T.frameAt(3000))
        assertEquals(71, T.frameAt(T.END_MS))
        assertEquals(0, T.frameAt(-5))
    }

    @Test fun posesChangeEveryTwoFrames() {
        assertEquals(0, T.pose(0)); assertEquals(0, T.pose(1)); assertEquals(1, T.pose(2)); assertEquals(35, T.pose(71))
    }

    @Test fun sheetChangesEveryHalfSecond() {
        // 0,5 s = 12 quadros: folha 1 até 499 ms, folha 2 a partir de 500 ms.
        assertEquals(1, T.sheet(T.frameAt(499)))
        assertEquals(2, T.sheet(T.frameAt(500)))
        assertEquals(6, T.sheet(T.frameAt(2500)))
        assertEquals((0 until 72).map { it / 12 + 1 }.distinct(), listOf(1, 2, 3, 4, 5, 6))
        assertEquals(0, T.cell(12)); assertEquals(11, T.cell(71))
    }

    @Test fun onlyCurrentAndNextSheetNeeded() {
        assertEquals(setOf(1, 2), T.neededSheets(0))
        assertEquals(setOf(3, 4), T.neededSheets(30))
        assertEquals(setOf(6), T.neededSheets(71))
    }

    @Test fun interpolatesBetweenKeysAndHoldsAtEnds() {
        assertEquals(82.22f, T.at(T.ENERGY, 0).s, 1e-4f)
        assertEquals(82.22f, T.at(T.ENERGY, 10).s, 1e-4f)
        val mid = T.at(T.ENERGY, 61) // entre 59 (107) e 64 (113)
        assertEquals(107f + (113f - 107f) * 2 / 5, mid.s, 1e-3f)
        assertEquals(135f, T.at(T.ENERGY, 71).s, 1e-4f)
        assertEquals(74f, T.at(T.CHARACTER, 50).s, 1e-4f)
    }

    @Test fun characterFadesWhileImpactCovers() {
        val k = T.at(T.CHARACTER, 60)
        assertEquals(1f, T.alpha(k, energy = false, n = 60), 1e-4f)
        assertEquals(0.5f, T.alpha(k, energy = false, n = 66), 1e-4f)
        assertEquals(0f, T.alpha(k, energy = false, n = 68), 1e-4f)
    }

    @Test fun impactGrowsToLongestSide() {
        val k = T.at(T.ENERGY, 70)
        // 1080 × 1920: com cobertura total usa o maior lado.
        assertEquals(Math.round(1920 * 135f / 100f).toFloat(), T.size(k, energy = true, n = 70, w = 1080f, h = 1920f), 0.5f)
        assertEquals(Math.round(1080 * 74f / 100f).toFloat(), T.size(T.at(T.CHARACTER, 0), energy = false, n = 0, w = 1080f, h = 1920f), 0.5f)
    }

    @Test fun pulsePeaksInTheMiddle() {
        assertEquals(0f, T.pulse(0), 1e-6f)
        assertEquals(1f, T.pulse(36), 1e-6f)
        assertTrue(T.pulse(70) < 1e-6f)
    }

    @Test fun nameShowsOverFinalBlue() {
        assertEquals(0f, T.nameAlpha(2900), 1e-6f)
        assertEquals(1f, T.nameAlpha(T.NAME_MS + T.NAME_FADE_MS), 1e-6f)
        assertTrue(T.END_MS - (T.NAME_MS + T.NAME_FADE_MS) >= 600)
    }
}
