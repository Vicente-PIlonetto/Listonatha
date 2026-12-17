package dev.viko.listaanimes.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Uma atividade de lista do AniList como veio da API (ANIME_LIST / MANGA_LIST).
 * [status] é o texto em inglês do AniList ("watched episode", "completed"...),
 * [progress] é "10" ou "5 - 7", [total] é o número de episódios/capítulos da obra, se conhecido.
 */
data class ListActivityRecord(
    val id: Long,
    val mediaId: Int,
    val kind: MediaKind,
    val status: String,
    val progress: String?,
    val createdAt: Long,
    val total: Int?,
)

enum class ActivityKind { PROGRESS, REPEAT_PROGRESS, COMPLETED, REPEAT_COMPLETED, PLANNING, PAUSED, DROPPED, OTHER }

/** De onde vem a contagem: da própria atividade ou do fim da obra depois de um progresso conhecido. */
enum class UnitSource { ACTIVITY, COMPLETION }

/** Episódios ([kind] ANIME) ou capítulos (MANGA) consumidos num momento. */
data class ConsumedUnits(
    val mediaId: Int,
    val kind: MediaKind,
    val range: IntRange,
    val at: Long,
    val repeat: Boolean,
    val source: UnitSource,
) {
    val count: Int get() = range.last - range.first + 1
}

/** Se o histórico baixado cobre o ano inteiro. */
data class Coverage(val year: Int, val complete: Boolean, val oldestFetchedAt: Long?)

/**
 * Lê o histórico de atividades de lista sem inventar nada:
 * - conta só o que as atividades dizem (faixas de episódio/capítulo);
 * - "completed" só soma os episódios finais quando existe um progresso anterior da mesma obra
 *   e o total é conhecido (ex.: viu o 10, depois concluiu uma obra de 12 → 11 e 12);
 * - atividades apagadas, juntadas pelo AniList ou nunca criadas ficam de fora, sem estimativa.
 * Compartilhado pelo Annual Recap (#48) e pelo histórico de episódios (#52).
 */
object ActivityHistory {

    fun kindOf(status: String): ActivityKind = when (status.trim().lowercase()) {
        "watched episode", "read chapter" -> ActivityKind.PROGRESS
        "rewatched episode", "reread chapter" -> ActivityKind.REPEAT_PROGRESS
        "completed" -> ActivityKind.COMPLETED
        "rewatched", "reread" -> ActivityKind.REPEAT_COMPLETED
        "plans to watch", "plans to read" -> ActivityKind.PLANNING
        "paused watching", "paused reading" -> ActivityKind.PAUSED
        "dropped" -> ActivityKind.DROPPED
        else -> ActivityKind.OTHER
    }

    private val single = Regex("""^\s*(\d+)\s*$""")
    private val pair = Regex("""^\s*(\d+)\s*-\s*(\d+)\s*$""")

    /** "10" → 10..10, "5 - 7" → 5..7. Qualquer outra coisa (ou zero) → null. */
    fun parseRange(progress: String?): IntRange? {
        if (progress.isNullOrBlank()) return null
        single.matchEntire(progress)?.let { m ->
            val n = m.groupValues[1].toIntOrNull() ?: return null
            return if (n > 0) n..n else null
        }
        pair.matchEntire(progress)?.let { m ->
            val a = m.groupValues[1].toIntOrNull() ?: return null
            val b = m.groupValues[2].toIntOrNull() ?: return null
            val lo = minOf(a, b); val hi = maxOf(a, b)
            return if (lo > 0) lo..hi else null
        }
        return null
    }

    /** Ordem cronológica e sem atividades repetidas (o mesmo id pode vir em páginas diferentes). */
    private fun chronological(records: List<ListActivityRecord>) =
        records.distinctBy { it.id }.sortedWith(compareBy({ it.createdAt }, { it.id }))

    fun consumption(records: List<ListActivityRecord>): List<ConsumedUnits> {
        val out = mutableListOf<ConsumedUnits>()
        // Último episódio/capítulo conhecido por obra (primeira vez e repetição separados).
        val last = mutableMapOf<Pair<Int, Boolean>, Int>()
        for (r in chronological(records)) {
            when (kindOf(r.status)) {
                ActivityKind.PROGRESS, ActivityKind.REPEAT_PROGRESS -> {
                    val repeat = kindOf(r.status) == ActivityKind.REPEAT_PROGRESS
                    val range = parseRange(r.progress) ?: continue
                    out += ConsumedUnits(r.mediaId, r.kind, range, r.createdAt, repeat, UnitSource.ACTIVITY)
                    last[r.mediaId to repeat] = range.last
                }
                ActivityKind.COMPLETED, ActivityKind.REPEAT_COMPLETED -> {
                    val repeat = kindOf(r.status) == ActivityKind.REPEAT_COMPLETED
                    val known = last.remove(r.mediaId to repeat)
                    val total = r.total
                    if (known != null && total != null && known < total) {
                        out += ConsumedUnits(r.mediaId, r.kind, (known + 1)..total, r.createdAt, repeat, UnitSource.COMPLETION)
                    }
                }
                else -> {}
            }
        }
        return out
    }

    fun yearOf(epochSeconds: Long, zone: ZoneId): Int = Instant.ofEpochSecond(epochSeconds).atZone(zone).year

    fun inYear(records: List<ListActivityRecord>, year: Int, zone: ZoneId) = records.filter { yearOf(it.createdAt, zone) == year }

    fun startOfYear(year: Int, zone: ZoneId): Long = LocalDate.of(year, 1, 1).atStartOfDay(zone).toEpochSecond()

    /**
     * O ano está coberto quando a busca chegou numa atividade anterior a 1º de janeiro
     * ou quando o AniList não tem mais páginas ([reachedEnd]).
     */
    fun coverage(year: Int, zone: ZoneId, oldestFetchedAt: Long?, reachedEnd: Boolean): Coverage {
        val complete = reachedEnd || (oldestFetchedAt != null && oldestFetchedAt < startOfYear(year, zone))
        return Coverage(year, complete, oldestFetchedAt)
    }

    /** Obras concluídas sem nenhuma atividade de progresso antes: os episódios delas não entram na conta. */
    fun completionsWithoutProgress(records: List<ListActivityRecord>): Set<Int> {
        val seen = mutableSetOf<Int>()
        val missing = mutableSetOf<Int>()
        for (r in chronological(records)) {
            when (kindOf(r.status)) {
                ActivityKind.PROGRESS -> seen += r.mediaId
                ActivityKind.COMPLETED -> if (r.mediaId !in seen) missing += r.mediaId
                else -> {}
            }
        }
        return missing
    }
}
