package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TriFilterTest {
    @Test fun tapsGoIncludeExcludeOff() {
        val a = TriFilter().tap("Isekai")
        assertEquals(TriFilter(include = setOf("Isekai")), a)
        val b = a.tap("Isekai")
        assertEquals(TriFilter(exclude = setOf("Isekai")), b)
        assertEquals(TriFilter(), b.tap("Isekai"))
    }
    @Test fun includeNeedsEveryValue() {
        val f = TriFilter(include = setOf("School", "Magic"))
        assertEquals(true, f.accepts(listOf("Magic", "School", "Urban")))
        assertEquals(false, f.accepts(listOf("Magic")))
    }
    @Test fun excludeDropsAnyValue() = assertEquals(false, TriFilter(exclude = setOf("Isekai", "Urban")).accepts(listOf("Magic", "Urban")))
    @Test fun emptyAcceptsAll() = assertEquals(true, TriFilter().accepts(emptyList()))
}
