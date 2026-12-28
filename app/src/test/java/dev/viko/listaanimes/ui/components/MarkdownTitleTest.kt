package dev.viko.listaanimes.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownTitleTest {
    /** Como no site: o link de uma obra sozinho na linha vira um cartão. */
    @Test fun linkAloneIsATitleCard() {
        val url = "https://anilist.co/anime/98460/DEVILMAN-crybaby/"
        assertEquals(listOf(MdBlock.Paragraph("olha esse"), MdBlock.Title(98460, url)), MarkdownParser.parse("olha esse\n$url"))
        assertEquals(listOf(MdBlock.Title(30013, "https://anilist.co/manga/30013")), MarkdownParser.parse("https://anilist.co/manga/30013"))
        assertEquals(listOf(MdBlock.Title(1, "https://anilist.co/anime/1")), MarkdownParser.parse("[Cowboy Bebop](https://anilist.co/anime/1)"))
    }

    @Test fun linkInsideASentenceStaysALink() {
        val text = "vi https://anilist.co/anime/1 ontem"
        assertEquals(listOf(MdBlock.Paragraph(text)), MarkdownParser.parse(text))
        val other = "https://anilist.co/character/1"
        assertEquals(listOf(MdBlock.Paragraph(other)), MarkdownParser.parse(other))
    }
}
