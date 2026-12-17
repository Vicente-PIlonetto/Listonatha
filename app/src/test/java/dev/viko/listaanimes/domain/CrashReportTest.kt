package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashReportTest {
    private val info = CrashReport.Info("1.6.0-beta2", 16, "14", 34, "Xiaomi Redmi", "pt-BR", "LIGHT", "ROXO", "VyKTorCorher")

    @Test fun bodyHasDeviceThemeAndCrash() {
        val b = CrashReport.body(info, "java.lang.IllegalStateException: x", note = "trocando o tema")
        assertTrue(b.startsWith("trocando o tema"))
        assertTrue("App: 1.6.0-beta2 (16)" in b)
        assertTrue("Tema: LIGHT / ROXO" in b)
        assertTrue("--- crash ---\njava.lang.IllegalStateException: x" in b)
    }

    @Test fun manualReportWithoutCrash() {
        val b = CrashReport.body(info.copy(user = null), crash = null)
        assertFalse("--- crash ---" in b)
        assertFalse("AniList:" in b)
        assertEquals("Listonatha 1.6.0-beta2: relatório", CrashReport.subject("1.6.0-beta2", crashed = false))
    }

    @Test fun clipsHugeTexts() {
        val c = CrashReport.clip("x".repeat(40_000), max = 100)
        assertTrue(c.length < 200 && c.endsWith("(completo no anexo)"))
        assertEquals("curto", CrashReport.clip("curto"))
    }
}
