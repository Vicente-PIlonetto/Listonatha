package dev.viko.listaanimes.domain.recap

import dev.viko.listaanimes.domain.MediaKind
import java.time.Instant
import java.time.ZoneId

/**
 * Uma atividade de lista do AniList (ListActivity), só com o que a Retrospectiva usa.
 * [status] vem como o AniList manda ("watched episode", "read chapter", "completed"...);
 * [progress] é o texto do progresso ("5" ou "5 - 7"); [createdAt] em segundos.
 */
data class ListProgress(val mediaId: Int, val kind: MediaKind, val status: String?, val progress: String?, val createdAt: Long)

/** Até onde o histórico baixado chega, para saber se dá para confiar na soma do ano. */
data class HistoryCoverage(
    /** A paginação passou do início do ano (ou acabou o histórico). Se parou antes, faltam meses. */
    val reachedYearStart: Boolean,
    /** Atividades de progresso do tipo no ano. */
    val progressActivities: Int,
    /** Obras do tipo terminadas no ano segundo a lista (do motor), para notar histórico desligado. */
    val completedInYear: Int,
) {
    /**
     * Sem chegar ao início do ano a soma ficaria pela metade; e obras terminadas sem nenhuma atividade
     * de progresso indicam histórico apagado ou desligado. Nos dois casos o número fica indisponível.
     */
    val isEnough: Boolean get() = reachedYearStart && !(progressActivities == 0 && completedInYear > 0)
}

/**
 * Episódios e capítulos do ano a partir do histórico de atividades (issue #48).
 * Só soma o que as atividades dizem: atividades apagadas, histórico desligado e progresso que o AniList
 * juntou sem número não são reconstruídos. Este código também serve ao histórico de episódios (#52).
 */
object ActivityHistory {
    private val WATCH = setOf("watched episode", "rewatched episode")
    private val READ = setOf("read chapter", "reread chapter")

    /** A atividade é de progresso (episódio ou capítulo)? Mudanças só de status ("completed", "dropped") não são. */
    fun isProgress(status: String?, kind: MediaKind): Boolean {
        val s = status?.trim()?.lowercase() ?: return false
        return if (kind == MediaKind.ANIME) s in WATCH else s in READ
    }

    /**
     * Quantos episódios/capítulos o texto de progresso representa: "5" = 1, "5 - 7" = 3.
     * Texto vazio, invertido ("7 - 5"), com decimais ou qualquer outra coisa: null (não conta).
     */
    fun units(progress: String?): Int? {
        val p = progress?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val parts = p.split('-').map { it.trim() }
        return when (parts.size) {
            1 -> parts[0].toIntOrNull()?.takeIf { it > 0 }?.let { 1 }
            2 -> {
                val a = parts[0].toIntOrNull() ?: return null
                val b = parts[1].toIntOrNull() ?: return null
                if (a <= 0 || b < a) null else b - a + 1
            }
            else -> null
        }
    }

    /** Ano (no fuso [zone]) em que a atividade foi criada. */
    fun yearOf(createdAt: Long, zone: ZoneId): Int = Instant.ofEpochSecond(createdAt).atZone(zone).year

    /**
     * Soma do ano por obra, já com a cobertura avaliada. [durations] (minutos por episódio) vai junto
     * para o motor estimar o tempo assistido.
     */
    fun consumption(
        activities: List<ListProgress>,
        kind: MediaKind,
        year: Int,
        zone: ZoneId,
        reachedYearStart: Boolean,
        completedInYear: Int,
        durations: Map<Int, Int> = emptyMap(),
    ): Consumption {
        val perMedia = mutableMapOf<Int, Int>()
        var count = 0
        for (a in activities) {
            if (a.kind != kind || !isProgress(a.status, kind) || yearOf(a.createdAt, zone) != year) continue
            count++
            val n = units(a.progress) ?: continue
            perMedia[a.mediaId] = (perMedia[a.mediaId] ?: 0) + n
        }
        val coverage = HistoryCoverage(reachedYearStart, count, completedInYear)
        return Consumption(
            perMedia = perMedia,
            available = coverage.isEnough,
            durations = durations.filterKeys { it in perMedia },
        )
    }

    /**
     * A paginação (do mais novo para o mais antigo) pode parar? Sim quando a página já trouxe uma
     * atividade de antes do ano, ou quando não há mais páginas.
     */
    fun reachedYearStart(oldestCreatedAt: Long?, hasNextPage: Boolean, year: Int, zone: ZoneId): Boolean =
        !hasNextPage || (oldestCreatedAt != null && yearOf(oldestCreatedAt, zone) < year)
}
