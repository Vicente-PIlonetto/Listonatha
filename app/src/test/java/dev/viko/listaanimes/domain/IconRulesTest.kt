package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class IconRulesTest {
    @Test fun cclWhenWantedAndEarlyAdopter() = assertEquals(true, IconRules.useCcl(wantsCcl = true, earlyAdopter = true))
    @Test fun colorWhenNotEarlyAdopter() = assertEquals(false, IconRules.useCcl(wantsCcl = true, earlyAdopter = false))
    @Test fun colorWhenNotWanted() = assertEquals(false, IconRules.useCcl(wantsCcl = false, earlyAdopter = null))
    @Test fun undecidedWhileSelosUnknown() = assertEquals(null, IconRules.useCcl(wantsCcl = true, earlyAdopter = null))
}
