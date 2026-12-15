package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/** Filtros recentes da busca: os 8 últimos, sem repetir, mais novo primeiro. */
class FilterHistoryTest {
    private fun f(vararg genres: String) = SearchFilters(genres = genres.toSet())

    @Test fun newestFirst() {
        assertEquals(listOf(f("Romance"), f("Action")), FilterHistory.push(listOf(f("Action")), f("Romance")))
    }

    @Test fun dedupes() {
        assertEquals(listOf(f("Action"), f("Romance")), FilterHistory.push(listOf(f("Romance"), f("Action")), f("Action")))
    }

    @Test fun keepsEight() {
        val list = (1..8).map { f("G$it") }
        val r = FilterHistory.push(list, f("Nova"))
        assertEquals(8, r.size)
        assertEquals(f("Nova"), r.first())
        assertEquals(f("G7"), r.last())
    }

    @Test fun ignoresEmpty() {
        assertEquals(listOf(f("Action")), FilterHistory.push(listOf(f("Action")), SearchFilters()))
    }

    @Test fun labelFormat() {
        val filters = SearchFilters(sort = SearchSort.POPULARITY, formats = setOf("TV"), genres = setOf("Action", "Romance"))
        assertEquals("Action + Romance · TV · Pop", FilterHistory.label(filters, sortLabel = { "Pop" }))
    }

    @Test fun labelSkipsRelevanceAndShowsHidden() {
        assertEquals("Drama · fora", FilterHistory.label(SearchFilters(genres = setOf("Drama"), hideOnList = true), sortLabel = { "x" }, hiddenLabel = "fora"))
    }

    @Test fun roundTripsThroughText() {
        val list = listOf(SearchFilters(sort = SearchSort.SCORE, formats = setOf("MOVIE"), tags = setOf("Iyashikei"), hideOnList = true), f("Action"))
        assertEquals(list, FilterHistory.decode(FilterHistory.encode(list)))
    }

    @Test fun badTextIsEmpty() {
        assertEquals(emptyList<SearchFilters>(), FilterHistory.decode("lixo"))
        assertEquals(emptyList<SearchFilters>(), FilterHistory.decode(null))
    }
}
