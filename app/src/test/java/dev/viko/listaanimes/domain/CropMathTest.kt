package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CropMathTest {
    @Test fun frameFitsWidthForWideBanner() {
        val f = CropMath.frame(1000f, 2000f, 2f, 20f)
        assertEquals(960f, f.w, 0.01f); assertEquals(480f, f.h, 0.01f); assertEquals(20f, f.x, 0.01f)
    }

    @Test fun minScaleCoversTheFrame() {
        // Foto em pé num banner largo: a largura manda.
        assertEquals(0.5f, CropMath.minScale(2000f, 3000f, 1000f, 500f), 0.0001f)
    }

    @Test fun offsetCannotRevealEmptySpace() {
        val (x, y) = CropMath.clampOffset(999f, -999f, 1200f, 600f, 1000f, 500f)
        assertEquals(100f, x, 0.01f); assertEquals(-50f, y, 0.01f)
    }

    @Test fun centeredCropTakesTheMiddle() {
        val s = CropMath.sourceRect(2000, 3000, 0.5f, 0f, 0f, 1000f, 500f)
        assertEquals(CropMath.Src(0, 1000, 2000, 1000), s)
    }

    @Test fun movedRightShowsTheLeftSide() {
        val s = CropMath.sourceRect(2000, 2000, 1f, 500f, 0f, 1000f, 1000f)
        assertEquals(0, s.left)
    }
}
