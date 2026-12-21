package dev.viko.listaanimes.domain.recap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RecapPeriodTest {
    @Test fun dezembroMostraOAnoCorrente() = assertEquals(2026, RecapPeriod.defaultYear(LocalDate.of(2026, 12, 21)))
    @Test fun depoisDaViradaMostraOAnoQuePassou() {
        assertEquals(2026, RecapPeriod.defaultYear(LocalDate.of(2027, 1, 2)))
        assertEquals(2026, RecapPeriod.defaultYear(LocalDate.of(2027, 11, 30)))
    }
    @Test fun anoAbertoAte31() {
        assertTrue(RecapPeriod.isOpen(2026, LocalDate.of(2026, 12, 31)))
        assertFalse(RecapPeriod.isOpen(2026, LocalDate.of(2027, 1, 1)))
    }
    @Test fun dadosAteNuncaPassamDoAno() {
        assertEquals(LocalDate.of(2026, 12, 21), RecapPeriod.dataUntil(2026, LocalDate.of(2026, 12, 21)))
        assertEquals(LocalDate.of(2026, 12, 31), RecapPeriod.dataUntil(2026, LocalDate.of(2027, 1, 5)))
    }

    @Test fun `atalho aparece de dezembro a 10 de janeiro`() {
        assertTrue(RecapPeriod.inSeason(LocalDate.of(2026, 12, 1)))
        assertTrue(RecapPeriod.inSeason(LocalDate.of(2026, 12, 31)))
        assertTrue(RecapPeriod.inSeason(LocalDate.of(2027, 1, 10)))
        assertFalse(RecapPeriod.inSeason(LocalDate.of(2027, 1, 11)))
        assertFalse(RecapPeriod.inSeason(LocalDate.of(2027, 6, 15)))
        assertFalse(RecapPeriod.inSeason(LocalDate.of(2027, 11, 30)))
    }
}
