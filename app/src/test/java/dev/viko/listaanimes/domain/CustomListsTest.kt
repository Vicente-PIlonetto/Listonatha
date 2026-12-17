package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CustomListsTest {
    @Test fun readsOnlyEnabledNamesFromAniList() {
        val raw = listOf(mapOf("name" to "Favoritos", "enabled" to true), mapOf("name" to "Rever", "enabled" to false))
        assertEquals(listOf("Favoritos"), CustomLists.fromApi(raw))
    }

    @Test fun unknownWhenAniListSentNothing() {
        assertNull(CustomLists.fromApi(null))
    }

    @Test fun entryWithoutInfoSendsNothing() {
        // Antes da primeira sincronização com esta versão: não mexe nas listas que a pessoa já tem no AniList.
        val e = ListEntry(mediaId = 1, kind = MediaKind.ANIME, status = ListStatus.CURRENT)
        assertNull(EntryPatch.of(e).customLists)
        assertEquals(listOf("A", "B"), EntryPatch.of(e.withCustomLists(listOf("A", "B", "A"))).customLists)
    }
}
