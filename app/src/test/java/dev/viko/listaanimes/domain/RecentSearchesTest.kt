package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentSearchesTest {
    @Test fun newestFirst() = assertEquals(listOf("b", "a").map { "$it$it" }, RecentSearches.push(listOf("aa"), "bb"))
    @Test fun dedupeIgnoringCase() = assertEquals(listOf("One Piece", "bleach"), RecentSearches.push(listOf("bleach", "one piece"), "One Piece"))
    @Test fun trims() = assertEquals(listOf("naruto"), RecentSearches.push(emptyList(), "  naruto "))
    @Test fun ignoresShort() = assertEquals(listOf("bleach"), RecentSearches.push(listOf("bleach"), "a"))
    @Test fun keepsEight() = assertEquals(8, RecentSearches.push((1..8).map { "q$it" }, "novo").size)
    @Test fun dropsOldest() = assertEquals("novo", RecentSearches.push((1..8).map { "q$it" }, "novo").first())
}
