package dev.viko.listaanimes.data.repo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.viko.listaanimes.data.db.AppDatabase
import dev.viko.listaanimes.domain.ListEntry
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.MediaKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Cada mudança de episódio/capítulo feita no app vira uma linha do histórico da conta. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ProgressRecordingTest {
    private lateinit var db: AppDatabase
    private var viewer: Int? = 100
    private lateinit var recorder: ProgressRecorder

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).allowMainThreadQueries().build()
        recorder = ProgressRecorder(db, viewerId = { viewer }, now = { 1000L })
    }

    @After fun tearDown() = db.close()

    private fun entry(progress: Int, score: Int = 0) = ListEntry(mediaId = 1, kind = MediaKind.ANIME, status = ListStatus.CURRENT, progress = progress, scoreRaw = score)

    @Test fun recordsWhenProgressChanges() = runTest {
        recorder.record(previous = entry(3), next = entry(5))
        val events = db.progressEvents().forMedia(100, 1).first()
        assertEquals(1, events.size)
        assertEquals(3, events[0].from); assertEquals(5, events[0].to); assertEquals(MediaKind.ANIME, events[0].kind); assertEquals(1000L, events[0].at)
    }

    @Test fun newEntryStartsFromZero() = runTest {
        recorder.record(previous = null, next = entry(1))
        assertEquals(0, db.progressEvents().forMedia(100, 1).first().single().from)
    }

    @Test fun ignoresScoreOnlyChange() = runTest {
        recorder.record(previous = entry(3), next = entry(3, score = 80))
        assertTrue(db.progressEvents().forMedia(100, 1).first().isEmpty())
    }

    @Test fun eventsTaggedWithViewer() = runTest {
        recorder.record(previous = entry(1), next = entry(2))
        viewer = 200
        recorder.record(previous = entry(2), next = entry(3))
        assertEquals(listOf(2), db.progressEvents().forMedia(100, 1).first().map { it.to })
        assertEquals(listOf(3), db.progressEvents().forMedia(200, 1).first().map { it.to })
    }

    @Test fun noAccountRecordsNothing() = runTest {
        viewer = null
        recorder.record(previous = entry(1), next = entry(2))
        assertTrue(db.progressEvents().forMedia(100, 1).first().isEmpty())
    }
}
