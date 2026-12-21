package dev.viko.listaanimes.domain

import dev.viko.listaanimes.data.db.EntryWithMedia
import kotlin.math.abs
import kotlin.math.roundToInt

/** Comparação de listas: quantas em comum, onde as notas mais divergem e o que a outra pessoa amou e você não tem. */
object Compare {
    data class Disagreement(val media: Media, val mine: Int, val theirs: Int)
    data class Result(
        val common: Int, val disagreements: List<Disagreement>, val theirPicks: List<EntryWithMedia>,
        /** Compatibilidade 0–100 pelas obras com nota dos dois; null com menos de [MIN_SHARED] obras. */
        val affinity: Int? = null, val scoredTogether: Int = 0,
    )

    /** Mínimo de obras com nota dos dois para a compatibilidade valer alguma coisa. */
    const val MIN_SHARED = 5

    /** O que uma nota diz em relação à minha: perto (concorda), longe (discorda) ou no meio. */
    enum class Agreement { AGREE, NEUTRAL, DISAGREE }

    fun agreement(mine: Int, theirs: Int): Agreement? {
        if (mine <= 0 || theirs <= 0) return null
        val d = abs(mine - theirs)
        return when { d <= 10 -> Agreement.AGREE; d >= 25 -> Agreement.DISAGREE; else -> Agreement.NEUTRAL }
    }

    /**
     * Compatibilidade pelas notas (0–100) das obras em comum: 100 = notas iguais em tudo; cada ponto de diferença
     * média tira 2% (uma diferença média de 50 pontos ou mais dá 0).
     */
    fun affinity(pairs: List<Pair<Int, Int>>): Int? {
        val both = pairs.filter { it.first > 0 && it.second > 0 }
        if (both.size < MIN_SHARED) return null
        val mean = both.sumOf { abs(it.first - it.second) }.toDouble() / both.size
        return (100 - mean * 2).roundToInt().coerceIn(0, 100)
    }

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
        val pairs = common.map { t -> myById.getValue(t.entry.mediaId).entry.scoreRaw to t.entry.scoreRaw }
        return Result(common.size, disagreements, picks, affinity(pairs), pairs.count { it.first > 0 && it.second > 0 })
    }
}
