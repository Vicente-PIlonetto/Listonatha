package dev.viko.listaanimes.data.repo

import dev.viko.listaanimes.data.db.ActivitySyncState
import dev.viko.listaanimes.data.db.ListActivityEntity
import dev.viko.listaanimes.domain.ActivityHistory
import dev.viko.listaanimes.domain.Coverage
import java.time.ZoneId

/** Uma página do histórico como veio da API. */
data class ActivityPage(val items: List<ListActivityEntity>, val hasNext: Boolean)

/** Onde o histórico fica guardado (Room no app, memória nos testes). */
interface ActivityStore {
    suspend fun state(accountId: Int): ActivitySyncState?
    suspend fun save(items: List<ListActivityEntity>, state: ActivitySyncState)
}

/**
 * Baixa o histórico de atividades de lista aos poucos e guarda o que já veio:
 * - primeiro o que é novo desde a última vez (com folga de [OVERLAP_S], porque o AniList junta
 *   atualizações seguidas na mesma atividade e a faixa de episódios pode ter crescido);
 * - depois volta no tempo até passar de 1º de janeiro do ano pedido ou acabar o histórico.
 * Cada página é salva na hora: se a tela fechar no meio, o que veio não se perde.
 * A espera entre pedidos fica com o RateLimiter do AniListApi.
 */
class ActivitySync(
    private val store: ActivityStore,
    /** (página, depois de, antes de) — a sincronização sempre pede a página 1 e anda pelo cursor de data. */
    private val fetch: suspend (page: Int, after: Long?, before: Long?) -> ActivityPage,
    private val now: () -> Long,
    private val maxPages: Int = 200,
) {
    suspend fun refresh(accountId: Int, year: Int, zone: ZoneId, onPage: (fetched: Int) -> Unit = {}): Coverage {
        var state = store.state(accountId) ?: ActivitySyncState(accountId, null, null, reachedEnd = false, updatedAt = 0)
        var fetched = 0
        var pages = 0

        // Sempre página 1 com um cursor de data: o AniList para de paginar por número depois de ~600 itens.
        suspend fun walk(after: Long?, startBefore: Long?, keepGoing: (ActivitySyncState) -> Boolean, isBackfill: Boolean) {
            var before = startBefore
            while (pages < maxPages && keepGoing(state)) {
                val p = fetch(1, after, before)
                pages++
                fetched += p.items.size
                val end = !p.hasNext || p.items.isEmpty()
                state = state.merge(p.items, reachedEnd = if (isBackfill) end else state.reachedEnd)
                store.save(p.items, state)
                onPage(fetched)
                if (end) break
                val oldest = p.items.minOf { it.createdAt }
                // +1 para não perder atividades do mesmo segundo; se não andou, força o passo.
                before = if (before == oldest + 1) oldest else oldest + 1
            }
        }

        // 1. Novidades desde a última vez.
        state.newestAt?.let { newest -> walk(after = newest - OVERLAP_S, startBefore = null, keepGoing = { true }, isBackfill = false) }

        // 2. Voltando no tempo até cobrir o ano.
        val start = ActivityHistory.startOfYear(year, zone)
        walk(
            after = null, startBefore = state.oldestAt?.let { it + 1 },
            keepGoing = { !it.reachedEnd && (it.oldestAt == null || it.oldestAt >= start) }, isBackfill = true,
        )

        return ActivityHistory.coverage(year, zone, state.oldestAt, state.reachedEnd)
    }

    private fun ActivitySyncState.merge(items: List<ListActivityEntity>, reachedEnd: Boolean): ActivitySyncState {
        val times = items.map { it.createdAt }
        return copy(
            oldestAt = (times + listOfNotNull(oldestAt)).minOrNull(),
            newestAt = (times + listOfNotNull(newestAt)).maxOrNull(),
            reachedEnd = reachedEnd,
            updatedAt = now(),
        )
    }

    companion object {
        /** Uma semana: cobre o tempo em que o AniList ainda junta progresso na mesma atividade. */
        const val OVERLAP_S = 7L * 24 * 3600
    }
}
