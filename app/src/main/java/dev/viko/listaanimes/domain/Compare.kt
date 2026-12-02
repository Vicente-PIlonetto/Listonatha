package dev.viko.listaanimes.domain

import dev.viko.listaanimes.data.db.EntryWithMedia
import kotlin.math.abs

/** Comparação de listas: quantas em comum, onde as notas mais divergem e o que a outra pessoa amou e você não tem. */
object Compare {
    data class Disagreement(val media: Media, val mine: Int, val theirs: Int)
    data class Result(val common: Int, val disagreements: List<Disagreement>, val theirPicks: List<EntryWithMedia>)

    /** Nota (0–100) a partir da qual conta como "amou". */
    const val HIGH = 80

    fun of(mine: List<EntryWithMedia>, theirsRaw: List<EntryWithMedia>, max: Int = 10): Result {
        // Listas personalizadas do AniList repetem obras que já estão na lista do status.
        val theirs = theirsRaw.distinctBy { it.entry.mediaId }
        val myById = mine.associateBy { it.entry.mediaId }
        val common = theirs.filter { it.entry.mediaId in myById }
        val disagreements = common.mapNotNull { t ->
            val m = myById.getValue(t.entry.mediaId)
            val media = t.media ?: return@mapNotNull null
            if (m.entry.scoreRaw > 0 && t.entry.scoreRaw > 0 && m.entry.scoreRaw != t.entry.scoreRaw) Disagreement(media, m.entry.scoreRaw, t.entry.scoreRaw) else null
        }.sortedByDescending { abs(it.mine - it.theirs) }.take(max)
        val picks = theirs.filter { it.entry.mediaId !in myById && it.entry.status != ListStatus.PLANNING && it.entry.scoreRaw >= HIGH && it.media != null }
            .sortedByDescending { it.entry.scoreRaw }.take(max)
        return Result(common.size, disagreements, picks)
    }
}
