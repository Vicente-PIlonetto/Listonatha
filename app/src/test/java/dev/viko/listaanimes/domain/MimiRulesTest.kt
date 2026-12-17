package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A Mimi aparece de vez em quando (20%) e, depois de fugir, não volta naquela tela até reabrir o app. */
class MimiRulesTest {
    @Test fun appearsAtTwentyPercent() {
        assertTrue(MimiRules { 0.04 }.shouldAppear("a"))
        assertFalse(MimiRules { 0.06 }.shouldAppear("a"))
    }

    @Test fun decisionIsStablePerScreen() {
        var r = 0.01
        val rules = MimiRules { r }
        assertTrue(rules.shouldAppear("a"))
        r = 0.9
        assertTrue(rules.shouldAppear("a"))
        assertFalse(rules.shouldAppear("b"))
    }

    @Test fun neverReturnsAfterRunningAway() {
        val rules = MimiRules { 0.0 }
        rules.ranAway("a")
        assertFalse(rules.shouldAppear("a"))
        assertTrue(rules.shouldAppear("b"))
    }

    /** Desligada nas configurações: nunca aparece de surpresa, mesmo com o sorteio a favor. */
    @Test fun disabledNeverAppears() {
        val rules = MimiRules(random = { 0.0 })
        assertEquals(false, rules.shouldAppear("x", enabled = false))
        assertEquals(true, rules.shouldAppear("x", enabled = true))
    }
}
