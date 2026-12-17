package dev.viko.listaanimes.data.settings

import dev.viko.listaanimes.domain.Selo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LooksTest {
    @Test fun supporterThemesAreGated() {
        val free = Look.available(emptySet(), pokeAssets = true)
        assertFalse(Look.PLUS in free); assertFalse(Look.POKE in free)
        assertTrue(Look.PLUS in Look.available(setOf(Selo.APOIADOR), pokeAssets = true))
        assertTrue(Look.POKE in Look.available(setOf(Selo.APOIADOR_1), pokeAssets = true))
    }

    @Test fun pokeThemeNeedsTheSprites() {
        assertFalse(Look.POKE in Look.available(setOf(Selo.APOIADOR_1), pokeAssets = false))
    }

    @Test fun currentMatchesThemeAndAccent() {
        val s = Settings(theme = ThemeMode.OLED, accent = Accent.AZUL, materialYou = false, introPoke = false, loaderPoke = false, iconPoke = false)
        assertEquals(Look.NOITE, Look.current(s))
        assertNull(Look.current(s.copy(accent = Accent.VERDE)))
    }
}
