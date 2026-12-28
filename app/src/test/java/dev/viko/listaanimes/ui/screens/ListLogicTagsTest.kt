package dev.viko.listaanimes.ui.screens

import dev.viko.listaanimes.data.db.EntryWithMedia
import dev.viko.listaanimes.domain.ListEntry
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.TitleLanguage
import dev.viko.listaanimes.domain.TriFilter
import org.junit.Assert.assertEquals
import org.junit.Test

class ListLogicTagsTest {
    private fun row(id: Int, genres: List<String>, tags: List<String>) = EntryWithMedia(
        ListEntry(mediaId = id, kind = MediaKind.ANIME, status = ListStatus.CURRENT),
        Media(id = id, kind = MediaKind.ANIME, titleRomaji = "T$id", genres = genres, tags = tags), null,
    )
    private val rows = listOf(
        row(1, listOf("Comedy"), listOf("School", "Iyashikei")),
        row(2, listOf("Comedy"), listOf("School")),
        row(3, listOf("Drama"), listOf("School", "Isekai")),
    )
    private fun ids(f: ListFilter) = ListLogic.apply(rows, f, "", TitleLanguage.ROMAJI).map { it.entry.mediaId }

    @Test fun everyIncludedTagIsRequired() = assertEquals(listOf(1), ids(ListFilter(tags = TriFilter(setOf("School", "Iyashikei")))))
    @Test fun oneExcludedTagHidesTheTitle() = assertEquals(listOf(1, 2), ids(ListFilter(tags = TriFilter(exclude = setOf("Isekai")))))
    @Test fun tagsCombineWithGenres() = assertEquals(listOf(2), ids(ListFilter(genres = TriFilter(setOf("Comedy")), tags = TriFilter(setOf("School"), setOf("Iyashikei")))))
    @Test fun noFilterKeepsAll() = assertEquals(listOf(1, 2, 3), ids(ListFilter()))
}
