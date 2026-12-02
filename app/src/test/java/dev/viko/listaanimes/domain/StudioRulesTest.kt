package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StudioRulesTest {
    private fun m(id: Int, year: Int? = null) = Media(id = id, kind = MediaKind.ANIME, startYear = year)
    private val items = listOf(m(1), m(2))

    @Test fun allKeepsEverything() = assertEquals(listOf(1, 2), StudioRules.filterByList(items, setOf(1), ListFilter.ALL).map { it.id })
    @Test fun onListKeepsOnlyListed() = assertEquals(listOf(1), StudioRules.filterByList(items, setOf(1), ListFilter.ON_LIST).map { it.id })
    @Test fun offListDropsListed() = assertEquals(listOf(2), StudioRules.filterByList(items, setOf(1), ListFilter.OFF_LIST).map { it.id })

    @Test fun groupsUnknownYearFirstThenNewest() {
        val g = StudioRules.groupByYear(listOf(m(1, 2020), m(2, null), m(3, 2026), m(4, 2020)))
        assertEquals(listOf(null, 2026, 2020), g.map { it.first })
        assertEquals(listOf(1, 4), g[2].second.map { it.id })
    }

    @Test fun seasonYearCountsWhenStartYearMissing() {
        val g = StudioRules.groupByYear(listOf(Media(id = 9, kind = MediaKind.ANIME, seasonYear = 2019)))
        assertEquals(listOf<Int?>(2019), g.map { it.first })
    }

    @Test fun loadsMoreWhileFilterShowsFewAndPagesRemain() {
        assertEquals(true, StudioRules.needsMore(shown = 0, hasNext = true))
        assertEquals(true, StudioRules.needsMore(shown = 14, hasNext = true))
        assertEquals(false, StudioRules.needsMore(shown = 15, hasNext = true))
        assertEquals(false, StudioRules.needsMore(shown = 0, hasNext = false))
    }
}
