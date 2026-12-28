package dev.viko.listaanimes.data.repo

import org.junit.Assert.assertEquals
import org.junit.Test

class StreamGroupsTest {
    private fun link(site: String, url: String, notes: String? = null, language: String? = null) = StreamLink(site, url, language, null, null, notes)

    @Test fun oneRowPerService() {
        val g = streamGroups(listOf(link("Max", "a", "Dub"), link("Netflix", "n"), link("Max", "b", "Sub")))
        assertEquals(listOf("Max" to 2, "Netflix" to 1), g.map { it.site to it.options.size })
        assertEquals(listOf("Dub", "Sub"), g[0].options.map { it.notes })
    }

    @Test fun sameAddressCountsOnce() = assertEquals(1, streamGroups(listOf(link("Max", "a"), link("Max", "a", "Sub"))).single().options.size)

    /** Sem nada que diferencie, os links ganham número: nenhum some. */
    @Test fun optionsNeverShareAName() {
        assertEquals(listOf("Dublado", "Legendado"), streamLabels(listOf(link("Max", "a", "Dub"), link("Max", "b", "Sub"))) { it })
        assertEquals(listOf("Link 1", "Link 2"), streamLabels(listOf(link("Max", "a"), link("Max", "b"))) { it })
        assertEquals(listOf("Dublado 1", "Dublado 2"), streamLabels(listOf(link("Max", "a", "Dub"), link("Max", "b", "dub"))) { it })
        assertEquals(listOf("English · Season 1", "English · Season 2"), streamLabels(listOf(link("X", "a", "Season 1", "English"), link("X", "b", "Season 2", "English"))) { it })
    }
}
