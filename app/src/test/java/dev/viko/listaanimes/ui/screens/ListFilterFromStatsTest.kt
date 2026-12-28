package dev.viko.listaanimes.ui.screens

import dev.viko.listaanimes.data.db.EntryWithMedia
import dev.viko.listaanimes.domain.ListEntry
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.StatsGroup
import dev.viko.listaanimes.domain.TitleLanguage
import dev.viko.listaanimes.domain.TriFilter
import dev.viko.listaanimes.domain.score.ScoreSystem
import org.junit.Assert.assertEquals
import org.junit.Test

class ListFilterFromStatsTest {
    private fun row(id: Int, status: ListStatus, tags: List<String>, genres: List<String> = emptyList(), format: String = "TV", adult: Boolean = false) = EntryWithMedia(
        ListEntry(mediaId = id, kind = MediaKind.ANIME, status = status),
        Media(id = id, kind = MediaKind.ANIME, titleRomaji = "T$id", format = format, genres = genres, tags = tags, isAdult = adult), null,
    )
    private val rows = listOf(
        row(1, ListStatus.COMPLETED, listOf("Isekai", "Magic"), listOf("Drama")),
        row(2, ListStatus.PLANNING, listOf("Isekai"), listOf("Drama")),
        row(3, ListStatus.CURRENT, listOf("Isekai"), format = "MOVIE", adult = true),
        row(4, ListStatus.COMPLETED, listOf("School")),
    )
    private fun ids(f: ListFilter) = ListLogic.apply(rows, f, "", TitleLanguage.ROMAJI).map { it.entry.mediaId }

    @Test fun tagArrivesActiveInTheFilter() = assertEquals(TriFilter(setOf("Isekai")), ListFilter.from(StatsGroup(StatsGroup.Type.TAG, "Isekai"))!!.tags)

    @Test fun opensExactlyWhatTheBarCounted() {
        for (adult in listOf(null, true, false)) for ((type, value) in listOf(
            StatsGroup.Type.TAG to "Isekai", StatsGroup.Type.GENRE to "Drama", StatsGroup.Type.FORMAT to "TV", StatsGroup.Type.STATUS to "COMPLETED",
        )) {
            val g = StatsGroup(type, value, adult)
            assertEquals("$type $adult", rows.filter { g.matches(it.entry, it.media!!) }.map { it.entry.mediaId }, ids(ListFilter.from(g)!!))
        }
    }

    @Test fun theTotalOpensEverythingOfThatTab() {
        assertEquals(listOf(3), ids(ListFilter.from(StatsGroup(StatsGroup.Type.ALL, "", adult = true))!!))
        assertEquals(listOf(1, 2, 4), ids(ListFilter.from(StatsGroup(StatsGroup.Type.ALL, "", adult = false))!!))
        assertEquals(ListFilter(), ListFilter.from(StatsGroup(StatsGroup.Type.ALL, "")))
        assertEquals(StatsGroup(StatsGroup.Type.ALL, "", true), StatsGroup.decode(StatsGroup(StatsGroup.Type.ALL, "", true).encode()))
    }

    @Test fun anotherTagNarrowsTheSameList() {
        val f = ListFilter.from(StatsGroup(StatsGroup.Type.TAG, "Isekai"))!!
        assertEquals(listOf(1), ids(f.copy(tags = f.tags.tap("Magic"))))
    }

    @Test fun scoreAndLengthStayAsGroups() {
        assertEquals(null, ListFilter.from(StatsGroup.score(ScoreSystem.STARS_5, 4)))
        assertEquals(null, ListFilter.from(StatsGroup(StatsGroup.Type.LENGTH, "7-16")))
    }
}
