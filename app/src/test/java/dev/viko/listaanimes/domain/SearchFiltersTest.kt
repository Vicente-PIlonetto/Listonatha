package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchFiltersTest {
    private val f = SearchFilters(genres = setOf("Action"), formats = setOf("MOVIE"), hideOnList = true)

    @Test fun emptyHasNothingActive() = assertEquals(0, SearchFilters().activeCount)
    @Test fun countsActiveGroups() = assertEquals(3, f.activeCount)
    @Test fun sortChangeCounts() = assertEquals(1, SearchFilters(sort = SearchSort.SCORE).activeCount)

    @Test fun textUsesRelevanceFirst() = assertEquals(listOf("SEARCH_MATCH", "POPULARITY_DESC"), SearchFilters().sortKeys(hasText = true))
    @Test fun noTextFallsBackToPopularity() = assertEquals(listOf("POPULARITY_DESC"), SearchFilters().sortKeys(hasText = false))
    @Test fun chosenSortWins() = assertEquals(listOf("SCORE_DESC"), SearchFilters(sort = SearchSort.SCORE).sortKeys(hasText = true))

    @Test fun searchNeedsTwoLettersOrAFilter() {
        assertEquals(false, SearchFilters().canSearch("a"))
        assertEquals(true, SearchFilters().canSearch("ab"))
        assertEquals(true, f.canSearch(""))
    }

    @Test fun excludingCountsAndLabels() {
        val x = SearchFilters(excludedGenres = setOf("Ecchi"), excludedTags = setOf("Isekai"))
        assertEquals(2, x.activeCount)
        assertEquals(true, x.canSearch(""))
        assertEquals("sem Ecchi, Isekai", FilterHistory.label(x, excludedLabel = { "sem $it" }))
    }
    /** Histórico salvo pela beta 4 não tem os campos novos e continua abrindo. */
    @Test fun oldHistoryStillOpens() =
        assertEquals(listOf(SearchFilters(genres = setOf("Action"))), FilterHistory.decode("""[{"genres":["Action"]}]"""))
}
