package dev.viko.listaanimes.data.repo

import dev.viko.listaanimes.domain.ListEntry
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind

/**
 * Estatísticas montadas a partir da própria lista, no mesmo formato das que vêm do AniList. Contando aqui, o número
 * de cada barra é o mesmo da lista que ela abre, e dá para separar as obras adultas quando a aba delas está ligada.
 */
object LocalStats {
    /** As mesmas faixas que o AniList usa para o tamanho das obras. */
    private val buckets = listOf(1..1 to "1", 2..6 to "2-6", 7..16 to "7-16", 17..28 to "17-28", 29..55 to "29-55", 56..100 to "56-100", 101..Int.MAX_VALUE to "101+")

    fun build(kind: MediaKind, items: List<Pair<ListEntry, Media>>): KindStats {
        val anime = kind == MediaKind.ANIME
        fun size(m: Media) = if (anime) m.episodes else m.chapters
        // Revisões contam a obra inteira de novo, como no AniList.
        val progress = items.sumOf { (e, m) ->
            if (anime) (e.progress + e.repeat * (m.episodes ?: 0)) * (m.duration ?: 0) else e.progress + e.repeat * (m.chapters ?: 0)
        }
        val secondary = items.sumOf { (e, m) -> if (anime) e.progress + e.repeat * (m.episodes ?: 0) else e.progressVolumes }
        val planned = items.filter { it.first.status == ListStatus.PLANNING }.sumOf { (_, m) -> if (anime) (m.episodes ?: 0) * (m.duration ?: 0) else m.chapters ?: 0 }
        val scored = items.filter { it.first.scoreRaw > 0 }
        val mean = scored.map { it.first.scoreRaw.toDouble() }.average().takeIf { !it.isNaN() } ?: 0.0
        val sd = if (scored.size < 2) 0.0 else kotlin.math.sqrt(scored.sumOf { (it.first.scoreRaw - mean) * (it.first.scoreRaw - mean) } / scored.size)
        val seen = items.filter { it.first.status != ListStatus.PLANNING }
        return KindStats(
            count = items.size, meanScore = mean, standardDeviation = sd, progress = progress, secondary = secondary, planned = planned,
            lengths = buckets.mapNotNull { (range, label) -> items.count { size(it.second)?.let { n -> n in range } == true }.takeIf { it > 0 }?.let { label to it } },
            formats = items.mapNotNull { it.second.format }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key to it.value },
            statuses = items.groupingBy { it.first.status }.eachCount().entries.sortedByDescending { it.value }.map { it.key to it.value },
            genres = seen.flatMap { (e, m) -> m.genres.map { it to e } }.groupBy({ it.first }, { it.second }).map { (g, es) ->
                Triple(g, es.size, es.filter { it.scoreRaw > 0 }.map { it.scoreRaw.toDouble() }.average().takeIf { !it.isNaN() } ?: 0.0)
            }.sortedByDescending { it.second },
            tags = seen.flatMap { it.second.tags }.groupingBy { it }.eachCount().entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).map { it.key to it.value },
        )
    }
}
