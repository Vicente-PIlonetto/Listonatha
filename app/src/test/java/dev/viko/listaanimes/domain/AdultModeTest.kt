package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdultModeTest {
    private val adult = Media(id = 1, kind = MediaKind.ANIME, isAdult = true)
    private val normal = Media(id = 2, kind = MediaKind.ANIME)

    @Test fun adultOffHidesEverywhere() {
        assertFalse(AdultMode.inRegular(adult, showAdult = false, hentaiTab = true))
        assertFalse(AdultMode.inHentaiTab(adult, showAdult = false, hentaiTab = true))
        assertEquals(false, AdultMode.regularFilter(false, true))
    }

    @Test fun tabOffKeepsOldMixedBehaviour() {
        assertTrue(AdultMode.inRegular(adult, showAdult = true, hentaiTab = false))
        assertFalse(AdultMode.inHentaiTab(adult, showAdult = true, hentaiTab = false))
        assertNull(AdultMode.regularFilter(true, false))
    }

    @Test fun tabOnMovesAdultOutOfRegularScreens() {
        assertFalse(AdultMode.inRegular(adult, showAdult = true, hentaiTab = true))
        assertTrue(AdultMode.inHentaiTab(adult, showAdult = true, hentaiTab = true))
        assertTrue(AdultMode.inRegular(normal, showAdult = true, hentaiTab = true))
        assertFalse(AdultMode.inHentaiTab(normal, showAdult = true, hentaiTab = true))
        assertEquals(false, AdultMode.regularFilter(true, true))
    }
}
