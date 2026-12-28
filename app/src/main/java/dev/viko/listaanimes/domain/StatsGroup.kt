package dev.viko.listaanimes.domain

import dev.viko.listaanimes.domain.score.ScoreBuckets
import dev.viko.listaanimes.domain.score.ScoreSystem

/**
 * Um grupo das Estatísticas (uma barra do gráfico) que pode ser aberto como lista.
 * [adult]: null = todas as obras; true/false = só as adultas ou só as outras (aba separada ligada).
 */
data class StatsGroup(val type: Type, val value: String, val adult: Boolean? = null) {
    enum class Type { ALL, SCORE, FORMAT, STATUS, GENRE, TAG, LENGTH }

    fun matches(e: ListEntry, m: Media): Boolean {
        if (adult != null && m.isAdult != adult) return false
        return when (type) {
            Type.ALL -> true
            Type.SCORE -> scoreParts()?.let { (system, order) -> ScoreBuckets.of(e.scoreRaw, system)?.order == order } == true
            Type.FORMAT -> m.format == value
            Type.STATUS -> e.status.name == value
            // Planejado ainda não foi visto: não conta em "mais vistos".
            Type.GENRE -> e.status != ListStatus.PLANNING && value in m.genres
            Type.TAG -> e.status != ListStatus.PLANNING && value in m.tags
            Type.LENGTH -> (if (m.kind == MediaKind.ANIME) m.episodes else m.chapters)?.let { it in range(value) } == true
        }
    }

    /** Sistema e faixa do gráfico de notas em que a barra foi tocada. */
    fun scoreParts(): Pair<ScoreSystem, Int>? {
        val system = ScoreSystem.parse(value.substringBefore(':')) ?: return null
        return system to (value.substringAfter(':', "").toIntOrNull() ?: return null)
    }

    fun encode(): String = "${type.name}|${when (adult) { null -> ""; true -> "1"; false -> "0" }}|$value"

    companion object {
        fun score(system: ScoreSystem, order: Int, adult: Boolean? = null) = StatsGroup(Type.SCORE, "${system.name}:$order", adult)

        fun decode(text: String?): StatsGroup? {
            val parts = text?.split("|", limit = 3)?.takeIf { it.size == 3 } ?: return null
            val type = Type.entries.firstOrNull { it.name == parts[0] } ?: return null
            return StatsGroup(type, parts[2], when (parts[1]) { "1" -> true; "0" -> false; else -> null })
        }

        /** "7-16", "101+" ou "1". */
        fun range(label: String): IntRange = when {
            label.endsWith("+") -> (label.dropLast(1).toIntOrNull() ?: Int.MAX_VALUE)..Int.MAX_VALUE
            '-' in label -> (label.substringBefore('-').toIntOrNull() ?: 1)..(label.substringAfter('-').toIntOrNull() ?: 0)
            else -> (label.toIntOrNull() ?: 0).let { it..it }
        }
    }
}
