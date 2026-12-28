package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PostLanguageTest {
    @Test fun onlyTheWordsAreRead() = assertEquals(
        "Loved this episode so much!",
        PostLanguage.sample("@Amigo ~!**Loved** this!~ [episode](https://a.b/c) so much! img220(https://x.y/z.png) https://site.com <br>"),
    )

    /** Curto demais para saber o idioma: não oferece tradução. Em japonês e chinês, poucas letras já dizem muito. */
    @Test fun shortTextsAreLeftAlone() {
        assertNull(PostLanguage.sample("lol nice"))
        assertNull(PostLanguage.sample("img(https://x.y/z.png)"))
        assertEquals("とても面白い", PostLanguage.sample("とても面白い"))
    }

    @Test fun offersOnlyForeignText() {
        assertEquals("en", PostLanguage.source("en", "pt"))
        assertNull(PostLanguage.source("pt", "pt"))
        assertNull(PostLanguage.source("pt-BR", "pt"))
        assertNull("idioma não reconhecido", PostLanguage.source("und", "pt"))
        assertNull("japonês em letras latinas não tem tradutor", PostLanguage.source("ja-Latn", "pt"))
        assertEquals("zh", PostLanguage.source("zh", "en"))
    }
}
