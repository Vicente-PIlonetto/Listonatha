package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class IconRulesTest {
    @Test fun cclWhenWantedAndEarlyAdopter() = assertEquals(true, IconRules.useCcl(wantsCcl = true, earlyAdopter = true))
    @Test fun colorWhenNotEarlyAdopter() = assertEquals(false, IconRules.useCcl(wantsCcl = true, earlyAdopter = false))
    @Test fun colorWhenNotWanted() = assertEquals(false, IconRules.useCcl(wantsCcl = false, earlyAdopter = null))
    @Test fun undecidedWhileSelosUnknown() = assertEquals(null, IconRules.useCcl(wantsCcl = true, earlyAdopter = null))

    @Test fun mimiIsDefaultForNewInstalls() = assertEquals(true, IconRules.useMimi(choice = null, pickedColor = false))
    @Test fun pickedColorKeepsColorIcon() = assertEquals(false, IconRules.useMimi(choice = null, pickedColor = true))
    @Test fun explicitChoiceWins() {
        assertEquals(false, IconRules.useMimi(choice = false, pickedColor = false))
        assertEquals(true, IconRules.useMimi(choice = true, pickedColor = true))
    }
}
