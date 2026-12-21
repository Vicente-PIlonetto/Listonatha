package dev.viko.listaanimes.domain

import dev.viko.listaanimes.data.db.EntryWithMedia
import java.time.Instant
import java.time.ZoneId

/** Ordem "Sai hoje": episódio que sai hoje (pela hora), depois o que tem episódio que você não viu, depois o resto (mexidos por último primeiro). */
object ListOrdering {
    fun airingToday(list: List<EntryWithMedia>, nowSec: Long, zone: ZoneId = ZoneId.systemDefault()): List<EntryWithMedia> {
        val today = Instant.ofEpochSecond(nowSec).atZone(zone).toLocalDate()
        fun airsToday(r: EntryWithMedia) = r.media?.nextAiringAt?.let { Instant.ofEpochSecond(it).atZone(zone).toLocalDate() == today } == true
        fun behind(r: EntryWithMedia) = r.media?.let { ProgressRules.episodesBehind(r.entry, it, nowSec) > 0 } == true
        return list.sortedWith(
            compareBy<EntryWithMedia> { r -> if (airsToday(r)) 0 else if (behind(r)) 1 else 2 }
                .thenBy { r -> if (airsToday(r)) r.media?.nextAiringAt ?: 0 else 0 }
                .thenByDescending { it.entry.updatedAt },
        )
    }

    /**
     * Ordem por lançamento (#150): estreia do anime ou primeira publicação do mangá.
     * Sem data vem por último nos dois sentidos; sem mês/dia conta como o começo do ano (ou do mês).
     * Cache antigo sem a data completa usa só o ano.
     */
    fun releaseKey(m: Media?): Int? = m?.startDate ?: m?.startYear?.let { it * 10000 }

    fun byRelease(list: List<EntryWithMedia>, newestFirst: Boolean, title: (EntryWithMedia) -> String): List<EntryWithMedia> {
        val (known, unknown) = list.partition { releaseKey(it.media) != null }
        val sorted = if (newestFirst) known.sortedWith(compareByDescending<EntryWithMedia> { releaseKey(it.media) }.thenBy(title))
        else known.sortedWith(compareBy<EntryWithMedia> { releaseKey(it.media) }.thenBy(title))
        return sorted + unknown.sortedBy(title)
    }
}
