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

    private companion object { const val DB = "migration-test.db" }
}
