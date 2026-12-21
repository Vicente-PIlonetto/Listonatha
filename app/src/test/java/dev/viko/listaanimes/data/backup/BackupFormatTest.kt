package dev.viko.listaanimes.data.backup

import dev.viko.listaanimes.data.db.SpecialScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Backups antigos continuam importando; os novos dizem de qual conta são. */
class BackupFormatTest {
    @Test fun decodesVersion1() {
        val v1 = """{"version":1,"exportedAt":10,"settings":{},"specialScores":[{"mediaId":1,"position":2}],"reviewDrafts":[]}"""
        val b = BackupFormat.decode(v1)
        assertEquals(1, b.version)
        assertNull(b.accountId)
        assertEquals(listOf(SpecialScore(1, 2)), b.specialScores)
    }

    @Test fun roundTripVersion2() {
        val b = BackupFormat.decode(BackupFormat.decode("""{"exportedAt":10,"settings":{},"specialScores":[],"reviewDrafts":[]}""")
            .copy(version = 2, accountId = 77, appVersion = "1.5.0").let(BackupFormat::encode))
        assertEquals(77, b.accountId)
        assertEquals("1.5.0", b.appVersion)
    }

    @Test fun newBackupsAreVersion3() {
        assertEquals(3, Backup(exportedAt = 0, settings = dev.viko.listaanimes.data.settings.Settings(), specialScores = emptyList(), reviewDrafts = emptyList()).version)
    }

    @Test fun otherAccountNeedsConfirmation() {
        val b = BackupFormat.decode("""{"version":2,"accountId":5,"exportedAt":10,"settings":{},"specialScores":[],"reviewDrafts":[]}""")
        assertTrue(BackupFormat.isFromOtherAccount(b, activeAccount = 6))
        assertFalse(BackupFormat.isFromOtherAccount(b, activeAccount = 5))
        assertFalse(BackupFormat.isFromOtherAccount(b.copy(accountId = null), activeAccount = 6))
    }

    @Test fun oldBackupDoesNotTouchCuratedLists() =
        assertNull(BackupFormat.decode("""{"version":2,"exportedAt":10,"settings":{},"specialScores":[],"reviewDrafts":[]}""").curation)

    @Test fun curatedListsRoundTrip() {
        val cur = dev.viko.listaanimes.domain.Curation(
            lists = listOf(dev.viko.listaanimes.domain.CuratedList(
                "id", "Comfort", "desc **forte**", ranked = true,
                items = listOf(dev.viko.listaanimes.domain.CuratedItem(1, dev.viko.listaanimes.domain.MediaKind.ANIME, note = "n"), dev.viko.listaanimes.domain.CuratedItem(2, dev.viko.listaanimes.domain.MediaKind.MANGA)),
                cover = dev.viko.listaanimes.domain.ListCover(galleryFile = "a.jpg"),
            )),
        )
        val b = Backup(exportedAt = 0, settings = dev.viko.listaanimes.data.settings.Settings(), specialScores = emptyList(), reviewDrafts = emptyList(), curation = cur, curationImages = mapOf("a.jpg" to "AAEC"))
        val back = BackupFormat.decode(BackupFormat.encode(b))
        assertEquals(cur, back.curation)
        assertEquals(mapOf("a.jpg" to "AAEC"), back.curationImages)
    }
}
