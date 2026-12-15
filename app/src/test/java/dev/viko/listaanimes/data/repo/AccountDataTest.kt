package dev.viko.listaanimes.data.repo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.viko.listaanimes.data.db.AppDatabase
import dev.viko.listaanimes.data.db.ChangeType
import dev.viko.listaanimes.data.db.PendingChange
import dev.viko.listaanimes.data.db.ReviewDraft
import dev.viko.listaanimes.data.db.SpecialScore
import dev.viko.listaanimes.data.settings.ProfileStyle
import dev.viko.listaanimes.data.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Trocar de conta não pode perder nem misturar o que só existe no aparelho. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class AccountDataTest {
    private lateinit var db: AppDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var data: AccountData

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        settings = SettingsRepository(ctx)
        data = AccountData(db, settings)
    }

    @After fun tearDown() = db.close()

    private fun pending(mediaId: Int) = PendingChange(mediaId = mediaId, type = ChangeType.SAVE, payload = "{}", createdAt = 1)

    @Test fun switchParksAndRestoresLocalData() = runTest {
        db.specials().upsert(SpecialScore(1, 3))
        db.drafts().upsert(ReviewDraft(mediaId = 2, body = "rascunho de A"))

        data.switch(from = A, to = B)
        assertTrue(db.specials().all().isEmpty())
        assertTrue(db.drafts().all().isEmpty())

        data.switch(from = B, to = A)
        assertEquals(listOf(SpecialScore(1, 3)), db.specials().all())
        assertEquals("rascunho de A", db.drafts().get(2)?.body)
    }

    @Test fun switchBackRestoresAndKeepsQueues() = runTest {
        db.pending().insert(pending(5))
        data.switch(from = A, to = B)
        db.pending().insert(pending(6))
        assertEquals(listOf(6), db.pending().all().map { it.mediaId })

        data.switch(from = B, to = A)
        assertEquals(listOf(5), db.pending().all().map { it.mediaId })

        data.switch(from = A, to = B)
        assertEquals(listOf(6), db.pending().all().map { it.mediaId })
    }

    @Test fun profileStylePerAccount() = runTest {
        settings.setProfileStyle(ProfileStyle(colorId = "rosa"))
        data.switch(from = A, to = B)
        assertEquals(ProfileStyle(), settings.profileStyle.first())

        settings.setProfileStyle(ProfileStyle(colorId = "verde"))
        data.switch(from = B, to = A)
        assertEquals("rosa", settings.profileStyle.first().colorId)
        data.switch(from = A, to = B)
        assertEquals("verde", settings.profileStyle.first().colorId)
    }

    @Test fun filterHistoryPerAccount() = runTest {
        val action = dev.viko.listaanimes.domain.SearchFilters(genres = setOf("Action"))
        settings.pushFilterHistory(action)
        data.switch(from = A, to = B)
        assertTrue(settings.filterHistory.first().isEmpty())
        data.switch(from = B, to = A)
        assertEquals(listOf(action), settings.filterHistory.first())
    }

    @Test fun sameAccountIsNoop() = runTest {
        db.specials().upsert(SpecialScore(1, 3))
        data.switch(from = A, to = A)
        assertEquals(listOf(SpecialScore(1, 3)), db.specials().all())
    }

    @Test fun progressHistorySurvivesSwitch() = runTest {
        db.progressEvents().insert(dev.viko.listaanimes.data.db.ProgressEvent(accountId = A, mediaId = 1, kind = dev.viko.listaanimes.domain.MediaKind.ANIME, from = 1, to = 2, at = 1))
        data.switch(from = A, to = B)
        assertEquals(1, db.progressEvents().forMedia(A, 1).first().size)
    }

    @Test fun hasUnsentReflectsQueue() = runTest {
        assertFalse(data.hasUnsent())
        db.pending().insert(pending(5))
        assertTrue(data.hasUnsent())
    }

    private companion object { const val A = 100; const val B = 200 }
}
