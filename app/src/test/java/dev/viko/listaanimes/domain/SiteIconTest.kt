package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SiteIconTest {
    private val page = "https://www.site.example/busca?s=x"
    private fun icons(html: String) = SiteIcon.candidates(html, page)
    private val ico = "https://www.site.example/favicon.ico"

    @Test fun withoutATagFallsBackToFaviconIco() = assertEquals(listOf(ico), icons("<html></html>"))

    @Test fun biggestIconFirst() = assertEquals(
        listOf("https://www.site.example/192.png", "https://www.site.example/32.png", ico),
        icons("""<link rel="icon" sizes="32x32" href="/32.png"><link rel="icon" sizes="192x192" href="/192.png">"""),
    )

    @Test fun appleTouchIconBeatsAnIconWithoutSize() = assertEquals(
        listOf("https://cdn.example/a.png", "https://www.site.example/f.png", ico),
        icons("""<link rel="shortcut icon" href="/f.png"><link href='//cdn.example/a.png' rel='apple-touch-icon'>"""),
    )

    @Test fun svgAndOtherLinksAreIgnored() = assertEquals(
        listOf(ico),
        icons("""<link rel="icon" href="/i.svg"><link rel="mask-icon" href="/m.png"><link rel="stylesheet" href="/icon.css"><link rel="icon" href="data:image/png;base64,AA">"""),
    )

    @Test fun relativeAddressAndEntities() = assertEquals(
        listOf("https://www.site.example/img/i.png?a=1&b=2", ico),
        icons("""<LINK REL=icon HREF="img/i.png?a=1&amp;b=2">"""),
    )

    @Test fun sameAddressOnlyOnce() = assertEquals(listOf(ico), icons("""<link rel="icon" href="/favicon.ico">"""))
}
