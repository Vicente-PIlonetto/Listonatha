package dev.viko.listaanimes.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Atualizar o app nunca pode perder o que só existe no aparelho. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test
    fun migrate2To3KeepsData() {
        helper.createDatabase(DB, 2).apply {
            execSQL("INSERT INTO special_score (mediaId, position) VALUES (1, 3)")
            execSQL("INSERT INTO review_draft (mediaId, reviewId, summary, body, score, isPrivate, updatedAt) VALUES (2, NULL, '', 'x', 0, 0, 0)")
            execSQL("INSERT INTO pending_change (mediaId, type, payload, createdAt, attempts) VALUES (3, 'SAVE', '{}', 1, 0)")
            close()
        }
        val db = helper.runMigrationsAndValidate(DB, 3, true, AppDatabase.MIGRATION_2_3)

        db.query("SELECT mediaId, position FROM special_score").use { c ->
            c.moveToFirst(); assertEquals(1, c.getInt(0)); assertEquals(3, c.getInt(1)); assertEquals(1, c.count)
        }
        db.query("SELECT body FROM review_draft WHERE mediaId = 2").use { c -> c.moveToFirst(); assertEquals("x", c.getString(0)) }
        db.query("SELECT mediaId, type FROM pending_change").use { c ->
            c.moveToFirst(); assertEquals(3, c.getInt(0)); assertEquals("SAVE", c.getString(1))
        }
        db.query("SELECT COUNT(*) FROM account_stash").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
        db.query("SELECT COUNT(*) FROM progress_event").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
    }

    @Test
    fun migrate3To4KeepsDataAndAddsActivityHistory() {
        helper.createDatabase(DB, 3).apply {
            execSQL("INSERT INTO special_score (mediaId, position) VALUES (1, 3)")
            execSQL("INSERT INTO progress_event (accountId, mediaId, kind, `from`, `to`, at) VALUES (7, 5, 'ANIME', 1, 2, 100)")
            execSQL("INSERT INTO account_stash (accountId, kind, json) VALUES (8, 'specials', '[]')")
            close()
        }
        val db = helper.runMigrationsAndValidate(DB, 4, true, AppDatabase.MIGRATION_3_4)

        db.query("SELECT position FROM special_score WHERE mediaId = 1").use { c -> c.moveToFirst(); assertEquals(3, c.getInt(0)) }
        db.query("SELECT `to` FROM progress_event WHERE accountId = 7").use { c -> c.moveToFirst(); assertEquals(2, c.getInt(0)) }
        db.query("SELECT COUNT(*) FROM account_stash").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
        db.execSQL("INSERT INTO list_activity (id, accountId, mediaId, kind, status, progress, createdAt, total, duration, titleRomaji, titleEnglish, cover) VALUES (1, 7, 5, 'ANIME', 'watched episode', '1 - 3', 100, 12, 24, 'T', NULL, NULL)")
        db.query("SELECT progress FROM list_activity WHERE id = 1").use { c -> c.moveToFirst(); assertEquals("1 - 3", c.getString(0)) }
        db.query("SELECT COUNT(*) FROM activity_sync").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
    }

    @Test
    fun migrate5To6AddsReleaseDate() {
        helper.createDatabase(DB, 5).apply {
            execSQL("INSERT INTO special_score (mediaId, position) VALUES (1, 3)")
            close()
        }
        val db = helper.runMigrationsAndValidate(DB, 6, true, AppDatabase.MIGRATION_5_6)
        db.query("SELECT position FROM special_score WHERE mediaId = 1").use { c -> c.moveToFirst(); assertEquals(3, c.getInt(0)) }
        db.query("SELECT startDate FROM media").use { c -> assertEquals(0, c.count) }
    }

    @Test
    fun migrate6To7KeepsTitlesAndStartsWithoutTags() {
        helper.createDatabase(DB, 6).apply {
            execSQL("INSERT INTO media (id, kind, synonyms, genres, isFavourite, updatedLocally, isAdult, startDate) VALUES (9, 'ANIME', '[]', '[\"Drama\"]', 1, 0, 0, 20160917)")
            execSQL("INSERT INTO special_score (mediaId, position) VALUES (9, 3)")
            close()
        }
        val db = helper.runMigrationsAndValidate(DB, 7, true, AppDatabase.MIGRATION_6_7)
        db.query("SELECT tags, genres, startDate FROM media WHERE id = 9").use { c ->
            c.moveToFirst(); assertEquals("[]", c.getString(0)); assertEquals("[\"Drama\"]", c.getString(1)); assertEquals(20160917, c.getInt(2))
        }
        db.query("SELECT position FROM special_score WHERE mediaId = 9").use { c -> c.moveToFirst(); assertEquals(3, c.getInt(0)) }
    }

    /** Quem pulou várias versões atualiza de uma vez só, do primeiro banco ao atual (#57). */
    @Test
    fun migrateFromTheFirstVersionToTheCurrentOne() {
        helper.createDatabase(DB, 1).apply {
            execSQL("INSERT INTO special_score (mediaId, position) VALUES (1, 12)")
            execSQL("INSERT INTO media (id, kind, titleRomaji, synonyms, genres, isFavourite, updatedLocally) VALUES (1, 'ANIME', 'A', '[]', '[]', 0, 0)")
            close()
        }
        val db = helper.runMigrationsAndValidate(DB, 7, true, *AppDatabase.MIGRATIONS)
        db.query("SELECT titleRomaji FROM media WHERE id = 1").use { c -> c.moveToFirst(); assertEquals("A", c.getString(0)) }
        db.query("SELECT position FROM special_score WHERE mediaId = 1").use { c -> c.moveToFirst(); assertEquals(12, c.getInt(0)) }
    }

    private companion object { const val DB = "migration-test.db" }
}
