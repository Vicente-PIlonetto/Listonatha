package dev.viko.listaanimes.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HaloSizeTest {
    /** O traço da aba tem 2 dp: a imagem da luz não pode ter miolo maior que ele (virava uma caixa preta). */
    @Test fun thinShapesKeepTheirOwnSize() = assertEquals(6, haloInner(length = 6, radius = 6, pad = 70))

    @Test fun largeShapesShareOneStretchedImage() {
        assertEquals(haloInner(400, 6, 70), haloInner(900, 6, 70))
        assertTrue(haloInner(400, 6, 70) < 400)
    }

    /** A sombra do Android se espalha por uns 3 desvios (0,577 x raio + 0,5): menos que isso, a luz sai cortada em quadrado. */
    @Test fun lightIsNotCutAtTheEdge() = listOf(10, 28, 39, 56).forEach { assertTrue("blur $it", haloPad(it) >= 3 * (0.57735f * it + 0.5f)) }
}
