package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurationTest {
    private fun item(id: Int, kind: MediaKind = MediaKind.ANIME) = CuratedItem(id, kind, titleRomaji = "T$id")
    private fun list(vararg ids: Int) = CuratedList("l", "Lista", items = ids.map { item(it) })

    @Test fun criarCortaTituloEDescricao() {
        val c = CurationRules.create(Curation(), "a", "  " + "x".repeat(200) + " ", " desc ", now = 10)
        assertEquals(CurationRules.TITLE_MAX, c.lists[0].title.length)
        assertEquals("desc", c.lists[0].description)
        assertEquals(10, c.lists[0].createdAt)
    }

    @Test fun misturaAnimeEMangaSemRepetir() {
        var l = list(1)
        l = CurationRules.add(l, item(2, MediaKind.MANGA))
        l = CurationRules.setNote(l, 1, "abertura")
        l = CurationRules.add(l, item(1).copy(titleRomaji = "Novo"))
        assertEquals(listOf(1, 2), l.items.map { it.mediaId })
        assertEquals("abertura", l.items[0].note) // retrato atualizado sem perder a nota
        assertEquals("Novo", l.items[0].titleRomaji)
        assertEquals(MediaKind.MANGA, l.items[1].kind)
    }

    @Test fun moverParaFrenteEParaTras() {
        assertEquals(listOf(3, 1, 2), CurationRules.move(list(1, 2, 3), 2, 0).items.map { it.mediaId })
        assertEquals(listOf(2, 3, 1), CurationRules.move(list(1, 2, 3), 0, 2).items.map { it.mediaId })
        assertEquals(listOf(1, 2, 3), CurationRules.move(list(1, 2, 3), 0, 5).items.map { it.mediaId })
    }

    @Test fun numeracaoSoComRanking() {
        val l = list(7, 8, 9)
        assertNull(CurationRules.rank(l, 0))
        val r = l.copy(ranked = true)
        assertEquals(listOf(1, 2, 3), r.items.indices.map { CurationRules.rank(r, it) })
        assertEquals(listOf(1, 2, 3), CurationRules.move(r, 2, 0).items.indices.map { CurationRules.rank(r, it) })
    }

    @Test fun progressoConcluidas() = assertEquals(2 to 3, CurationRules.progress(list(1, 2, 3), setOf(1, 3, 99)))

    @Test fun removerEApagar() {
        assertEquals(listOf(1, 3), CurationRules.remove(list(1, 2, 3), 2).items.map { it.mediaId })
        val c = Curation(lists = listOf(list(1), CuratedList("b", "B")))
        assertEquals(listOf("b"), CurationRules.delete(c, "l").lists.map { it.id })
    }

    @Test fun idaEVoltaPeloJson() {
        val c = Curation(
            lists = listOf(CurationRules.setNote(list(1, 2).copy(ranked = true, description = "d", cover = ListCover(url = "u", mediaId = 2)), 2, "nota")),
            customListCovers = mapOf(CurationRules.customListKey(MediaKind.MANGA, "Favs") to ListCover(galleryFile = "f.jpg")),
        )
        assertEquals(c, CurationRules.decode(CurationRules.encode(c)))
    }

    @Test fun textoQuebradoViraVazio() {
        assertTrue(CurationRules.decode("{ nada").lists.isEmpty())
        assertTrue(CurationRules.decode(null).lists.isEmpty())
    }

    // ---------- Arrastar para reordenar ----------

    private fun slots(vararg sizes: Int): List<DragSlot> { var y = 0; return sizes.mapIndexed { i, h -> DragSlot(i, y, h).also { y += h } } }

    @Test fun dragStaysUntilHalfOfTheNeighbour() = assertEquals(2, CurationRules.dragTarget(slots(100, 100, 100, 100), from = 2, top = 160f, size = 100))
    @Test fun dragUpCrossesSeveralPositionsAtOnce() = assertEquals(0, CurationRules.dragTarget(slots(100, 100, 100, 100), from = 3, top = 10f, size = 100))
    @Test fun dragDownCrossesSeveralPositionsAtOnce() = assertEquals(3, CurationRules.dragTarget(slots(100, 100, 100, 100), from = 0, top = 260f, size = 100))
    @Test fun dragPastTheEndsStopsAtTheEnds() {
        assertEquals(0, CurationRules.dragTarget(slots(100, 100, 100), from = 1, top = -900f, size = 100))
        assertEquals(2, CurationRules.dragTarget(slots(100, 100, 100), from = 1, top = 900f, size = 100))
    }
    @Test fun dragWithOneItemStays() = assertEquals(0, CurationRules.dragTarget(slots(100), from = 0, top = 500f, size = 100))
    /** Linha baixa passando por uma alta: depois de trocar, a mesma posição do dedo não pode trocar de volta. */
    @Test fun dragDoesNotFlickerBetweenDifferentHeights() {
        val top = 130f
        assertEquals(1, CurationRules.dragTarget(slots(80, 240), from = 0, top = top, size = 80))
        assertEquals(1, CurationRules.dragTarget(slots(240, 80), from = 1, top = top, size = 80))
    }

    /** Adicionar obras: as da pessoa vêm antes, sem repetir as que o AniList também achou. */
    @Test fun candidatesPutMyTitlesFirst() {
        fun m(id: Int, romaji: String, english: String? = null) = Media(id = id, kind = MediaKind.ANIME, titleRomaji = romaji, titleEnglish = english)
        val mine = listOf(m(1, "Sousou no Frieren", "Frieren: Beyond Journey's End"), m(2, "BLEACH"), m(3, "Pokémon"))
        assertEquals(listOf(1, 2, 3), CurationRules.candidates("  ", mine, emptyList()).map { it.id })
        assertEquals(listOf(1, 9), CurationRules.candidates("frieren", mine, listOf(m(9, "Frieren 2"), m(1, "Sousou no Frieren"))).map { it.id })
        assertEquals("acento e ordem não importam", listOf(3), CurationRules.candidates("pokemon", mine, emptyList()).map { it.id })
        assertEquals(listOf(1), CurationRules.candidates("journey beyond", mine, emptyList()).map { it.id })
    }

    @Test fun adultTitlesHaveTheirOwnGroup() {
        val l = CuratedList("l", "Lista", items = listOf(item(1, MediaKind.MANGA), item(2).copy(isAdult = true), item(3), item(4, MediaKind.MANGA).copy(isAdult = true)))
        assertEquals(listOf(TitleGroup.ANIME, TitleGroup.MANGA, TitleGroup.HENTAI), CurationRules.groups(l))
        assertEquals(TitleGroup.HENTAI, CurationRules.groupOf(MediaKind.MANGA, adult = true))
        assertEquals(TitleGroup.MANGA, CurationRules.groupOf(MediaKind.MANGA, adult = false))
    }
}
