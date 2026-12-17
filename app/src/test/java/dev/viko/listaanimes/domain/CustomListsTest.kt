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

    @Test fun renameKeepsPositionAndOtherLists() {
        assertEquals(listOf("A", "Novo", "C"), CustomLists.rename(listOf("A", "B", "C"), "B", " Novo "))
        assertEquals(listOf("X", "Novo"), CustomLists.renameIn(listOf("X", "B"), "B", "Novo"))
        // Obra fora da lista renomeada (ou ainda sem a informação): nada a reenviar.
        assertNull(CustomLists.renameIn(listOf("X"), "B", "Novo"))
        assertNull(CustomLists.renameIn(null, "B", "Novo"))
    }

    @Test fun membershipOnlyChangesWhenNeeded() {
        assertEquals(listOf("A", "B"), CustomLists.membership(listOf("A"), "B", inside = true))
        assertEquals(listOf("A"), CustomLists.membership(listOf("A", "B"), "B", inside = false))
        assertEquals(listOf("B"), CustomLists.membership(null, "B", inside = true))
        // Já está (ou já não está): nada a reenviar.
        assertNull(CustomLists.membership(listOf("B"), "B", inside = true))
        assertNull(CustomLists.membership(null, "B", inside = false))
    }

    @Test fun checksNewNames() {
        val existing = listOf("Favoritos", "Rever")
        assertEquals(CustomLists.NameProblem.BLANK, CustomLists.check("  ", existing))
        assertEquals(CustomLists.NameProblem.DUPLICATE, CustomLists.check("favoritos", existing))
        assertEquals(CustomLists.NameProblem.TOO_LONG, CustomLists.check("x".repeat(51), existing))
        assertNull(CustomLists.check("Comfort", existing))
        // Renomear só mudando maiúsculas não conta como repetido.
        assertNull(CustomLists.check("FAVORITOS", existing, except = "Favoritos"))
    }
}
