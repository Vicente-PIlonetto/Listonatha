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
}
