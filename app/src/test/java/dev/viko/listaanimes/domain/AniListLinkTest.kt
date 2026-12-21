package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AniListLinkTest {
    @Test fun anime() = assertEquals(AppLink.Media(21), AniListLink.parse("https", "anilist.co", listOf("anime", "21", "One-Piece")))
    @Test fun manga() = assertEquals(AppLink.Media(30013), AniListLink.parse("https", "anilist.co", listOf("manga", "30013")))
    @Test fun staff() = assertEquals(AppLink.Staff(95185), AniListLink.parse("https", "anilist.co", listOf("staff", "95185", "Kana-Hanazawa")))
    @Test fun character() = assertEquals(AppLink.Character(89), AniListLink.parse("https", "anilist.co", listOf("character", "89", "Shinji-Ikari")))
    @Test fun studio() = assertEquals(AppLink.Studio(18), AniListLink.parse("https", "anilist.co", listOf("studio", "18", "Toei-Animation")))
    @Test fun user() = assertEquals(AppLink.User("clips1806"), AniListLink.parse("https", "anilist.co", listOf("user", "clips1806", "animelist")))
    @Test fun wwwHost() = assertEquals(AppLink.Media(1), AniListLink.parse("https", "www.anilist.co", listOf("anime", "1")))
    @Test fun otherHost() = assertEquals(null, AniListLink.parse("https", "example.com", listOf("anime", "1")))
    @Test fun badId() = assertEquals(null, AniListLink.parse("https", "anilist.co", listOf("anime", "abc")))
    @Test fun activity() = assertEquals(AppLink.Activity(1217106628), AniListLink.parse("https", "anilist.co", listOf("activity", "1217106628")))
    @Test fun forumThread() = assertEquals(AppLink.Thread(5), AniListLink.parse("https", "anilist.co", listOf("forum", "thread", "5", "comment", "9")))
    @Test fun forumWithoutThread() = assertEquals(null, AniListLink.parse("https", "anilist.co", listOf("forum", "recent")))
    @Test fun unknownSection() = assertEquals(null, AniListLink.parse("https", "anilist.co", listOf("review", "95269")))
}
