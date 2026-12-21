package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SakanadeTest {
    @Test fun tiraALinhaDoShikaiEMantemORestante() {
        val desc = "__Height:__ 176 cm (5'9\")\n__Shikai:__ Sakanade\n\nShinji Hirako is the former captain."
        val (shikai, rest) = Sakanade.split(desc)!!
        assertEquals("Sakanade", shikai)
        assertEquals("__Height:__ 176 cm (5'9\")\n\nShinji Hirako is the former captain.", rest)
    }

    @Test fun shikaiNaPrimeiraLinha() {
        val (shikai, rest) = Sakanade.split("__Shikai:__ Sakanade  \nTexto.")!!
        assertEquals("Sakanade", shikai)
        assertEquals("Texto.", rest)
    }

    @Test fun semCampoNaoHaOvo() {
        assertNull(Sakanade.split("Shinji Hirako is the former captain. His Shikai: Sakanade."))
        assertNull(Sakanade.split(""))
    }
}
