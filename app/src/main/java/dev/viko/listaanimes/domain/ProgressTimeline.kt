package dev.viko.listaanimes.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Mudança de progresso marcada no app. */
data class LocalProgress(val mediaId: Int, val kind: MediaKind, val from: Int, val to: Int, val at: Long)

/** Episódios ou capítulos vistos num momento, venham do app ou do AniList. */
data class TimelineItem(val mediaId: Int, val kind: MediaKind, val range: IntRange, val at: Long, val repeat: Boolean)

/** Uma obra num dia: as faixas vistas, em ordem e já juntas. */
data class TimelineTitle(val mediaId: Int, val kind: MediaKind, val ranges: List<IntRange>, val lastAt: Long, val repeat: Boolean) {
    val count get() = ranges.sumOf { it.last - it.first + 1 }
}

data class TimelineDay(val date: LocalDate, val titles: List<TimelineTitle>) {
    val episodes get() = titles.filter { it.kind == MediaKind.ANIME }.sumOf { it.count }
    val chapters get() = titles.filter { it.kind == MediaKind.MANGA }.sumOf { it.count }
}

/**
 * Histórico de episódios e capítulos (#52): junta o que foi marcado no app (hora exata) com as atividades do AniList
 * (tudo o que veio antes ou de outro lugar), sem repetir e sem completar buracos.
 */
object ProgressTimeline {
    /** O AniList junta atualizações seguidas e o app pode enviar atrasado (sem internet): dentro disso é o mesmo registro. */
    private const val SAME_S = 7L * 24 * 3600

    /** Voltar o progresso logo depois de avançar é correção, não episódio visto. */
    private const val UNDO_S = 10L * 60

    fun merge(activities: List<ConsumedUnits>, local: List<LocalProgress>): List<TimelineItem> {
        val out = mutableListOf<TimelineItem>()
        val marked = local.filter { it.to > it.from }.groupBy { it.mediaId }
        val remote = activities.groupBy { it.mediaId }

        for ((id, events) in local.groupBy { it.mediaId }) {
            val kept = mutableListOf<TimelineItem>()
            for (e in events.sortedBy { it.at }) {
                if (e.to > e.from) {
                    val range = (e.from + 1)..e.to
                    val repeat = remote[id].orEmpty().any { it.repeat && near(it.at, e.at) && overlaps(it.range, range) }
                    kept += TimelineItem(id, e.kind, range, e.at, repeat)
                } else {
                    kept.replaceAll { if (it.at >= e.at - UNDO_S) it.copy(range = it.range.first..minOf(it.range.last, e.to)) else it }
                    kept.removeAll { it.range.isEmpty() }
                }
            }
            out += kept
        }
        for (a in activities) {
            // Os desfeitos também saem daqui: a atividade deles continua no AniList.
            val covered = marked[a.mediaId].orEmpty().filter { near(it.at, a.at) }.map { (it.from + 1)..it.to }
            covered.fold(listOf(a.range)) { left, c -> left.flatMap { minus(it, c) } }
                .forEach { out += TimelineItem(a.mediaId, a.kind, it, a.at, a.repeat) }
        }
        return out.sortedWith(compareByDescending<TimelineItem> { it.at }.thenByDescending { it.range.last })
    }

    /** Do dia mais recente ao mais antigo; em cada dia, a obra vista por último primeiro. */
    fun byDay(items: List<TimelineItem>, zone: ZoneId): List<TimelineDay> =
        items.groupBy { Instant.ofEpochSecond(it.at).atZone(zone).toLocalDate() }.toSortedMap(reverseOrder()).map { (date, day) ->
            TimelineDay(date, day.groupBy { it.mediaId }.map { (id, of) ->
                TimelineTitle(id, of.first().kind, join(of.map { it.range }), of.maxOf { it.at }, of.any { it.repeat })
            }.sortedByDescending { it.lastAt })
        }

    private fun near(a: Long, b: Long) = kotlin.math.abs(a - b) <= SAME_S
    private fun overlaps(a: IntRange, b: IntRange) = a.first <= b.last && b.first <= a.last

    private fun minus(r: IntRange, cut: IntRange): List<IntRange> =
        if (!overlaps(r, cut)) listOf(r) else listOf(r.first..(cut.first - 1), (cut.last + 1)..r.last).filter { !it.isEmpty() }

    private fun join(ranges: List<IntRange>): List<IntRange> {
        val out = mutableListOf<IntRange>()
        for (r in ranges.sortedBy { it.first }) {
            val last = out.lastOrNull()
            if (last != null && r.first <= last.last + 1) out[out.lastIndex] = last.first..maxOf(last.last, r.last) else out += r
        }
        return out
    }
}
