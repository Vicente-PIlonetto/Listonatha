package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StaffLinksTest {
    @Test fun findsMarkdownAndBareLinksInOrder() {
        val d = "__Twitter:__ [@kana](https://twitter.com/kana_staff)\nBlog: https://ameblo.jp/kana/. Also [YT](https://www.youtube.com/@kana)"
        val l = StaffLinks.extract(d)
        assertEquals(listOf("X", "Ameba", "YouTube"), l.map { it.site.name })
        assertEquals("https://ameblo.jp/kana/", l[1].url)
    }

    @Test fun xAndTwitterAreTheSameApp() {
        assertEquals("com.twitter.android", StaffLinks.site("https://x.com/abc").pkg)
        assertEquals("com.twitter.android", StaffLinks.site("https://mobile.twitter.com/abc").pkg)
    }

    @Test fun unknownSiteShowsItsHost() {
        val s = StaffLinks.site("https://www.example.co.jp/profile")
        assertEquals("example.co.jp", s.name)
        assertEquals(null, s.pkg)
    }

    @Test fun repeatedLinksAppearOnce() =
        assertEquals(1, StaffLinks.extract("https://instagram.com/a https://instagram.com/a/").size)
}
