package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseNotesTest {
    @Test fun unmarkedNotesArePortuguese() {
        val n = ReleaseNotes.pick("## Novidades\n- Busca nova", "en")
        assertEquals("pt-BR", n.lang)
        assertEquals("## Novidades\n- Busca nova", n.text)
    }

    @Test fun picksSectionForAppLanguage() {
        val body = "<!-- lang:pt-BR -->\nNovidades\n<!-- lang:en -->\nWhat's new"
        assertEquals(ReleaseNotes.Notes("en", "What's new"), ReleaseNotes.pick(body, "en"))
        assertEquals(ReleaseNotes.Notes("pt-BR", "Novidades"), ReleaseNotes.pick(body, "pt-BR"))
    }

    @Test fun missingLanguageFallsBackToEnglishSection() {
        val body = "<!-- lang:pt-BR -->\nNovidades\n<!-- lang:en -->\nWhat's new"
        assertEquals(ReleaseNotes.Notes("en", "What's new"), ReleaseNotes.pick(body, "ja"))
    }

    @Test fun hashLineIsHidden() {
        val n = ReleaseNotes.pick("Novidades\n\nSHA-256: abc123\n", "pt-BR")
        assertEquals("Novidades", n.text)
    }
}
