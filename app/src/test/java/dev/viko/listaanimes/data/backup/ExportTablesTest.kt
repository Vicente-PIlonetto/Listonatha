package dev.viko.listaanimes.data.backup

import dev.viko.listaanimes.data.db.EntryWithMedia
import dev.viko.listaanimes.data.db.ProgressEvent
import dev.viko.listaanimes.data.repo.FavCharacter
import dev.viko.listaanimes.domain.FuzzyDate
import dev.viko.listaanimes.domain.ListEntry
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.score.ScoreSystem
import dev.viko.listaanimes.data.settings.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.time.ZoneOffset
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ExportTablesTest {
    private val utc = ZoneOffset.UTC
    private fun lines(csv: String) = csv.removePrefix("\uFEFF").split("\r\n").filter { it.isNotEmpty() }

    @Test fun animeRowsCarryEverythingAndOnlyTheirKind() {
        val anime = EntryWithMedia(
            ListEntry(mediaId = 1, kind = MediaKind.ANIME, status = ListStatus.COMPLETED, scoreRaw = 85, progress = 12,
                notes = "bom, mas longo", startedAt = FuzzyDate(2024, 1, 2), completedAt = FuzzyDate(2024, 3))
                .withCustomLists(listOf("Favoritos", "Rever")),
            Media(id = 1, kind = MediaKind.ANIME, titleRomaji = "Frieren", episodes = 28), null,
        )
        val manga = EntryWithMedia(ListEntry(mediaId = 2, kind = MediaKind.MANGA, status = ListStatus.CURRENT), Media(id = 2, kind = MediaKind.MANGA), null)
        val rows = lines(ExportTables.entries(MediaKind.ANIME, listOf(anime, manga), ScoreSystem.POINT_100, utc))
        assertEquals(2, rows.size)
        assertTrue(rows[0].startsWith("anilist_id,title_romaji"))
        val r = rows[1]
        assertTrue(r.startsWith("1,Frieren,,,,COMPLETED,12,28,85,85,"))
        assertTrue("\"bom, mas longo\"" in r)
        assertTrue("2024-01-02,2024-03" in r)
        assertTrue("Favoritos; Rever" in r)
        assertTrue(r.endsWith("https://anilist.co/anime/1"))
    }

    @Test fun mangaHasVolumeColumns() {
        val header = lines(ExportTables.entries(MediaKind.MANGA, emptyList(), ScoreSystem.POINT_100, utc))[0]
        assertTrue("progress_volumes,chapters,volumes" in header)
    }

    @Test fun diaryNewestFirstWithTitles() {
        val events = listOf(
            ProgressEvent(accountId = 9, mediaId = 1, kind = MediaKind.ANIME, from = 1, to = 2, at = 100),
            ProgressEvent(accountId = 9, mediaId = 1, kind = MediaKind.ANIME, from = 2, to = 3, at = 200),
        )
        val rows = lines(ExportTables.diary(events, emptyList(), mapOf(1 to Media(id = 1, kind = MediaKind.ANIME, titleRomaji = "Frieren")), utc))
        assertTrue(rows[1].contains(",2,3,app") && rows[1].contains("Frieren"))
        assertTrue(rows[2].contains(",1,2,app"))
    }

    @Test fun favoritesListEveryKind() {
        val rows = lines(ExportTables.favorites(
            listOf(Media(id = 1, kind = MediaKind.ANIME, titleRomaji = "A")), listOf(Media(id = 2, kind = MediaKind.MANGA, titleRomaji = "B")),
            listOf(FavCharacter(3, "Frieren", null)),
        ))
        assertEquals(listOf("anime", "manga", "character"), rows.drop(1).map { it.substringBefore(',') })
    }

    @Test fun backupReadsFromInsideTheZip() {
        val b = Backup(accountId = 7, exportedAt = 1, settings = Settings(), specialScores = emptyList(), reviewDrafts = emptyList())
        val text = BackupFormat.encode(b)
        val zip = ByteArrayOutputStream().also { out ->
            ZipOutputStream(out).use { z ->
                z.putNextEntry(ZipEntry("anime.csv")); z.write("x".toByteArray()); z.closeEntry()
                z.putNextEntry(ZipEntry("backup.json")); z.write(text.toByteArray()); z.closeEntry()
            }
        }.toByteArray()
        assertEquals(7, BackupFormat.decode(BackupFormat.unwrap(zip)).accountId)
        assertEquals(text, BackupFormat.unwrap(text.toByteArray()))
    }
}
