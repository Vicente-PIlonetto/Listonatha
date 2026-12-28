package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreviewPicksTest {
    private fun m(id: Int, romaji: String? = "R$id", english: String? = null, native: String? = null, adult: Boolean = false, cover: String? = "c") =
        Media(id = id, kind = MediaKind.ANIME, titleRomaji = romaji, titleEnglish = english, titleNative = native, isAdult = adult, coverMedium = cover)

    @Test fun scoredFirstAndNeverAdult() {
        val scores = mapOf(1 to 0, 2 to 90, 3 to 80, 4 to 0, 5 to 100)
        val all = listOf(m(1), m(2), m(3), m(4), m(5, adult = true), m(6, cover = null))
        assertEquals(listOf(2, 3, 4), PreviewPicks.titles(all, { it }, { if (it.id == 4) ListStatus.CURRENT else ListStatus.COMPLETED }, { scores[it.id] ?: 0 }).map { it.id })
    }

    @Test fun exampleHasThreeDifferentNames() {
        val all = listOf(m(1, "Bleach", "BLEACH", "ブリーチ"), m(2, "Shingeki no Kyojin", "Attack on Titan", "進撃の巨人"), m(3, "Kimetsu no Yaiba", null, "鬼滅の刃"))
        assertEquals(2, PreviewPicks.example(all)?.id)
        assertNull(PreviewPicks.example(emptyList()))
    }

    @Test fun rowGoesToTheNearestSlot() {
        assertEquals(0, CurationRules.slot(20f, 50f, 6))
        assertEquals(1, CurationRules.slot(30f, 50f, 6))
        assertEquals(5, CurationRules.slot(900f, 50f, 6))
        assertEquals(0, CurationRules.slot(-40f, 50f, 6))
    }
}
