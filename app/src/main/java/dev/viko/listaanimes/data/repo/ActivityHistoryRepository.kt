package dev.viko.listaanimes.data.repo

import androidx.room.withTransaction
import com.apollographql.apollo.api.Optional
import dev.viko.listaanimes.data.api.AniListApi
import dev.viko.listaanimes.data.db.ActivitySyncState
import dev.viko.listaanimes.data.db.AppDatabase
import dev.viko.listaanimes.data.db.ListActivityEntity
import dev.viko.listaanimes.domain.ActivityHistory
import dev.viko.listaanimes.domain.Coverage
import dev.viko.listaanimes.domain.ListActivityRecord
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.graphql.ListActivityHistoryQuery
import dev.viko.listaanimes.graphql.type.MediaType
import java.time.ZoneId

/** Histórico de atividades de lista da conta ativa, guardado no aparelho (Annual Recap #48, histórico #52). */
class ActivityHistoryRepository(
    private val db: AppDatabase,
    private val api: AniListApi,
    private val viewerId: suspend () -> Int?,
    /** Segundos, como no resto do app. */
    private val now: () -> Long = { System.currentTimeMillis() / 1000 },
) {
    private val dao get() = db.listActivities()

    private val store = object : ActivityStore {
        override suspend fun state(accountId: Int) = dao.state(accountId)
        override suspend fun save(items: List<ListActivityEntity>, state: ActivitySyncState) =
            db.withTransaction { dao.upsert(items); dao.putState(state) }
    }

    private fun fetcher(userId: Int): suspend (Int, Long?, Long?) -> ActivityPage = { page, after, before ->
        val p = api.run(api.apollo.query(ListActivityHistoryQuery(
            userId = userId, page = page,
            after = Optional.presentIfNotNull(after?.toInt()),
            before = Optional.presentIfNotNull(before?.toInt()),
        ))).Page
        val items = p?.activities.orEmpty().mapNotNull { it?.onListActivity }.mapNotNull { a ->
            val m = a.media ?: return@mapNotNull null
            val kind = if (m.type == MediaType.MANGA) MediaKind.MANGA else MediaKind.ANIME
            ListActivityEntity(
                id = a.id.toLong(), accountId = userId, mediaId = m.id, kind = kind,
                status = a.status.orEmpty(), progress = a.progress, createdAt = a.createdAt.toLong(),
                total = if (kind == MediaKind.ANIME) m.episodes else m.chapters, duration = m.duration,
                titleRomaji = m.title?.romaji, titleEnglish = m.title?.english, cover = m.coverImage?.medium,
            )
        }
        ActivityPage(items, p?.pageInfo?.hasNextPage == true)
    }

    /** Baixa o que falta para cobrir [year]. Cancelável: o que já veio fica salvo. */
    suspend fun refresh(year: Int, zone: ZoneId = ZoneId.systemDefault(), onPage: (Int) -> Unit = {}): Coverage {
        val account = viewerId() ?: return ActivityHistory.coverage(year, zone, null, false)
        return ActivitySync(store, fetcher(account), now = now).refresh(account, year, zone, onPage)
    }

    suspend fun coverage(year: Int, zone: ZoneId = ZoneId.systemDefault()): Coverage {
        val s = viewerId()?.let { dao.state(it) }
        return ActivityHistory.coverage(year, zone, s?.oldestAt, s?.reachedEnd == true)
    }

    /** Ferramenta de teste: apaga o histórico guardado da conta ativa; a próxima retrospectiva baixa tudo de novo. */
    suspend fun clear() {
        val account = viewerId() ?: return
        db.withTransaction { dao.clear(account); dao.clearState(account) }
    }

    /** Quantas atividades da conta ativa estão guardadas. */
    suspend fun count(): Int = viewerId()?.let { dao.count(it) } ?: 0

    /** Quando o histórico da conta ativa foi atualizado pela última vez (segundos; null = nunca). */
    suspend fun lastUpdated(): Long? = viewerId()?.let { dao.state(it) }?.updatedAt?.takeIf { it > 0 }

    /** Atividades guardadas de [year] da conta ativa. */
    suspend fun forYear(year: Int, zone: ZoneId = ZoneId.systemDefault()): List<ListActivityEntity> {
        val account = viewerId() ?: return emptyList()
        return dao.between(account, ActivityHistory.startOfYear(year, zone), ActivityHistory.startOfYear(year + 1, zone))
    }

    /** Episódios vistos por dia, com tudo o que está guardado (o "completed" precisa do progresso anterior). */
    suspend fun episodesPerDay(zone: ZoneId = ZoneId.systemDefault()): Map<java.time.LocalDate, Int> {
        val account = viewerId() ?: return emptyMap()
        val records = dao.between(account, 0, Long.MAX_VALUE).map { it.toRecord() }
        return dev.viko.listaanimes.domain.Heatmap.episodesPerDay(ActivityHistory.consumption(records), zone)
    }

    suspend fun forMedia(mediaId: Int): List<ListActivityEntity> {
        val account = viewerId() ?: return emptyList()
        return dao.forMedia(account, mediaId)
    }
}

fun ListActivityEntity.toRecord() = ListActivityRecord(id, mediaId, kind, status, progress, createdAt, total)
