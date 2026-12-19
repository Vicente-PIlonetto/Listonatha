package dev.viko.listaanimes.domain

import dev.viko.listaanimes.data.settings.Look
import dev.viko.listaanimes.data.settings.Settings
import org.junit.Assert.assertEquals
import org.junit.Test

class LooksBleachTest {
    private val bleach = Settings(theme = Look.BLEACH.theme, accent = Look.BLEACH.accent, introShikai = true, loaderPernida = true, iconOrihime = true)

    @Test fun bleachPackMatchesBleachLook() = assertEquals(Look.BLEACH, Look.current(bleach))
    @Test fun withoutShikaiItIsCustom() = assertEquals(null, Look.current(bleach.copy(introShikai = false)))
    @Test fun otherLooksNeedPackOff() = assertEquals(null, Look.current(bleach.copy(theme = Look.NOITE.theme, accent = Look.NOITE.accent)))
}
