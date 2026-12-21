package dev.viko.listaanimes.data.repo

import dev.viko.listaanimes.data.db.EntryWithMedia
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.recap.ActivityHistory
import dev.viko.listaanimes.domain.recap.ListProgress
import dev.viko.listaanimes.domain.recap.Recap
import dev.viko.listaanimes.domain.recap.RecapEngine
import dev.viko.listaanimes.domain.recap.RecapPeriod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Retrospectiva pronta para a tela: números do motor, as obras citadas e até quando os dados valem. */
data class RecapResult(
    val accountId: Int,
    val recap: Recap,
    val media: Map<Int, Media>,
    /** Dia até onde os dados valem ("Dados até"). */
    val dataUntil: LocalDate,
    /** O histórico cobre o ano inteiro (senão episódios e tempo ficam indisponíveis). */
    val historyComplete: Boolean,
    /** Capas das obras que você terminou ou acompanhou no ano (sem 18+), para o fundo da Retrospectiva. */
    val covers: List<String> = emptyList(),
)

/**
 * Junta a lista do aparelho (conta ativa) e o histórico de atividades para montar a Retrospectiva de um ano.
 * O histórico é atualizado aos poucos e só o que falta é baixado; cancelar a coroutine para a busca.
 */
class RecapRepository(
    private val entries: () -> Flow<List<EntryWithMedia>>,
    private val history: ActivityHistoryRepository,
    private val viewerId: suspend () -> Int?,
    private val lastListSync: suspend () -> Long,
    private val zone: () -> ZoneId = { ZoneId.systemDefault() },
    private val today: () -> LocalDate = { LocalDate.now() },
) {
    /** [refresh] = baixar o que falta do histórico antes de calcular. [onPage] recebe quantas atividades já vieram. */
    suspend fun load(year: Int, refresh: Boolean, onPage: (Int) -> Unit = {}): RecapResult? {
        val account = viewerId() ?: return null
        val z = zone()
        val coverage = if (refresh) history.refresh(year, z, onPage) else history.coverage(year, z)
        // A conta pode ter mudado durante a busca: nada de misturar dados.
        if (viewerId() != account) return null

        val rows = entries().first()
        val list = rows.map { it.entry }
        val media = rows.mapNotNull { it.media }.associateBy { it.id }
        val specials = rows.mapNotNull { r -> r.special?.let { r.entry.mediaId to it.position } }.toMap()

        val activities = history.forYear(year, z)
        val progress = activities.map { ListProgress(it.mediaId, it.kind, it.status, it.progress, it.createdAt) }
        val durations = activities.mapNotNull { a -> (media[a.mediaId]?.duration ?: a.duration)?.let { a.mediaId to it } }.toMap()

        // Primeiro sem histórico, para saber quantas obras foram terminadas (o histórico vazio com obras terminadas é suspeito).
        val base = RecapEngine.compute(year, list, media, specials)
        val consumption = MediaKind.entries.associateWith { kind ->
            val completed = if (kind == MediaKind.ANIME) base.anime.completed else base.manga.completed
            ActivityHistory.consumption(progress, kind, year, z, coverage.complete, completed, durations)
        }
        val recap = RecapEngine.compute(year, list, media, specials, consumption)

        val updatedAt = listOfNotNull(lastListSync().takeIf { it > 0 }, history.lastUpdated()).minOrNull()
        val updated = updatedAt?.let { Instant.ofEpochSecond(it).atZone(z).toLocalDate() } ?: today()
        val touched = activities.map { it.mediaId }.toSet()
        val covers = rows.filter { r -> r.entry.completedAt.year == year || r.entry.mediaId in touched }
            .mapNotNull { r -> r.media?.takeIf { !it.isAdult }?.let { it.coverLarge ?: it.coverMedium } }.distinct()
        return RecapResult(account, recap, media, RecapPeriod.dataUntil(year, updated), coverage.complete, covers)
    }
}
