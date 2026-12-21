package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class ConnectorsTest {
    private val ok = Connector("Site", "https://example.com/?s={título}")

    @Test fun fillsTitleEncoded() =
        assertEquals("https://example.com/?s=Sousou%20no%20Frieren%3A%202", ok.url("Sousou no Frieren: 2"))

    @Test fun acceptsEnglishMarker() =
        assertEquals("https://x.org/search/Bleach", Connectors.fill("https://x.org/search/{title}", "Bleach"))

    @Test fun validation() {
        assertEquals(null, Connectors.check(ok, emptyList()))
        assertEquals(Connectors.Problem.NO_MARKER, Connectors.check(ok.copy(template = "https://example.com/"), emptyList()))
        assertEquals(Connectors.Problem.NOT_HTTP, Connectors.check(ok.copy(template = "example.com/?s={title}"), emptyList()))
        assertEquals(Connectors.Problem.EMPTY_NAME, Connectors.check(ok.copy(name = " "), emptyList()))
        assertEquals(Connectors.Problem.NO_KIND, Connectors.check(ok.copy(anime = false, manga = false), emptyList()))
        assertEquals(Connectors.Problem.DUPLICATE, Connectors.check(ok, listOf(ok.copy(template = "https://b.com/{title}"))))
        assertEquals(null, Connectors.check(ok, listOf(ok), except = "site"))
    }

    @Test fun kindFilter() {
        assertEquals(false, ok.copy(manga = false).appliesTo(MediaKind.MANGA))
        assertEquals(true, ok.copy(manga = false).appliesTo(MediaKind.ANIME))
    }

    @Test fun hostForDisplay() = assertEquals("example.com", Connectors.host("https://www.example.com/?s={title}"))

    @Test fun candidatesDropPunctuationSeasonAndSubtitle() {
        val c = Connectors.candidates("Shingeki no Kyojin: The Final Season", "Attack on Titan Final Season", listOf("SnK", "進撃の巨人"))
        assertEquals("Shingeki no Kyojin: The Final Season", c.first())
        assert("Shingeki no Kyojin" in c) { c }
        assert("Attack on Titan" in c) { c }
        assert(c.none { it.contains("進撃") }) { c }
        assertEquals(c.size, c.map { it.lowercase() }.distinct().size)
    }

    @Test fun candidatesForSeitokai() {
        val c = Connectors.candidates("Seitokai ni mo Ana wa Aru!", "Even the Student Council Has Its Holes!", listOf("NamaAnaru"))
        assertEquals(listOf("Seitokai ni mo Ana wa Aru!", "Seitokai ni mo Ana wa Aru"), c.take(2))
        assert("Seitokai ni mo" in c) { c }
    }

    @Test fun baseKeepsNumbersThatArePartOfTheName() {
        assertEquals("Mob Psycho 100", Connectors.base("Mob Psycho 100 III"))
        assertEquals("Boku no Hero Academia", Connectors.base("Boku no Hero Academia 6"))
        assertEquals("Overlord", Connectors.base("Overlord IV"))
        assertEquals("Kimetsu no Yaiba", Connectors.base("Kimetsu no Yaiba: Yuukaku-hen"))
        assertEquals("Spy x Family", Connectors.base("Spy x Family Season 2"))
        assertEquals("Oshi no Ko", Connectors.base("Oshi no Ko 2nd Season"))
    }

    private val noHits = """<a href="https://site.to/">Início</a><a href="https://site.to/anime/one-piece/">One Piece</a>
        <a href="/generos/acao/">Ação</a><a href="https://outro.com/x">x</a>"""

    @Test fun detectsNewResultLinks() {
        val base = Connectors.links(noHits, "site.to")
        val hit = noHits + """<h3> <a href="https://site.to/anime/seitokai-ni-mo-ana-wa-aru/">Seitokai ni mo Ana wa Aru!</a></h3>"""
        assertEquals(true, Connectors.hasResults(hit, base, "site.to", "Seitokai ni mo Ana wa Aru!"))
        // Só o que já estava na página sem resultado (menu, populares) não conta.
        assertEquals(false, Connectors.hasResults(noHits, base, "site.to", "One Piece"))
        // Link novo sem a palavra do nome, ou para a própria busca, também não.
        assertEquals(false, Connectors.hasResults(noHits + """<a href="/anime/naruto/">Naruto</a>""", base, "site.to", "Seitokai"))
        assertEquals(false, Connectors.hasResults(noHits + """<a href="/search/Seitokai/page/2">2</a>""", base, "site.to", "Seitokai"))
    }

    @Test fun pagePathUsesSlug() {
        val page = "https://animesonlinecc.to/anime/{título}/"
        assertEquals(true, Connectors.usesSlug(page))
        assertEquals("https://animesonlinecc.to/anime/seitokai-ni-mo-ana-wa-aru/", Connectors.fill(page, "Seitokai ni mo Ana wa Aru!"))
        // Buscas continuam com o nome inteiro codificado.
        assertEquals(false, Connectors.usesSlug("https://site.to/search/{título}"))
        assertEquals(false, Connectors.usesSlug("https://site.to/busca?q={título}"))
        assertEquals(false, Connectors.usesSlug("https://site.to/?s={title}"))
        assertEquals("https://site.to/search/Aru%21", Connectors.fill("https://site.to/search/{título}", "Aru!"))
        assertEquals("sao-joao-cia", Connectors.slug("São João & Cia."))
    }

    @Test fun fallbacksAreTheSiteCommonSearches() =
        assertEquals(listOf("https://site.to/?s={título}", "https://site.to/search/{título}"), Connectors.fallbacks("https://site.to/anime/{título}"))

    private val hentaiWork = Media(id = 9, kind = MediaKind.ANIME, genres = listOf("Hentai"), isAdult = true)
    private val ecchi = Media(id = 8, kind = MediaKind.ANIME, genres = listOf("Ecchi"), isAdult = false)

    @Test fun hentaiWorksOnlyUseHentaiConnectorsWithTabOn() {
        val animeOnly = Connector("A", "https://a.com/?s={título}")
        val h = Connector("H", "https://h.com/?s={título}", anime = false, manga = false, hentai = true)
        assertFalse(animeOnly.appliesTo(hentaiWork, hentaiOn = true))
        assertTrue(h.appliesTo(hentaiWork, hentaiOn = true))
        assertFalse(h.appliesTo(hentaiWork, hentaiOn = false))
        assertTrue(animeOnly.appliesTo(ecchi, hentaiOn = true))
        assertFalse(h.appliesTo(ecchi, hentaiOn = true))
    }

    @Test fun hentaiOnlyConnectorIsValid() =
        assertEquals(null, Connectors.check(Connector("H", "https://h.com/?s={título}", anime = false, manga = false, hentai = true), emptyList()))
}
