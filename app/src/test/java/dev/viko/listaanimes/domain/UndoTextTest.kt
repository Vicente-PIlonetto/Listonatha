package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class UndoTextTest {
    private fun e(st: ListStatus, p: Int = 0, kind: MediaKind = MediaKind.ANIME) = ListEntry(mediaId = 1, kind = kind, status = st, progress = p)

    @Test fun newEntrySaysAdded() = assertEquals("Adicionado como Quero ver", UndoText.label(null, e(ListStatus.PLANNING)))
    @Test fun statusChangeWins() = assertEquals("Marcado como Completo", UndoText.label(e(ListStatus.CURRENT, 11), e(ListStatus.COMPLETED, 12)))
    @Test fun animeProgress() = assertEquals("Ep. 8 marcado", UndoText.label(e(ListStatus.CURRENT, 7), e(ListStatus.CURRENT, 8)))
    @Test fun mangaProgress() = assertEquals("Cap. 31 marcado",
        UndoText.label(e(ListStatus.CURRENT, 30, MediaKind.MANGA), e(ListStatus.CURRENT, 31, MediaKind.MANGA)))
    @Test fun nothingChangedIsNull() = assertEquals(null, UndoText.label(e(ListStatus.CURRENT, 3), e(ListStatus.CURRENT, 3)))

    @Test fun stillAppliesWhenUnchanged() = assertEquals(true, UndoText.stillApplies(after = e(ListStatus.CURRENT, 8), current = e(ListStatus.CURRENT, 8).copy(updatedAt = 999)))
    @Test fun notAfterAnotherEdit() = assertEquals(false, UndoText.stillApplies(after = e(ListStatus.COMPLETED, 12), current = e(ListStatus.COMPLETED, 12).copy(scoreRaw = 80)))
    @Test fun notWhenGone() = assertEquals(false, UndoText.stillApplies(after = e(ListStatus.CURRENT, 8), current = null))
}
