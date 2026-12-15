package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PerksTest {
    @Test fun perksFollowSelos() {
        assertEquals(setOf(Selo.APOIADOR), Perks.of(setOf(Selo.APOIADOR), "alguem"))
        assertEquals(emptySet<Selo>(), Perks.of(emptySet(), "alguem"))
    }

    /** A conta do desenvolvedor testa tudo o que apoiadores e early adopters têm, sem ganhar o selo no perfil. */
    @Test fun developerHasEveryPerk() {
        assertEquals(Selo.entries.toSet(), Perks.of(emptySet(), "VyKTorCorher"))
        assertEquals(Selo.entries.toSet(), Perks.of(emptySet(), "vyktorcorher"))
    }

    @Test fun noAccountNoPerks() {
        assertEquals(emptySet<Selo>(), Perks.of(emptySet(), null))
    }
}
