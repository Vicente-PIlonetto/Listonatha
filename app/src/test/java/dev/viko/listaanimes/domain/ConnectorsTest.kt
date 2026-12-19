package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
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
}
