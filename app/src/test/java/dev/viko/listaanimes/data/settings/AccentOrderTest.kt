package dev.viko.listaanimes.data.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class AccentOrderTest {
    @Test fun goesAroundTheColorWheelAndEndsInTheNeutrals() = assertEquals(
        listOf("VERMELHO", "TERRACOTA", "AMBAR", "VERDE", "AZUL", "VYTRA", "ROXO", "ROSA", "BLEACH", "BRANCO"), Accent.byTone.map { it.name },
    )
    @Test fun noColorIsLost() = assertEquals(Accent.entries.toSet(), Accent.byTone.toSet())
}
