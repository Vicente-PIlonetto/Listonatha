package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ComposeRulesTest {
    @Test fun marksGoAroundTheSelection() {
        assertEquals(Edit("um **dois** três", 5, 9), ComposeRules.wrap("um dois três", 3, 7, "**", "**"))
        assertEquals(Edit("~!!~", 2, 2), ComposeRules.wrap("", 0, 0, "~!", "!~"))
    }
    @Test fun selectionMayComeBackwards() = assertEquals(Edit("__oi__", 2, 4), ComposeRules.wrap("oi", 2, 0, "__", "__"))
    @Test fun imageGoesOnItsOwnLine() {
        assertEquals("img(https://a.b/c.png)\n", ComposeRules.image("", 0, "https://a.b/c.png").text)
        assertEquals("oi\nimg(https://a.b/c.png)\n", ComposeRules.image("oi", 2, "https://a.b/c.png").text)
        val e = ComposeRules.image("antes\ndepois", 6, "https://a.b/c.png")
        assertEquals("antes\nimg(https://a.b/c.png)\ndepois", e.text)
        assertEquals("depois", e.text.substring(e.start))
    }
    @Test fun threadNeedsWhatAniListAsksFor() {
        val body = "Um texto com tamanho"
        assertEquals(ThreadIssue.TITLE, ComposeRules.threadIssue("curto", body, setOf(1)))
        assertEquals(ThreadIssue.TITLE, ComposeRules.threadIssue("x".repeat(121), body, setOf(1)))
        assertEquals(ThreadIssue.BODY, ComposeRules.threadIssue("Um título bom", "  curto  ", setOf(1)))
        assertEquals(ThreadIssue.CATEGORY, ComposeRules.threadIssue("Um título bom", body, emptySet()))
        assertNull(ComposeRules.threadIssue("Um título bom", body, setOf(1)))
    }
    @Test fun onlyWebImagesAreAccepted() {
        assertEquals("https://a.b/c.png", ComposeRules.imageLink("  https://a.b/c.png "))
        listOf("", "a.b/c.png", "http://", "https://a.b/c d.png", "https://a.b/(1).png", "javascript:alert(1)", "file:///x.png").forEach { assertNull(it, ComposeRules.imageLink(it)) }
    }
    @Test fun hostAnswerIsOnlyTrustedWhenItIsALinkToTheHost() {
        assertEquals("https://files.catbox.moe/abc123.jpg", ComposeRules.hostLink("https://files.catbox.moe/abc123.jpg\n"))
        listOf(null, "", "Internal error", "https://outro.site/abc.jpg", "<html></html>").forEach { assertNull(ComposeRules.hostLink(it)) }
    }
}
