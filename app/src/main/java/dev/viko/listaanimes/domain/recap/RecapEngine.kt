package dev.viko.listaanimes.domain.recap

import dev.viko.listaanimes.domain.FuzzyDate
import dev.viko.listaanimes.domain.ListEntry
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.score.Scores

/**
 * Números da Retrospectiva de um ano, calculados só com dados verificáveis da lista da conta ativa
 * (e, para episódios e capítulos, com o histórico de atividades; ver [Consumption]).
 * Nada aqui depende do Android: o ano é parâmetro, então serve para 2026, 2027...
 *
 * Regras (documentadas também em docs/RETROSPECTIVA.md):
 * - Conta como "terminada no ano" a entrada COMPLETED ou REPEATING cuja data de término tem
 *   ano, mês e dia, com o ano igual ao pedido. Datas sem mês ou sem dia nesse ano ficam em [Recap.partialDates]
 *   (aparecem à parte, nunca nos totais). Entradas completas sem data nenhuma ficam em [Recap.undated].
 * - Rewatch/reread (`repeat`) não tem data na lista: não é contado de novo. Quem está revendo (REPEATING)
 *   e tem a data de término no ano conta uma vez, pela data que a lista guarda.
 * - Notas: ordenadas por [Scores.sortKey], então notas especiais ficam acima da nota comprimida igual.
 */
object RecapEngine {

    fun compute(
        year: Int,
        entries: List<ListEntry>,
        media: Map<Int, Media>,
        specials: Map<Int, Int> = emptyMap(),
        consumption: Map<MediaKind, Consumption> = emptyMap(),
        topCount: Int = 5,
    ): Recap {
        val finishedOrRepeating = entries.filter { it.status == ListStatus.COMPLETED || it.status == ListStatus.REPEATING }
        val inYear = mutableListOf<RecapTitle>()
        val partial = mutableListOf<RecapTitle>()
        var undated = 0
        for (e in finishedOrRepeating) {
            val d = e.completedAt
            when {
                d.year == null -> if (e.status == ListStatus.COMPLETED) undated++
                d.year != year -> Unit
                d.month == null || d.day == null || !d.isValid() -> partial += e.toTitle(media, specials)
                else -> inYear += e.toTitle(media, specials)
            }
        }

        val kinds = MediaKind.entries.associateWith { kind -> perKind(kind, inYear.filter { it.kind == kind }, consumption[kind], topCount) }
        return Recap(
            year = year,
            anime = kinds.getValue(MediaKind.ANIME),
            manga = kinds.getValue(MediaKind.MANGA),
            genres = genres(inYear, topCount),
            busiestMonths = busiestMonths(inYear),
            completionsByMonth = (1..12).associateWith { m -> inYear.count { it.completedAt.month == m } },
            partialDates = partial.sortedBy { it.mediaId },
            undated = undated,
        )
    }

    private fun perKind(kind: MediaKind, titles: List<RecapTitle>, consumed: Consumption?, topCount: Int): KindRecap {
        val scored = titles.filter { it.scoreRaw > 0 }
        val units = consumed?.let { c -> if (c.available) c.perMedia.values.sum() else null }
        return KindRecap(
            kind = kind,
            completed = titles.size,
            topRated = scored.sortedWith(
                compareByDescending<RecapTitle> { Scores.sortKey(it.scoreRaw, it.special) }.thenBy { it.mediaId },
            ).take(topCount),
            averageScore = if (scored.isEmpty()) Stat.unavailable() else Stat.exact(scored.map { it.scoreRaw }.average()),
            scores = scored.map { it.scoreRaw },
            longest = longest(kind, titles),
            unitsConsumed = if (units == null) Stat.unavailable() else Stat.exact(units),
            minutes = if (kind == MediaKind.ANIME) watchMinutes(consumed) else Stat.unavailable(),
        )
    }

    /** Anime: o de maior duração total (episódios x minutos); mangá: o de mais capítulos. Sem dados: indisponível. */
    private fun longest(kind: MediaKind, titles: List<RecapTitle>): Stat<RecapTitle> {
        val size: (RecapTitle) -> Int? = if (kind == MediaKind.ANIME) {
            { t -> t.episodes?.let { ep -> t.duration?.let { ep * it } } }
        } else {
            { t -> t.chapters }
        }
        val best = titles.mapNotNull { t -> size(t)?.takeIf { it > 0 }?.let { t to it } }
            .sortedWith(compareByDescending<Pair<RecapTitle, Int>> { it.second }.thenBy { it.first.mediaId })
            .firstOrNull()?.first
        return if (best == null) Stat.unavailable() else Stat.exact(best)
    }

    /**
     * Tempo assistido = episódios do ano (do histórico) x duração do episódio. Sempre estimativa:
     * a duração é a média do AniList. Obras sem duração não entram e são contadas em [WatchTime.withoutDuration].
     */
    private fun watchMinutes(consumed: Consumption?): Stat<WatchTime> {
        if (consumed == null || !consumed.available) return Stat.unavailable()
        var minutes = 0L
        var missing = 0
        for ((id, eps) in consumed.perMedia) {
            val dur = consumed.durations[id]
            if (dur == null || dur <= 0) missing++ else minutes += eps.toLong() * dur
        }
        return Stat.estimate(WatchTime(minutes, missing))
    }

    /** Gêneros pesados pelas obras terminadas no ano (cada obra vale 1 para cada gênero dela). */
    private fun genres(titles: List<RecapTitle>, topCount: Int): List<Pair<String, Int>> =
        titles.flatMap { it.genres.distinct() }.groupingBy { it }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(topCount).map { it.key to it.value }

    /** Meses com mais obras terminadas, em ordem; mais de um quando empatam. */
    private fun busiestMonths(titles: List<RecapTitle>): Stat<List<Int>> {
        val counts = titles.groupingBy { it.completedAt.month!! }.eachCount()
        val max = counts.values.maxOrNull() ?: return Stat.unavailable()
        return Stat.exact(counts.filterValues { it == max }.keys.sorted())
    }

    /** Com mês e dia presentes, toLocalDate só falha em datas impossíveis (ex.: 31/02). */
    private fun FuzzyDate.isValid() = toLocalDate() != null

    private fun ListEntry.toTitle(media: Map<Int, Media>, specials: Map<Int, Int>): RecapTitle {
        val m = media[mediaId]
        return RecapTitle(
            mediaId = mediaId, kind = kind, scoreRaw = scoreRaw, special = specials[mediaId],
            completedAt = completedAt, genres = m?.genres.orEmpty(), format = m?.format,
            episodes = m?.episodes, chapters = m?.chapters, duration = m?.duration,
        )
    }
}

/** Quanto se pode confiar num número da Retrospectiva. */
enum class Certainty { EXACT, ESTIMATE, UNAVAILABLE }

/** Um número com o grau de certeza; [value] é null só quando [certainty] é UNAVAILABLE. */
data class Stat<out T>(val value: T?, val certainty: Certainty) {
    val isAvailable: Boolean get() = certainty != Certainty.UNAVAILABLE

    companion object {
        fun <T> exact(v: T) = Stat(v, Certainty.EXACT)
        fun <T> estimate(v: T) = Stat(v, Certainty.ESTIMATE)
        fun <T> unavailable(): Stat<T> = Stat(null, Certainty.UNAVAILABLE)
    }
}

/**
 * Episódios ou capítulos consumidos no ano, vindos do histórico de atividades (issue #48).
 * [available] = false quando o histórico não cobre o ano o bastante para um número honesto.
 * [durations]: minutos por episódio de cada obra (só anime).
 */
data class Consumption(
    val perMedia: Map<Int, Int>,
    val available: Boolean = true,
    val durations: Map<Int, Int> = emptyMap(),
)

data class WatchTime(val minutes: Long, val withoutDuration: Int)

data class RecapTitle(
    val mediaId: Int,
    val kind: MediaKind,
    val scoreRaw: Int,
    val special: Int?,
    val completedAt: FuzzyDate,
    val genres: List<String>,
    val format: String?,
    val episodes: Int?,
    val chapters: Int?,
    val duration: Int?,
)

data class KindRecap(
    val kind: MediaKind,
    /** Obras terminadas no ano, com data completa. */
    val completed: Int,
    val topRated: List<RecapTitle>,
    /** Média das notas (0–100) das obras terminadas no ano que têm nota. */
    val averageScore: Stat<Double>,
    /** Notas (0–100) do ano, para a distribuição em ScoreBuckets. */
    val scores: List<Int>,
    val longest: Stat<RecapTitle>,
    /** Episódios (anime) ou capítulos (mangá) do ano, pelo histórico. */
    val unitsConsumed: Stat<Int>,
    /** Só anime; sempre estimativa quando disponível. */
    val minutes: Stat<WatchTime>,
)

data class Recap(
    val year: Int,
    val anime: KindRecap,
    val manga: KindRecap,
    /** Gênero e quantas obras terminadas no ano têm esse gênero (anime e mangá juntos). */
    val genres: List<Pair<String, Int>>,
    /** 1–12; mais de um quando há empate. */
    val busiestMonths: Stat<List<Int>>,
    val completionsByMonth: Map<Int, Int>,
    /** Terminadas no ano, mas a data não tem mês ou dia: mostradas à parte, fora dos totais. */
    val partialDates: List<RecapTitle>,
    /** Completas sem data de término (podem ser de qualquer ano; nunca entram no ano). */
    val undated: Int,
) {
    val isEmpty: Boolean get() = anime.completed == 0 && manga.completed == 0 && partialDates.isEmpty() &&
        anime.unitsConsumed.value.let { it == null || it == 0 } && manga.unitsConsumed.value.let { it == null || it == 0 }
}
