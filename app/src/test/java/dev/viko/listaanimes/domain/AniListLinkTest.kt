package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AniListLinkTest {
    @Test fun anime() = assertEquals(AppLink.Media(21), AniListLink.parse("https", "anilist.co", listOf("anime", "21", "One-Piece")))
    @Test fun manga() = assertEquals(AppLink.Media(30013), AniListLink.parse("https", "anilist.co", listOf("manga", "30013")))
    @Test fun character() = assertEquals(AppLink.Character(89), AniListLink.parse("https", "anilist.co", listOf("character", "89", "Shinji-Ikari")))
    @Test fun studio() = assertEquals(AppLink.Studio(18), AniListLink.parse("https", "anilist.co", listOf("studio", "18", "Toei-Animation")))
    @Test fun user() = assertEquals(AppLink.User("clips1806"), AniListLink.parse("https", "anilist.co", listOf("user", "clips1806", "animelist")))
    @Test fun wwwHost() = assertEquals(AppLink.Media(1), AniListLink.parse("https", "www.anilist.co", listOf("anime", "1")))
    @Test fun otherHost() = assertEquals(null, AniListLink.parse("https", "example.com", listOf("anime", "1")))
    @Test fun badId() = assertEquals(null, AniListLink.parse("https", "anilist.co", listOf("anime", "abc")))
    @Test fun unknownSection() = assertEquals(null, AniListLink.parse("https", "anilist.co", listOf("forum", "thread", "5")))
}
