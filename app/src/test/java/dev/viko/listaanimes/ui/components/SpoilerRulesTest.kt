package dev.viko.listaanimes.ui.components

import dev.viko.listaanimes.domain.ListStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpoilerRulesTest {
    @Test
    fun noteHiddenWhenTheyAreAhead() {
        assertTrue(SpoilerRules.note(ListStatus.CURRENT, 7, ListStatus.CURRENT, 301))
        assertTrue(SpoilerRules.note(ListStatus.CURRENT, 7, ListStatus.COMPLETED, 0))
        assertTrue(SpoilerRules.note(null, 0, ListStatus.CURRENT, 3))
    }

    @Test
    fun noteShownWhenIAmAheadOrDone() {
        assertFalse(SpoilerRules.note(ListStatus.CURRENT, 50, ListStatus.CURRENT, 20))
        assertFalse(SpoilerRules.note(ListStatus.COMPLETED, 366, ListStatus.COMPLETED, 366))
        assertFalse(SpoilerRules.note(ListStatus.REPEATING, 2, ListStatus.COMPLETED, 366))
    }

    @Test
    fun reviewHiddenOnlyWhileInMyListUnfinished() {
        assertTrue(SpoilerRules.review(ListStatus.CURRENT))
        assertTrue(SpoilerRules.review(ListStatus.PLANNING))
        assertFalse(SpoilerRules.review(ListStatus.COMPLETED))
        assertFalse(SpoilerRules.review(null))
    }
}
