package dev.viko.listaanimes.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Episódio adiado ganha outro id no AniList: a agenda mostra só o horário novo, nunca os dois. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class AiringDaoTest {
    private lateinit var db: AppDatabase

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).allowMainThreadQueries().build()
    }

    @After fun tearDown() = db.close()

    @Test fun rescheduledEpisodeReplacesTheOldSlot() = runTest {
        db.airing().save(listOf(AiringEntity(id = 10, mediaId = 1, episode = 5, airingAt = 1_000)))
        db.airing().save(listOf(AiringEntity(id = 11, mediaId = 1, episode = 5, airingAt = 8_000)))
        val rows = db.airing().observeRange(0, 10_000).first().map { it.airing }
        assertEquals(listOf(AiringEntity(11, 1, 5, 8_000)), rows)
    }

    @Test fun otherEpisodesAndShowsStay() = runTest {
        db.airing().save(listOf(AiringEntity(10, 1, 5, 1_000), AiringEntity(20, 2, 5, 1_000), AiringEntity(12, 1, 6, 2_000)))
        db.airing().save(listOf(AiringEntity(11, 1, 5, 8_000)))
        val ids = db.airing().observeRange(0, 10_000).first().map { it.airing.id }.sorted()
        assertEquals(listOf(11, 12, 20), ids)
    }

    /** Faixa baixada inteira: o que estava guardado nela e o AniList não devolveu mais (obra unida, horário apagado) sai. */
    @Test fun completeRangeRemovesSlotsAniListNoLongerHas() = runTest {
        db.airing().save(listOf(AiringEntity(10, 1, 11, 1_000), AiringEntity(99, 7, 11, 1_060), AiringEntity(50, 3, 2, 9_000)))
        db.airing().replaceRange(0, 5_000, listOf(AiringEntity(10, 1, 11, 1_000)), mediaIds = null)
        val ids = db.airing().observeRange(0, 10_000).first().map { it.airing.id }.sorted()
        assertEquals(listOf(10, 50), ids) // 99 sumiu; 50 está fora da faixa
    }

    /** Agenda "Minha lista": só mexe nas obras que foram pedidas. */
    @Test fun rangeLimitedToRequestedShows() = runTest {
        db.airing().save(listOf(AiringEntity(10, 1, 11, 1_000), AiringEntity(20, 2, 4, 1_500)))
        db.airing().replaceRange(0, 5_000, emptyList(), mediaIds = listOf(1))
        assertEquals(listOf(20), db.airing().observeRange(0, 10_000).first().map { it.airing.id })
    }
}
